#!/usr/bin/env python3
"""
检查需求追溯链：PRD 验收（REQ-ID/ACn）↔ 测试计划 ↔ 测试代码里的 @Verifies ↔ OpenSpec。

用法（在项目根目录）：
    python3 tools/spec-check/trace_check.py            # 按 PRD 状态决定覆盖缺口是 error 还是 warning
    python3 tools/spec-check/trace_check.py --strict   # 覆盖缺口一律算 error

覆盖要求随 PRD「文档信息」里的状态变化：
    草稿 / 评审中 / 已确认 / 归档   不要求覆盖，只检查已有引用是否有效
    开发中                           覆盖缺口报 warning（里程碑还没做完）
    已发布                           覆盖缺口报 error
无论状态如何，指向不存在验收的引用都是 error。有 error 时退出码为 1。
"""
from __future__ import annotations

import re
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set

sys.path.insert(0, str(Path(__file__).resolve().parent))

from specdocs import (  # noqa: E402
    AC_REF_RE,
    PLACEHOLDER_RE,
    REQ_ID_TOKEN_RE,
    Finding,
    Prd,
    collect_acceptance_refs,
    discover_prds,
    discover_test_plans,
    iter_markdown_lines,
    parse_prd,
    parse_tables,
    test_plan_for,
)

LAYERS = ("unit", "ui", "platform", "manual")
AUTOMATED_LAYERS = ("unit", "ui", "platform")
PLATFORMS = ("全部", "Android", "iOS", "Web")
VERIFIES_RE = re.compile(r"@Verifies\s*\(([^)]*)\)", re.S)
STRING_RE = re.compile(r'"([^"\\]*)"')
TEST_SOURCE_GLOB = "*/src/*Test/kotlin/**/*.kt"
UI_TEST_MARKER_RE = re.compile(r"\b(?:runComposeUiTest|runAppTest)\b")
COMMON_TEST_SOURCE_SET = "commonTest"
ARCHIVE_DIR = "archive"
EXCLUDED_MODULES = {"detekt-rules"}


@dataclass
class PlanRow:
    path: Path
    line: int
    ref: str
    layer: str
    platforms: str
    note: str


@dataclass
class TestRef:
    path: Path
    line: int
    ref: str
    layer: str = ""


def coverage_severity(prd: Prd, strict: bool) -> Optional[bool]:
    """覆盖缺口是否算 error；None 表示不检查覆盖。"""
    if strict:
        return True
    status = prd.status
    if status == "已发布":
        return True
    if status == "开发中":
        return False
    return None


def parse_test_plan(path: Path) -> List[PlanRow]:
    lines = path.read_text(encoding="utf-8").splitlines()
    rows: List[PlanRow] = []
    for table in parse_tables(list(iter_markdown_lines(lines))):
        ref_col, layer_col = table.column("验收"), table.column("层")
        if ref_col is None or layer_col is None:
            continue
        plat_col, note_col = table.column("端"), table.column("说明")
        for line, cells in table.rows:
            def cell(index: Optional[int]) -> str:
                return cells[index].strip("` ") if index is not None and index < len(cells) else ""
            rows.append(PlanRow(path, line, cell(ref_col), cell(layer_col), cell(plat_col), cell(note_col)))
    return rows


def scan_verifies(root: Path) -> List[TestRef]:
    refs: List[TestRef] = []
    for path in sorted(root.glob(TEST_SOURCE_GLOB)):
        if path.relative_to(root).parts[0] in EXCLUDED_MODULES or "build" in path.parts:
            continue
        text = strip_comments(path.read_text(encoding="utf-8"))
        layer = test_layer(path.relative_to(root), text)
        for match in VERIFIES_RE.finditer(text):
            line = text.count("\n", 0, match.start()) + 1
            for value in STRING_RE.findall(match.group(1)):
                refs.append(TestRef(path, line, value, layer))
    return refs


def test_layer(relative_path: Path, source: str) -> str:
    """测试文件属于哪一层：用了 runComposeUiTest 或项目 runAppTest 包装器是 ui；其余按源集分，commonTest 是 unit，平台源集是 platform。"""
    if UI_TEST_MARKER_RE.search(source):
        return "ui"
    return "unit" if relative_path.parts[2] == COMMON_TEST_SOURCE_SET else "platform"


def strip_comments(source: str) -> str:
    """把 Kotlin 注释替换成等长空白（保留换行），注释掉的 @Verifies 不算数。"""
    def blank(match: "re.Match[str]") -> str:
        return re.sub(r"[^\n]", " ", match.group(0))
    return re.sub(r"/\*.*?\*/|//[^\n]*", blank, source, flags=re.S)


def scan_openspec(root: Path) -> Dict[str, List[TestRef]]:
    found: Dict[str, List[TestRef]] = {}
    base = root / "openspec"
    if not base.is_dir():
        return found
    for path in sorted(base.rglob("*.md")):
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
            for token in REQ_ID_TOKEN_RE.findall(line):
                found.setdefault(token, []).append(TestRef(path, number, token))
    return found


