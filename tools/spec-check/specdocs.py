"""PRD 与测试计划的解析工具，供 prd_lint.py 与 trace_check.py 共用。只用标准库，兼容 Python 3.9。"""
from __future__ import annotations

import re
from dataclasses import dataclass, field
from pathlib import Path
from typing import Dict, Iterator, List, Optional, Tuple

PRODUCT_DIR = Path("docs/product")

SCOPES = ("APP", "AND", "IOS", "WEB")
SEGMENT = r"[A-Z][A-Z0-9]*"
REQ_ID = rf"REQ-(?:{'|'.join(SCOPES)})-{SEGMENT}(?:-{SEGMENT})+(?:-\d+)?"
REQ_ID_RE = re.compile(rf"^{REQ_ID}$")
REQ_ID_TOKEN_RE = re.compile(rf"(?<![A-Z0-9-]){REQ_ID}(?![A-Z0-9-])")
AC_REF_RE = re.compile(rf"^({REQ_ID})/AC(\d+)$")

REQ_HEADING_RE = re.compile(r"^### (REQ-\S+)(?:\s+(.*))?$")
AC_LINE_RE = re.compile(r"^[-*+] \*\*验收 AC(\d+)\*\*(?:（[^）]*）|\([^)]*\))?[：:]\s*(.*)$")
AC_LIKE_RE = re.compile(r"^\s*[-*+]\s+\*\*验收")
DESC_LINE_RE = re.compile(r"^[-*+] \*\*功能描述\*\*[：:]\s*(.*)$")
PLACEHOLDER_RE = re.compile(r"\{[^{}\n]*[\u4e00-\u9fffA-Za-z][^{}\n]*\}")

STATUSES = ("草稿", "评审中", "已确认", "开发中", "已发布", "归档")


@dataclass
class Finding:
    path: Path
    line: int
    rule: str
    message: str
    error: bool = True

    def format(self, root: Path) -> str:
        try:
            shown = self.path.relative_to(root)
        except ValueError:
            shown = self.path
        level = "error" if self.error else "warning"
        return f"{shown}:{self.line}: {level} [{self.rule}] {self.message}"


@dataclass
class Acceptance:
    number: int
    text: str
    line: int


@dataclass
class Requirement:
    req_id: str
    title: str
    line: int
    path: Path
    description: Optional[str] = None
    acceptances: List[Acceptance] = field(default_factory=list)
    malformed_acceptance_lines: List[int] = field(default_factory=list)


@dataclass
class Heading:
    level: int
    text: str
    line: int


@dataclass
class Table:
    header: List[str]
    rows: List[Tuple[int, List[str]]]  # (行号, 单元格)

    def column(self, name: str) -> Optional[int]:
        for index, cell in enumerate(self.header):
            if cell.strip() == name:
                return index
        return None


@dataclass
class Prd:
    path: Path
    lines: List[str]
    headings: List[Heading]
    requirements: List[Requirement]

    @property
    def is_feature_prd(self) -> bool:
        return bool(self.requirements)

    def section(self, title: str) -> Optional[Tuple[int, int]]:
        """二级标题 `## title` 的正文行区间 [start, end)，行号从 1 开始。"""
        for index, heading in enumerate(self.headings):
            if heading.level == 2 and heading.text == title:
                end = len(self.lines) + 1
                for later in self.headings[index + 1:]:
                    if later.level <= 2:
                        end = later.line
                        break
                return heading.line + 1, end
        return None

    def section_lines(self, title: str) -> List[Tuple[int, str]]:
        span = self.section(title)
        if span is None:
            return []
        return [(n, self.lines[n - 1]) for n in range(span[0], span[1])]

    def tables_in(self, title: str) -> List[Table]:
        return parse_tables(self.section_lines(title))

    def info_value(self, key: str) -> Optional[Tuple[int, str]]:
        for table in self.tables_in("文档信息"):
            for line, cells in table.rows:
                if len(cells) >= 2 and cells[0].strip() == key:
                    return line, cells[1].strip()
        return None

    @property
    def status(self) -> Optional[str]:
        value = self.info_value("状态")
        return value[1] if value else None


