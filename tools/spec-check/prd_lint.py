#!/usr/bin/env python3
"""
检查 docs/product 下 PRD 的形式规则（kmp-prd skill 质量自检中能机器判定的部分）。

用法（在项目根目录）：
    python3 tools/spec-check/prd_lint.py            # 检查全部 PRD
    python3 tools/spec-check/prd_lint.py <文件>...   # 只检查指定 PRD

有 error 时退出码为 1。规则编号与说明见 spec/skills/kmp-prd/SKILL.md 的「机器检查」一节。
"""
from __future__ import annotations

import re
import sys
from urllib.parse import unquote
from pathlib import Path
from typing import Dict, List, Optional, Sequence

sys.path.insert(0, str(Path(__file__).resolve().parent))

from specdocs import (  # noqa: E402
    PLACEHOLDER_RE,
    PRODUCT_DIR,
    REQ_ID_RE,
    STATUSES,
    Finding,
    Prd,
    discover_prds,
    heading_slug,
    iter_markdown_lines,
    parse_prd,
)

CHAPTER_ORDER = [
    "文档信息",
    "背景与目标",
    "用户场景与故事",
    "主流程",
    "非目标",
    "详细功能需求",
    "规则与口径",
    "非功能需求",
    "数据需求",
    "待确认 Open Items",
    "关联文档",
    "附录",
]
OPTIONAL_CHAPTERS = {"规则与口径", "非功能需求", "数据需求"}

BANNED_IN_ACCEPTANCE = ("正确", "正常", "支持", "友好", "流畅", "给出提示", "合理")
SELF_AUTHORITY = ("唯一权威", "以本文为准", "完整收录", "权威版")
NUMBERED_HEADING_RE = re.compile(r"^#{1,6}\s+(?:\d+(?:\.\d+)*[.、\s]|[一二三四五六七八九十]+、|§)")
POSITION_REF_RE = re.compile(r"§\s*\d|见第\s*[\d一二三四五六七八九十]+\s*[章节]|第\s*[\d一二三四五六七八九十]+\s*章")
MERMAID_PLACEHOLDER_RE = re.compile(r'"[^"\n]*\{[^{}"\n]*[\u4e00-\u9fffA-Za-z][^{}"\n]*\}[^"\n]*"')
LINK_RE = re.compile(r"(?<!!)\[([^\]]*)\]\(([^)\s]+)\)")
US_ID_RE = re.compile(r"^US-\d{3}$")
OPEN_ITEM_ID_RE = re.compile(r"^Q-[A-Z][A-Z0-9]*(?:-[A-Z0-9]+)*$")
PRIORITIES = ("P0", "P1", "P2")


def lint(root: Path, targets: Optional[Sequence[Path]] = None) -> List[Finding]:
    all_paths = discover_prds(root)
    prds = [parse_prd(path) for path in all_paths]
    selected = {p.resolve() for p in targets} if targets else None
    findings: List[Finding] = []
    findings += check_duplicate_ids(prds, selected)
    for prd in prds:
        if selected is not None and prd.path.resolve() not in selected:
            continue
        findings += lint_common(prd)
        if prd.is_feature_prd:
            findings += lint_feature(prd)
    for path in markdown_files(root):
        if selected is None or path.resolve() in selected:
            findings += check_links(root, path)
    return findings


def markdown_files(root: Path) -> List[Path]:
    base = root / PRODUCT_DIR
    return sorted(base.rglob("*.md")) if base.is_dir() else []


def text_lines(prd: Prd):
    """正文行：去掉代码围栏，再去掉行内代码。"""
    for number, line in iter_markdown_lines(prd.lines):
        yield number, re.sub(r"`[^`]*`", "", line)


