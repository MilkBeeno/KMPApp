"""prd_lint 与 trace_check 的单元测试。运行：python3 -m unittest discover -s tools/spec-check/tests"""
from __future__ import annotations

import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import prd_lint  # noqa: E402
import trace_check  # noqa: E402

PRD = textwrap.dedent(
    """\
    # 计数器 · 点击计数 PRD

    **目录**

    1. [文档信息](#文档信息)
    2. [详细功能需求](#详细功能需求)

    ## 文档信息

    | 项目 | 内容 |
    | --- | --- |
    | 文档版本 | 1.1 |
    | 状态 | {status} |
    | 模块 | counter |
    | 原型 | 暂无原型（仅文字需求） |

    ## 背景与目标

    首页需要一个能验证三端共享状态的交互。

    ### 目标用户

    | 用户角色 | 画像描述 | 核心诉求 | 当前痛点 | 使用频率 |
    | --- | --- | --- | --- | --- |
    | 体验者 | 第一次打开应用的人 | 确认应用能交互 | 无 | 低 |

    ## 用户场景与故事

    | 故事 ID | 角色 | 动作 | 价值 | 优先级 | 验收标准 | 关联 REQ |
    | --- | --- | --- | --- | --- | --- | --- |
    | US-001 | 体验者 | 我希望点按钮能计数 | 以便确认应用能交互 | P0 | 1. 点击后计数加一 | REQ-APP-COUNTER-INCREMENT |

    > 优先级判据：P0 = 首页唯一的交互失效。

    ## 主流程

    ```mermaid
    flowchart TB
      HOME["首页"] -->|点击| HOME_COUNTED["计数加一"]
    ```

    ## 非目标

    - **不持久化计数**——进程被杀后归零即可，本期只验证界面状态。

    ## 详细功能需求

    ### REQ-APP-COUNTER-INCREMENT 点击计数

    - **功能描述**：主线 **HOME** 的核心一步——用户点计数按钮，计数加一。
    - **验收 AC1**：Given 按钮显示「Clicked 0 times」；When 点击按钮 1 次；Then 按钮文案变为「Clicked 1 times」。
    - **验收 AC2**（Android / iOS）：Given 按钮显示「Clicked 3 times」；When 旋转屏幕；Then 按钮文案仍为「Clicked 3 times」。

    ## 待确认 Open Items

    | ID | 项 | 建议默认值 | 责任人 | 是否阻塞交付 |
    | --- | --- | --- | --- | --- |
    | `Q-RESET` | 要不要重置按钮 | 不要 | 产品 | 不阻塞 |

    ## 关联文档

    | 文档 | 它管什么 | 与本册的界 |
    | --- | --- | --- |
    | [测试计划](increment-test-plan.md) | 验收怎么测 | — |

    ## 附录

    ### 版本记录

    | 版本 | 日期 | 变更类型 | 变更摘要 |
    | --- | --- | --- | --- |
    | 1.1 | 2026-12-21 | 修订级 | 补旋转验收 |
    | 1.0 | 2026-12-20 | 范围级 | 基线 |
    """
)

PLAN = textwrap.dedent(
    """\
    # 点击计数 测试计划

    | 验收 | 层 | 端 | 说明 |
    | --- | --- | --- | --- |
    | REQ-APP-COUNTER-INCREMENT/AC1 | unit | 全部 | CounterTest |
    | REQ-APP-COUNTER-INCREMENT/AC2 | manual | Android, iOS | 点 3 次后旋转屏幕，按钮仍显示「Clicked 3 times」 |
    """
)

TEST_SOURCE = textwrap.dedent(
    """\
    package com.hlc.kmpapp

    import com.hlc.kmpapp.testing.Verifies
    import kotlin.test.Test

    class CounterTest {
        @Test
        @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")
        fun incrementAddsOne() {}
    }
    """
)

SPEC = textwrap.dedent(
    """\
    ## ADDED Requirements

    ### Requirement: Counter increments
    The home screen SHALL increase the counter by one on each click.
    承接 REQ-APP-COUNTER-INCREMENT。
    """
)