def iter_markdown_lines(lines: List[str]) -> Iterator[Tuple[int, str]]:
    """逐行返回 (行号, 文本)，跳过代码围栏内的内容。"""
    fence: Optional[str] = None
    for number, line in enumerate(lines, start=1):
        stripped = line.strip()
        match = re.match(r"^(`{3,}|~{3,})", stripped)
        if match:
            marker = match.group(1)
            if fence is None:
                fence = marker
                continue
            if stripped.startswith(fence[0] * len(fence)) and stripped.strip(fence[0]) == "":
                fence = None
                continue
        if fence is None:
            yield number, line


def parse_tables(numbered: List[Tuple[int, str]]) -> List[Table]:
    tables: List[Table] = []
    current: Optional[Table] = None
    previous: Optional[Tuple[int, List[str]]] = None
    for number, line in numbered:
        if not line.strip().startswith("|"):
            current, previous = None, None
            continue
        cells = split_row(line)
        is_separator = bool(cells) and all(re.match(r"^:?-+:?$", cell.strip()) for cell in cells)
        if is_separator and previous:
            current = Table(header=previous[1], rows=[])
            tables.append(current)
            continue
        if current is not None:
            current.rows.append((number, cells))
        previous = (number, cells)
    return tables


def split_row(line: str) -> List[str]:
    body = line.strip()
    if body.startswith("|"):
        body = body[1:]
    if body.endswith("|"):
        body = body[:-1]
    return [cell.strip() for cell in re.split(r"(?<!\\)\|", body)]


def strip_inline(text: str) -> str:
    return re.sub(r"[`*]", "", text).strip()


def heading_slug(text: str) -> str:
    """GitHub 风格的标题锚点：去掉格式符号与标点，保留中文，空格转 `-`。"""
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
    text = strip_inline(text).lower()
    text = re.sub(r"[^\w\- ]", "", text)
    return text.replace(" ", "-")


def parse_prd(path: Path) -> Prd:
    lines = path.read_text(encoding="utf-8").splitlines()
    headings: List[Heading] = []
    requirements: List[Requirement] = []
    current: Optional[Requirement] = None
    for number, line in iter_markdown_lines(lines):
        heading = re.match(r"^(#{1,6})\s+(.*?)\s*#*\s*$", line)
        if heading:
            level, text = len(heading.group(1)), heading.group(2)
            headings.append(Heading(level, text, number))
            current = None
            req = REQ_HEADING_RE.match(line)
            if req:
                current = Requirement(req.group(1), (req.group(2) or "").strip(), number, path)
                requirements.append(current)
            continue
        if current is None:
            continue
        desc = DESC_LINE_RE.match(line)
        if desc and current.description is None and not current.acceptances:
            current.description = desc.group(1)
            continue
        acceptance = AC_LINE_RE.match(line)
        if acceptance:
            current.acceptances.append(Acceptance(int(acceptance.group(1)), acceptance.group(2), number))
        elif AC_LIKE_RE.match(line):
            current.malformed_acceptance_lines.append(number)
    return Prd(path, lines, headings, requirements)


def discover_prds(root: Path) -> List[Path]:
    base = root / PRODUCT_DIR
    if not base.is_dir():
        return []
    found = []
    for path in sorted(base.glob("*/*.md")):
        if path.name == "prd.md" or path.name.endswith("-prd.md"):
            found.append(path)
    return found


def test_plan_for(prd_path: Path) -> Path:
    if prd_path.name == "prd.md":
        return prd_path.with_name("test-plan.md")
    return prd_path.with_name(prd_path.name[: -len("-prd.md")] + "-test-plan.md")


def discover_test_plans(root: Path) -> List[Path]:
    base = root / PRODUCT_DIR
    if not base.is_dir():
        return []
    return sorted(p for p in base.glob("*/*.md") if p.name == "test-plan.md" or p.name.endswith("-test-plan.md"))


def collect_acceptance_refs(prds: List[Prd]) -> Dict[str, Tuple[Requirement, Acceptance]]:
    refs: Dict[str, Tuple[Requirement, Acceptance]] = {}
    for prd in prds:
        for req in prd.requirements:
            for acceptance in req.acceptances:
                refs[f"{req.req_id}/AC{acceptance.number}"] = (req, acceptance)
    return refs