def check(root: Path, strict: bool = False) -> List[Finding]:
    prds = [parse_prd(path) for path in discover_prds(root)]
    acceptance_refs = collect_acceptance_refs(prds)
    req_ids = {req.req_id: prd for prd in prds for req in prd.requirements}
    test_refs = scan_verifies(root)
    spec_tokens = scan_openspec(root)
    spec_reqs = {token for token, places in spec_tokens.items() if any("specs" in p.path.relative_to(root).parts for p in places)}
    verified_layers: Dict[str, Set[str]] = {}
    for test_ref in test_refs:
        verified_layers.setdefault(test_ref.ref, set()).add(test_ref.layer)
    out: List[Finding] = []

    for test_ref in test_refs:
        if not AC_REF_RE.match(test_ref.ref):
            out.append(Finding(test_ref.path, test_ref.line, "TRACE01", f"@Verifies 引用「{test_ref.ref}」格式不对，应为 REQ-…/AC<n>"))
        elif test_ref.ref not in acceptance_refs:
            out.append(Finding(test_ref.path, test_ref.line, "TRACE02", f"@Verifies 引用的 {test_ref.ref} 在 PRD 里不存在"))

    plans_by_path = {path: parse_test_plan(path) for path in discover_test_plans(root)}
    prd_paths = {prd.path for prd in prds}
    for plan_path, rows in plans_by_path.items():
        owner = [p for p in prd_paths if test_plan_for(p) == plan_path]
        if not owner:
            out.append(Finding(plan_path, 1, "TRACE03", "找不到对应的 PRD（<feature>-test-plan.md 对应 <feature>-prd.md）"))
        for row in rows:
            if not AC_REF_RE.match(row.ref):
                out.append(Finding(plan_path, row.line, "TRACE01", f"验收引用「{row.ref}」格式不对，应为 REQ-…/AC<n>"))
            elif row.ref not in acceptance_refs:
                out.append(Finding(plan_path, row.line, "TRACE02", f"{row.ref} 在 PRD 里不存在"))
            if row.layer not in LAYERS:
                out.append(Finding(plan_path, row.line, "TRACE04", f"层「{row.layer}」应为 {' / '.join(LAYERS)} 之一"))
            platforms = [p.strip() for p in re.split(r"[,，、/]", row.platforms) if p.strip()]
            if not platforms or any(p not in PLATFORMS for p in platforms):
                out.append(Finding(plan_path, row.line, "TRACE04", f"端「{row.platforms}」应为 {' / '.join(PLATFORMS)}，多端用逗号分隔"))
            leftovers = [c for c in (row.ref, row.layer, row.platforms, row.note) if PLACEHOLDER_RE.search(c)]
            if leftovers:
                out.append(Finding(plan_path, row.line, "TRACE11", f"模板占位未替换：{PLACEHOLDER_RE.search(leftovers[0]).group(0)}"))
            if row.layer == "manual" and not row.note:
                out.append(Finding(plan_path, row.line, "TRACE05", f"{row.ref} 是手动验证，「说明」要写操作步骤与期望结果"))

    for prd in prds:
        if not prd.is_feature_prd:
            continue
        severity = coverage_severity(prd, strict)
        if severity is None:
            continue
        plan_path = test_plan_for(prd.path)
        rows = plans_by_path.get(plan_path, [])
        if plan_path not in plans_by_path:
            out.append(Finding(prd.path, 1, "TRACE06", f"缺少测试计划 {plan_path.name}", error=severity))
        planned: Dict[str, List[PlanRow]] = {}
        for row in rows:
            planned.setdefault(row.ref, []).append(row)
        for req in prd.requirements:
            for acceptance in req.acceptances:
                ref = f"{req.req_id}/AC{acceptance.number}"
                if plan_path in plans_by_path and ref not in planned:
                    out.append(Finding(prd.path, acceptance.line, "TRACE07", f"{ref} 不在测试计划里", error=severity))
                for row in planned.get(ref, []):
                    if row.layer in AUTOMATED_LAYERS and row.layer not in verified_layers.get(ref, set()):
                        others = "、".join(sorted(verified_layers.get(ref, set())))
                        hint = f"（只有 {others} 层的测试引用了它）" if others else ""
                        out.append(Finding(row.path, row.line, "TRACE08", f"{ref} 计划为 {row.layer} 测试，但没有 {row.layer} 层的测试用 @Verifies 引用它{hint}", error=severity))
            if req.req_id not in spec_reqs:
                out.append(Finding(prd.path, req.line, "TRACE09", f"{req.req_id} 没有在 openspec 的任何 spec 里被承接", error=False))

    for token, places in spec_tokens.items():
        if token not in req_ids:
            for place in places:
                # 归档的变更是历史记录：它引用的需求后来可能已经退役、PRD 也删了
                if ARCHIVE_DIR in place.path.parts:
                    continue
                out.append(Finding(place.path, place.line, "TRACE10", f"{token} 在 PRD 里不存在"))
    return out


def main(argv: Sequence[str]) -> int:
    root = Path.cwd()
    strict = "--strict" in argv
    findings = check(root, strict)
    for finding in findings:
        print(finding.format(root))
    errors = sum(1 for f in findings if f.error)
    warnings = len(findings) - errors
    print(f"trace_check: {errors} 个错误，{warnings} 个警告")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