class Project:
    def __init__(self, status: str = "已发布") -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.root = Path(self._tmp.name)
        self.prd = self.write("docs/product/counter/increment-prd.md", PRD.replace("{status}", status))
        self.plan = self.write("docs/product/counter/increment-test-plan.md", PLAN)
        self.test = self.write("shared/src/commonTest/kotlin/com/hlc/kmpapp/CounterTest.kt", TEST_SOURCE)
        self.spec = self.write("openspec/changes/add-counter/specs/counter/spec.md", SPEC)

    def write(self, relative: str, text: str) -> Path:
        path = self.root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
        return path

    def edit(self, path: Path, old: str, new: str) -> None:
        text = path.read_text(encoding="utf-8")
        assert old in text, old
        path.write_text(text.replace(old, new, 1), encoding="utf-8")

    def lint_rules(self):
        return sorted({f.rule for f in prd_lint.lint(self.root) if f.error})

    def trace(self, strict: bool = False):
        return trace_check.check(self.root, strict)

    def trace_rules(self, strict: bool = False, errors: bool = True):
        return sorted({f.rule for f in self.trace(strict) if f.error == errors})

    def close(self) -> None:
        self._tmp.cleanup()


class PrdLintTest(unittest.TestCase):
    def setUp(self) -> None:
        self.project = Project()
        self.addCleanup(self.project.close)

    def test_valid_prd_passes(self):
        self.assertEqual([], [f.format(self.project.root) for f in prd_lint.lint(self.project.root)])

    def test_missing_and_misordered_chapters(self):
        self.project.edit(self.project.prd, "## 非目标", "## 范围外")
        self.assertEqual(["PRD001", "PRD002"], self.project.lint_rules())
        self.project.edit(self.project.prd, "## 范围外", "## 非目标")
        self.project.edit(self.project.prd, "## 背景与目标", "## 背景与目标X")
        self.project.edit(self.project.prd, "## 待确认 Open Items", "## 待确认 Open Items\n\n## 背景与目标")
        self.assertIn("PRD003", self.project.lint_rules())

    def test_requirement_format(self):
        self.project.edit(self.project.prd, "### REQ-APP-COUNTER-INCREMENT 点击计数", "### REQ-APP-COUNTER-INCREMENT 点击计数（P0）")
        self.project.edit(self.project.prd, "主线 **HOME** 的", "首页的")
        self.assertEqual(["PRD005", "PRD007"], self.project.lint_rules())

    def test_bad_scope(self):
        self.project.edit(self.project.prd, "### REQ-APP-COUNTER-INCREMENT", "### REQ-BE-COUNTER-INCREMENT")
        self.assertIn("PRD005", self.project.lint_rules())

    def test_acceptance_rules(self):
        self.project.edit(self.project.prd, "- **验收 AC2**", "- **验收 AC1**")
        self.project.edit(self.project.prd, "When 点击按钮 1 次；Then", "Then 计数正确；When 点击按钮 1 次；")
        self.assertEqual(["PRD009", "PRD010", "PRD011"], self.project.lint_rules())

    def test_banned_words_inside_quotes_are_allowed(self):
        self.project.edit(self.project.prd, "变为「Clicked 1 times」", "变为「正常」")
        self.assertEqual([], self.project.lint_rules())

    def test_unnumbered_acceptance(self):
        self.project.edit(self.project.prd, "- **验收 AC1**", "- **验收**")
        self.assertEqual(["PRD008"], self.project.lint_rules())

    def test_malformed_acceptance_lines(self):
        self.project.edit(self.project.prd, "- **验收 AC2**（Android / iOS）：", "- **验收 AC2：**")
        self.assertEqual(["PRD008"], self.project.lint_rules())

    def test_half_width_platform_note_and_star_bullet(self):
        self.project.edit(self.project.prd, "- **验收 AC2**（Android / iOS）：", "* **验收 AC2**(Android / iOS)：")
        self.assertEqual([], self.project.lint_rules())

    def test_short_table_separator(self):
        self.project.edit(self.project.prd, "| --- | --- | --- | --- | --- | --- | --- |", "|:-|-|-|-|-|-|-|")
        self.assertEqual([], self.project.lint_rules())

    def test_mermaid_placeholder(self):
        self.project.edit(self.project.prd, 'HOME["首页"]', 'HOME["{列表页}"]')
        self.assertEqual(["PRD019"], self.project.lint_rules())

    def test_percent_encoded_anchor(self):
        self.project.edit(self.project.prd, "2. [详细功能需求](#详细功能需求)", "2. [详细功能需求](#%E8%AF%A6%E7%BB%86%E5%8A%9F%E8%83%BD%E9%9C%80%E6%B1%82)")
        self.assertEqual([], self.project.lint_rules())

    def test_user_story_links(self):
        self.project.edit(self.project.prd, "| P0 | 1. 点击后计数加一 | REQ-APP-COUNTER-INCREMENT |", "| P5 | 1. 点击后计数加一 | REQ-APP-COUNTER-RESET |")
        self.assertEqual(["PRD012", "PRD013"], self.project.lint_rules())

    def test_document_info(self):
        self.project.edit(self.project.prd, "| 文档版本 | 1.1 |", "| 文档版本 | 1.2 |")
        self.project.edit(self.project.prd, "| 原型 | 暂无原型（仅文字需求） |", "| 原型 |  |")
        self.assertEqual(["PRD015", "PRD021"], self.project.lint_rules())

    def test_text_rules(self):
        self.project.edit(self.project.prd, "## 主流程", "## 主流程\n\n详见 §5，以本文为准。\n\n> 📝 说明\n\n{功能名}")
        self.project.edit(self.project.prd, "## 非目标\n\n- **不持久化计数**", "## 非目标\n\n**不持久化计数**")
        self.project.edit(self.project.prd, "`Q-RESET`", "`Q-001`")
        self.assertEqual(["PRD014", "PRD016", "PRD017", "PRD019", "PRD020"], self.project.lint_rules())

    def test_numbered_heading(self):
        self.project.edit(self.project.prd, "### 目标用户", "### 2.1 目标用户")
        self.assertEqual(["PRD004"], self.project.lint_rules())

    def test_links_and_anchors(self):
        self.project.edit(self.project.prd, "[测试计划](increment-test-plan.md)", "[测试计划](missing.md)")
        self.project.edit(self.project.prd, "2. [详细功能需求](#详细功能需求)", "2. [详细功能需求](#不存在)\n3. [Open](#待确认-open-items)")
        findings = [f for f in prd_lint.lint(self.project.root) if f.rule == "PRD018"]
        self.assertEqual(2, len(findings))

    def test_duplicate_ids_across_files(self):
        self.project.write("docs/product/other/prd.md", PRD.replace("{status}", "草稿"))
        self.assertIn("PRD006", self.project.lint_rules())

    def test_overview_prd_skips_skeleton(self):
        self.project.write("docs/product/counter/prd.md", "# 计数器模块\n\n只是一份总纲。\n")
        self.assertEqual([], self.project.lint_rules())


