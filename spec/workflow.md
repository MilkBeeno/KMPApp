# 从需求到代码：KMPApp 工作流程

本文说明一个需求在 KMPApp 里怎么从 PRD 走到合并进 `main` 的代码：每一步的产物放在哪、谁读什么、怎么验证、什么算完成。流程改编自 cellor-core，去掉了 TypeScript 专用的部分（Prism 契约层、bun 脚本、jest），换成 Kotlin Multiplatform 的对应做法。

## 全链路

```mermaid
flowchart LR
  PRD["PRD<br/>docs/product/{module}/"]
  SPEC["OpenSpec change<br/>openspec/changes/{id}/"]
  CODE["实现<br/>shared/src/commonMain/"]
  PLAN["测试计划<br/>docs/product/{module}/"]
  TEST["测试<br/>shared/src/commonTest/"]
  PR["Draft PR → main"]
  PRD -->|REQ-ID| SPEC -->|tasks.md 里程碑| CODE --> TEST --> PR
  PRD -->|"REQ-ID/ACn"| PLAN -->|"@Verifies"| TEST
  PR -. 全部里程碑合并后 .-> ARCHIVE["openspec archive<br/>并入 openspec/specs/"]
```

一条需求靠 **REQ-ID**（如 `REQ-APP-COUNTER-INCREMENT`）串起各层：PRD 里定义，spec Requirement 里承接。每条验收再细到 **`REQ-ID/AC<n>`**：测试计划给它选测试层，测试代码用 `@Verifies` 引用它。`tools/spec-check/` 下的两个脚本核对这条链。

## 文件放在哪

| 产物 | 位置 | 谁写 | 规则 |
| --- | --- | --- | --- |
| PRD | `docs/product/<module>/<feature>-prd.md` | 产品 / AI 协助 | [`kmp-prd`](skills/kmp-prd/SKILL.md) |
| 模块总纲 | `docs/product/<module>/prd.md` | 产品 | 同上 |
| 测试计划 | `docs/product/<module>/<feature>-test-plan.md` | 开发 / 测试 | [`kmp-test`](skills/kmp-test/SKILL.md) |
| 设计方案与任务 | `openspec/changes/<change-id>/`（proposal、design、specs、tasks） | 开发 | [`kmp-delivery`](skills/kmp-delivery/SKILL.md) 第 ② 步 |
| 已生效的规格 | `openspec/specs/<capability>/spec.md` | `openspec archive` 生成 | 不手改 |
| 共享界面与业务 | `shared/src/commonMain/kotlin/com/hlc/kmpapp/` | 开发 | [设计规范](../docs/design-system/README.md)、detekt 规则 |
| 平台实现 | `shared/src/{androidMain,iosMain,wasmJsMain}/` | 开发 | `expect`/`actual` |
| 界面文案 | `shared/src/commonMain/composeResources/values/strings.xml` | 开发 | 文案字面量以 PRD 为准 |
| 测试 | `shared/src/commonTest/kotlin/`（三端共享）；平台专属放 `androidUnitTest` / `iosTest` / `wasmJsTest` | 开发 | [`kmp-test`](skills/kmp-test/SKILL.md) |
| testTag | 界面代码旁的 `<Screen>TestTags` 对象 | 开发 | `<module>.<screen>.<element>`，detekt `TestTagNaming` |
| 检查脚本 | `tools/spec-check/` | — | `prd_lint.py`、`trace_check.py` |
| 各端入口 | `androidApp/`、`iosApp/`、`webApp/` | 开发 | 只做宿主，不放业务 |

## 生命周期