def lint_common(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    for number, line in text_lines(prd):
        if NUMBERED_HEADING_RE.match(line):
            out.append(Finding(prd.path, number, "PRD004", "标题不写手写序号，序号交给渲染器"))
        if POSITION_REF_RE.search(line):
            out.append(Finding(prd.path, number, "PRD016", "不按位置引用（§N / 第 N 章），改引标题锚点或需求 ID"))
        for phrase in SELF_AUTHORITY:
            if phrase in line:
                out.append(Finding(prd.path, number, "PRD017", f"不写关于文档自身地位的话：「{phrase}」"))
        if line.lstrip().startswith("> 📝"):
            out.append(Finding(prd.path, number, "PRD019", "模板说明（📝）复制后要删掉"))
        elif PLACEHOLDER_RE.search(line):
            out.append(Finding(prd.path, number, "PRD019", f"模板占位未替换：{PLACEHOLDER_RE.search(line).group(0)}"))
    in_mermaid = False
    for number, line in enumerate(prd.lines, start=1):
        stripped = line.strip()
        if stripped.startswith("```"):
            in_mermaid = stripped == "```mermaid" and not in_mermaid
            continue
        if in_mermaid and MERMAID_PLACEHOLDER_RE.search(line):
            out.append(Finding(prd.path, number, "PRD019", f"流程图里的模板占位未替换：{MERMAID_PLACEHOLDER_RE.search(line).group(0)}"))
    return out


def lint_feature(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    out += check_chapters(prd)
    out += check_requirements(prd)
    out += check_user_stories(prd)
    out += check_open_items(prd)
    out += check_document_info(prd)
    out += check_non_goals(prd)
    return out


def check_chapters(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    chapters = [h for h in prd.headings if h.level == 2]
    names = [h.text for h in chapters]
    first_line = chapters[0].line if chapters else 1
    for name in CHAPTER_ORDER:
        if name not in names and name not in OPTIONAL_CHAPTERS:
            out.append(Finding(prd.path, first_line, "PRD001", f"缺少章节「{name}」"))
    known = [h for h in chapters if h.text in CHAPTER_ORDER]
    for heading in chapters:
        if heading.text not in CHAPTER_ORDER:
            out.append(Finding(prd.path, heading.line, "PRD002", f"骨架外的章节「{heading.text}」"))
    for before, after in zip(known, known[1:]):
        if CHAPTER_ORDER.index(before.text) > CHAPTER_ORDER.index(after.text):
            out.append(Finding(prd.path, after.line, "PRD003", f"章序不对：「{after.text}」应在「{before.text}」之前"))
    return out


def check_requirements(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    for req in prd.requirements:
        if not REQ_ID_RE.match(req.req_id):
            out.append(Finding(prd.path, req.line, "PRD005", f"需求 ID 格式不对：{req.req_id}，应为 REQ-<APP|AND|IOS|WEB>-<MODULE>-<FEATURE>[-<SUB>]"))
        if not req.title:
            out.append(Finding(prd.path, req.line, "PRD005", f"{req.req_id} 缺少需求名"))
        elif re.search(r"\bP[0-2]\b", req.title):
            out.append(Finding(prd.path, req.line, "PRD005", f"{req.req_id} 标题不带优先级，优先级写在 US 表"))
        if req.description is None or not re.search(r"主线\s*\*\*[^*]+\*\*", req.description):
            out.append(Finding(prd.path, req.line, "PRD007", f"{req.req_id} 第一项要写功能描述，并以「主线 **<节点 ID>**」锚定主流程"))
        for number in req.malformed_acceptance_lines:
            out.append(Finding(prd.path, number, "PRD008", f"{req.req_id} 的验收格式不对，写成「- **验收 AC<n>**：」或「- **验收 AC<n>**（端）：」"))
        if not req.acceptances and not req.malformed_acceptance_lines:
            out.append(Finding(prd.path, req.line, "PRD008", f"{req.req_id} 没有验收标准"))
        seen: Dict[int, int] = {}
        for acceptance in req.acceptances:
            if acceptance.number in seen:
                out.append(Finding(prd.path, acceptance.line, "PRD009", f"{req.req_id} 的 AC{acceptance.number} 重复（首次在第 {seen[acceptance.number]} 行）"))
            seen.setdefault(acceptance.number, acceptance.line)
            text = acceptance.text
            positions = [text.find(word) for word in ("Given", "When", "Then")]
            if -1 in positions or positions != sorted(positions):
                out.append(Finding(prd.path, acceptance.line, "PRD010", f"{req.req_id}/AC{acceptance.number} 要按 Given / When / Then 顺序写全"))
            unquoted = re.sub(r"「[^」]*」|“[^”]*”|\"[^\"]*\"", "", text)
            for word in BANNED_IN_ACCEPTANCE:
                if word in unquoted:
                    out.append(Finding(prd.path, acceptance.line, "PRD011", f"{req.req_id}/AC{acceptance.number} 含不可判定措辞「{word}」，改成具体值或可观测结果"))
    return out


def check_user_stories(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    span = prd.section("用户场景与故事")
    anchor_line = span[0] - 1 if span else 1
    story_tables = [t for t in prd.tables_in("用户场景与故事") if t.column("故事 ID") is not None]
    if not story_tables:
        out.append(Finding(prd.path, anchor_line, "PRD012", "「用户场景与故事」里没有含「故事 ID」「关联 REQ」列的用户故事表"))
        return out
    defined = {req.req_id for req in prd.requirements}
    referenced = set()
    seen_ids: Dict[str, int] = {}
    for table in story_tables:
        id_col, req_col, prio_col = table.column("故事 ID"), table.column("关联 REQ"), table.column("优先级")
        if req_col is None:
            out.append(Finding(prd.path, anchor_line, "PRD012", "用户故事表缺「关联 REQ」列"))
            continue
        if prio_col is None:
            out.append(Finding(prd.path, anchor_line, "PRD013", "用户故事表缺「优先级」列"))
        for line, cells in table.rows:
            story = cells[id_col].strip() if id_col < len(cells) else ""
            if not US_ID_RE.match(story):
                out.append(Finding(prd.path, line, "PRD013", f"故事 ID「{story}」应为 US-NNN"))
            elif story in seen_ids:
                out.append(Finding(prd.path, line, "PRD013", f"故事 ID {story} 重复"))
            seen_ids.setdefault(story, line)
            if prio_col is not None and prio_col < len(cells) and cells[prio_col].strip() not in PRIORITIES:
                out.append(Finding(prd.path, line, "PRD013", f"{story} 的优先级「{cells[prio_col].strip()}」应为 P0 / P1 / P2"))
            refs = re.findall(r"REQ-[A-Z0-9-]*[A-Z0-9]", cells[req_col]) if req_col < len(cells) else []
            if not refs:
                out.append(Finding(prd.path, line, "PRD012", f"{story} 的「关联 REQ」为空"))
            for ref in refs:
                referenced.add(ref)
                if ref not in defined:
                    out.append(Finding(prd.path, line, "PRD012", f"{story} 关联的 {ref} 在本文没有定义"))
    for req in prd.requirements:
        if req.req_id not in referenced:
            out.append(Finding(prd.path, req.line, "PRD012", f"{req.req_id} 没有被任何用户故事的「关联 REQ」引用"))
    return out


def check_open_items(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    for table in prd.tables_in("待确认 Open Items"):
        id_col = table.column("ID")
        if id_col is None:
            continue
        for line, cells in table.rows:
            item = cells[id_col].strip("` ") if id_col < len(cells) else ""
            if item and not OPEN_ITEM_ID_RE.match(item):
                out.append(Finding(prd.path, line, "PRD014", f"待确认项 ID「{item}」应为 Q-<语义缩写>，不用数字序号"))
    return out


def check_document_info(prd: Prd) -> List[Finding]:
    out: List[Finding] = []
    span = prd.section("文档信息")
    anchor_line = span[0] - 1 if span else 1
    version = prd.info_value("文档版本")
    if version is None or not version[1]:
        out.append(Finding(prd.path, anchor_line, "PRD015", "文档信息缺少「文档版本」"))
    else:
        latest = latest_changelog_version(prd)
        if latest is None:
            out.append(Finding(prd.path, version[0], "PRD015", "附录里没有版本记录表"))
        elif latest[1] != version[1]:
            out.append(Finding(prd.path, version[0], "PRD015", f"文档版本 {version[1]} 与版本记录首行 {latest[1]} 不一致"))
    status = prd.info_value("状态")
    if status is None or status[1] not in STATUSES:
        value = status[1] if status else "（缺失）"
        out.append(Finding(prd.path, status[0] if status else anchor_line, "PRD021", f"状态「{value}」应为 {' / '.join(STATUSES)} 之一"))
    prototype = prd.info_value("原型")
    if prototype is None or not prototype[1]:
        out.append(Finding(prd.path, prototype[0] if prototype else anchor_line, "PRD021", "「原型」不留空，没有就写「暂无原型（仅文字需求）」"))
    return out


def latest_changelog_version(prd: Prd):
    for table in prd.tables_in("附录"):
        col = table.column("版本")
        if col is not None and table.rows:
            line, cells = table.rows[0]
            return line, cells[col].strip()
    return None


def check_non_goals(prd: Prd) -> List[Finding]:
    lines = prd.section_lines("非目标")
    if lines and not any(re.match(r"^\s*[-*]\s+\S", text) for _, text in lines):
        return [Finding(prd.path, lines[0][0] - 1, "PRD020", "「非目标」至少列一条，并写明原因")]
    return []


def check_duplicate_ids(prds: List[Prd], selected) -> List[Finding]:
    out: List[Finding] = []
    first: Dict[str, Path] = {}
    for prd in prds:
        for req in prd.requirements:
            if req.req_id in first:
                if selected is None or prd.path.resolve() in selected:
                    out.append(Finding(prd.path, req.line, "PRD006", f"{req.req_id} 已在 {first[req.req_id].name} 定义，需求 ID 全仓唯一"))
            else:
                first[req.req_id] = prd.path
    return out


def slugs_of(path: Path) -> set:
    lines = path.read_text(encoding="utf-8").splitlines()
    counts: Dict[str, int] = {}
    slugs = set()
    for _, line in iter_markdown_lines(lines):
        match = re.match(r"^#{1,6}\s+(.*?)\s*#*\s*$", line)
        if not match:
            continue
        base = heading_slug(match.group(1))
        n = counts.get(base, 0)
        slugs.add(base if n == 0 else f"{base}-{n}")
        counts[base] = n + 1
    return slugs


def check_links(root: Path, path: Path) -> List[Finding]:
    out: List[Finding] = []
    lines = path.read_text(encoding="utf-8").splitlines()
    for number, line in iter_markdown_lines(lines):
        for match in LINK_RE.finditer(re.sub(r"`[^`]*`", "", line)):
            target = match.group(2)
            if re.match(r"^[a-z]+:", target):
                continue
            file_part, _, anchor = target.partition("#")
            anchor = unquote(anchor)
            target_path = (path.parent / file_part).resolve() if file_part else path
            if file_part and not target_path.exists():
                out.append(Finding(path, number, "PRD018", f"链接目标不存在：{target}"))
                continue
            if anchor and target_path.suffix == ".md" and anchor not in slugs_of(target_path):
                out.append(Finding(path, number, "PRD018", f"锚点不存在：{target}"))
    return out


def main(argv: Sequence[str]) -> int:
    root = Path.cwd()
    targets = [Path(arg) for arg in argv] or None
    findings = lint(root, targets)
    for finding in findings:
        print(finding.format(root))
    errors = sum(1 for f in findings if f.error)
    checked = len(targets) if targets else len(discover_prds(root))
    print(f"prd_lint: 检查 {checked} 份 PRD，{errors} 个错误")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