class TraceCheckTest(unittest.TestCase):
    def test_app_ui_wrapper_is_ui_but_view_model_wrapper_is_unit(self):
        path = Path("shared/src/commonTest/kotlin/Test.kt")
        self.assertEqual("ui", trace_check.test_layer(path, "fun renders() = runAppTest(backend) {}"))
        self.assertEqual("unit", trace_check.test_layer(path, "fun state() = runViewModelTest {}"))

    def setUp(self) -> None:
        self.project = Project()
        self.addCleanup(self.project.close)

    def test_complete_chain_passes(self):
        self.assertEqual([], [f.format(self.project.root) for f in self.project.trace()])

    def test_dangling_references_are_errors_in_any_status(self):
        project = Project(status="草稿")
        self.addCleanup(project.close)
        project.edit(project.test, "INCREMENT/AC1", "INCREMENT/AC9")
        project.edit(project.spec, "承接 REQ-APP-COUNTER-INCREMENT", "承接 REQ-APP-COUNTER-RESET")
        self.assertEqual(["TRACE02", "TRACE10"], project.trace_rules())

    def test_archived_changes_may_mention_retired_requirements(self):
        self.project.write(
            "openspec/changes/archive/2026-01-01-old/specs/old/spec.md", "承接 REQ-APP-COUNTER-RETIRED。\n",
        )
        self.assertEqual([], self.project.trace_rules())
        self.project.write("openspec/changes/live/specs/old/spec.md", "承接 REQ-APP-COUNTER-RETIRED。\n")
        self.assertEqual(["TRACE10"], self.project.trace_rules())

    def test_bad_reference_format(self):
        self.project.edit(self.project.test, '"REQ-APP-COUNTER-INCREMENT/AC1"', '"REQ-APP-COUNTER-INCREMENT/AC1", "COUNTER-1"')
        self.assertEqual(["TRACE01"], self.project.trace_rules())

    def test_plan_row_rules(self):
        self.project.edit(self.project.plan, "| manual | Android, iOS | 点 3 次后旋转屏幕，按钮仍显示「Clicked 3 times」 |", "| manual | Desktop |  |")
        self.assertEqual(["TRACE04", "TRACE05"], self.project.trace_rules())

    def test_released_prd_requires_full_coverage(self):
        self.project.edit(self.project.plan, "| REQ-APP-COUNTER-INCREMENT/AC2 | manual |", "| REQ-APP-COUNTER-INCREMENT/AC2 | ui |")
        self.project.edit(self.project.test, '@Verifies("REQ-APP-COUNTER-INCREMENT/AC1")', "")
        self.assertEqual(["TRACE08"], self.project.trace_rules())
        self.assertEqual(2, sum(1 for f in self.project.trace() if f.rule == "TRACE08"))

    def test_in_progress_prd_reports_warnings(self):
        project = Project(status="开发中")
        self.addCleanup(project.close)
        project.plan.unlink()
        self.assertEqual([], project.trace_rules())
        self.assertEqual(["TRACE06"], project.trace_rules(errors=False))
        self.assertEqual(["TRACE06"], project.trace_rules(strict=True))

    def test_missing_plan_row(self):
        self.project.edit(self.project.plan, "| REQ-APP-COUNTER-INCREMENT/AC2 | manual | Android, iOS | 点 3 次后旋转屏幕，按钮仍显示「Clicked 3 times」 |\n", "")
        self.assertEqual(["TRACE07"], self.project.trace_rules())

    def test_orphan_plan_and_missing_spec(self):
        self.project.write("docs/product/counter/reset-test-plan.md", PLAN)
        self.project.spec.unlink()
        self.assertEqual(["TRACE03"], self.project.trace_rules())
        self.assertEqual(["TRACE09"], self.project.trace_rules(errors=False))

    def test_empty_row_does_not_swallow_table(self):
        self.project.edit(self.project.plan, "| REQ-APP-COUNTER-INCREMENT/AC1 |", "|  |  |  |  |\n| REQ-APP-COUNTER-INCREMENT/AC9 |")
        self.assertIn("TRACE02", self.project.trace_rules())

    def test_plan_placeholders(self):
        self.project.edit(self.project.plan, "点 3 次后旋转屏幕", "{操作步骤}")
        self.assertEqual(["TRACE11"], self.project.trace_rules())

    def test_commented_verifies_does_not_count(self):
        self.project.edit(self.project.test, '@Verifies("REQ-APP-COUNTER-INCREMENT/AC1")', '// @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")')
        self.assertEqual(["TRACE08"], self.project.trace_rules())

    def test_ui_row_needs_ui_layer_test(self):
        self.project.edit(self.project.plan, "| REQ-APP-COUNTER-INCREMENT/AC1 | unit | 全部 | CounterTest |", "| REQ-APP-COUNTER-INCREMENT/AC1 | unit | 全部 | CounterTest |\n| REQ-APP-COUNTER-INCREMENT/AC1 | ui | Web | HomeScreenUiTest |")
        self.assertEqual(["TRACE08"], self.project.trace_rules())
        self.assertIn("只有 unit 层", next(f.message for f in self.project.trace() if f.rule == "TRACE08"))
        self.project.write(
            "shared/src/wasmJsTest/kotlin/com/hlc/kmpapp/HomeScreenUiTest.kt",
            'class HomeScreenUiTest {\n    @Test\n    @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")\n    fun showsCount() = runComposeUiTest { }\n}\n',
        )
        self.assertEqual([], self.project.trace_rules())

    def test_platform_row_needs_platform_source_set(self):
        self.project.edit(self.project.plan, "| REQ-APP-COUNTER-INCREMENT/AC1 | unit |", "| REQ-APP-COUNTER-INCREMENT/AC1 | platform |")
        self.assertEqual(["TRACE08"], self.project.trace_rules())
        self.project.write(
            "shared/src/androidUnitTest/kotlin/com/hlc/kmpapp/PlatformCounterTest.kt",
            'class PlatformCounterTest {\n    @Test\n    @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")\n    fun keepsCount() { }\n}\n',
        )
        self.assertEqual([], self.project.trace_rules())

    def test_generic_req_id_wording_in_openspec(self):
        self.project.write("openspec/changes/add-counter/design.md", "每个 Requirement 下一行写它承接的 REQ-ID。\n")
        self.assertEqual([], self.project.trace_rules())

    def test_spec_coverage_only_counts_specs(self):
        self.project.spec.unlink()
        self.project.write("openspec/changes/add-counter/proposal.md", "涉及 REQ-APP-COUNTER-INCREMENT。\n")
        self.assertEqual(["TRACE09"], self.project.trace_rules(errors=False))

    def test_draft_prd_skips_coverage(self):
        project = Project(status="草稿")
        self.addCleanup(project.close)
        project.plan.unlink()
        project.test.unlink()
        self.assertEqual([], [f.rule for f in project.trace()])


if __name__ == "__main__":
    unittest.main()