| 阶段 | 做什么 | 先读 | 产物 | 通过条件 |
| --- | --- | --- | --- | --- |
| ① 冻结范围 | 问清需求，定范围和非目标 | `kmp-prd` 反向提问 8 问 | 一句话范围 + 非目标 | 需求方确认 |
| ② 写文档 | 建分支，写 PRD、测试计划和 OpenSpec change | `kmp-prd`、`kmp-test`、`kmp-delivery` ② | PRD；测试计划；change 四件套 | `prd_lint.py` 与 `trace_check.py` 无 error；PRD 自检全过；`openspec validate --strict` 通过 |
| ③ 评审 | 评审 PRD、测试计划与 change | `kmp-delivery` 改-评循环 | 收敛后的文档 | 阻断清零 + 一轮精简复审 |
| ④ 分阶段开发 | 按里程碑写代码和测试，PRD 状态改为「开发中」 | 设计规范、`kmp-test` | 代码与测试 | 下文「什么算完成」全过 |
| ⑤ 提 PR、归档 | 提 Draft PR，勾 tasks.md 本阶段；全部合并后 PRD 状态改为「已发布」并 `openspec archive -y` | `kmp-delivery` ⑤、`checklist.md` | PR；`openspec/specs/` 更新 | CI 绿；描述含 REQ 覆盖表 |

阶段编号与 [`kmp-delivery`](skills/kmp-delivery/SKILL.md) 一致。

## AI 读取顺序

按任务类型先读什么，写在根目录 [`AGENTS.md`](../AGENTS.md) 的「需求到代码的流程」一节。Claude Code 还会通过 `.claude/skills/` 下的符号链接自动发现 `kmp-prd`、`kmp-test` 和 `kmp-delivery`。

## 测试

做法见 [`kmp-test`](skills/kmp-test/SKILL.md)，要点：

- 每条验收在测试计划里选一层：`unit`（逻辑，`commonTest`）、`ui`（Compose UI 测试）、`platform`（平台源集）、`manual`（写步骤人工走）。
- 自动化测试用 `@Verifies("REQ-…/AC<n>")` 绑定验收；测试函数名只描述行为。
- P0 验收做变异验证：临时改坏实现，确认测试变红。
- `ui` 层目前需要先加 Compose `uiTest` 依赖，且 Android 侧要另配 Robolectric 或仪器测试；配好之前 Android 的界面验收走 `manual`。

## 检查脚本

```bash
python3 tools/spec-check/prd_lint.py                     # PRD 形式检查，规则见 kmp-prd「机器检查」
python3 tools/spec-check/trace_check.py                  # 追溯检查，规则见 kmp-test「追溯检查规则」
python3 -m unittest discover -s tools/spec-check/tests   # 脚本自身的测试
```

`trace_check.py` 的严格程度跟 PRD 状态走：「开发中」时覆盖缺口只报 warning，「已发布」时报 error。

## 什么算完成

一个里程碑满足以下全部条件才算完成：

- [ ] 本里程碑涉及的每条验收都在测试计划里，自动化的有 `@Verifies` 测试，manual 的已实际走过
- [ ] `python3 tools/spec-check/prd_lint.py` 与 `python3 tools/spec-check/trace_check.py` 无 error
- [ ] P0 验收做过变异验证
- [ ] `./gradlew :detekt-rules:test :shared:detekt` 通过
- [ ] `./gradlew :shared:testDebugUnitTest :shared:wasmJsBrowserTest` 通过
- [ ] `./gradlew :androidApp:assembleDebug :webApp:wasmJsBrowserDistribution` 通过；改了 iOS 相关代码时 `:shared:compileKotlinIosSimulatorArm64` 通过
- [ ] `openspec validate <change-id> --strict` 通过，`git diff --check` 无输出
- [ ] 界面改动已在至少一端的真机或模拟器上按验收走过
- [ ] 对照验收逐条评审到 0 阻断、0 重要
- [ ] tasks.md 只勾了本里程碑
- [ ] Draft PR 已建，描述含 REQ 覆盖表与验证结果，CI 通过

整个需求在全部里程碑合并、change 归档后算完成。

## 门禁现状

| 层 | 内容 | 现状 |
| --- | --- | --- |
| L1 规范自动加载 | `AGENTS.md` 读取顺序 | 已有 |
| L2 skill | `kmp-prd`、`kmp-test`、`kmp-delivery` | 已有 |
| L3 git 钩子 | 提交前跑 detekt 与检查脚本 | 待接入（脚本已有，可手动运行） |
| L4 CI | detekt、Android 单测、Web 浏览器测试、构建 | 已有；PRD 与追溯检查待接入 |
