# 从需求到代码：KMPApp 工作流程

本文说明一个需求在 KMPApp 里怎么从 PRD 走到合并进 `main` 的代码：每一步的产物放在哪、谁读什么、怎么验证、什么算完成。接口契约统一由 Kotlin commonMain 定义，客户端直接复用，契约校验与文档生成纳入 Gradle 和 CI。

## 分支流程

`main` 是唯一集成分支，每个任务从最新的远端主线建立功能分支，通过 PR 合并回 `main`：

```text
main → codex/<task> → Draft PR → 评审与 CI → main
```

开始任务前检查工作区，保留已有未提交改动；确认工作区干净后执行：

```bash
git fetch origin --prune
git switch -c codex/<task> origin/main
```

只向功能分支提交和推送，PR 目标固定为 `main`。通过审核和 CI 后，仅在用户明确要求合并时执行远端 PR 合并；禁止直接提交或推送到 `main`。每个后续任务或里程碑都从最新的 `origin/main` 另建分支。

`dev` 不再承担集成或中转职责，不再进行 `dev → main`、`main → dev` 的往返合并。历史 `dev` 分支的保留不影响此流程，无需继续同步它。功能分支需要主线更新时，只同步 `origin/main`。

### 合并后的分支清理

仓库已启用 GitHub 的「Automatically delete head branches」（`delete_branch_on_merge=true`）。PR 合并后由 GitHub 自动删除符合条件的仓库内远端功能分支；`main` 仍受分支保护，不删除。合并后检查远端删除结果，不继续复用已合并的功能分支；下一任务从最新 `origin/main` 新建分支。

该设置不会删除本地功能分支。执行 `git fetch origin --prune` 只会清理失效的远端跟踪引用。清理本地分支前，先检查工作区并保留未提交改动，切换到 `main` 并执行 `git pull --ff-only origin main`，确认对应改动已合入主线后，再用 `git branch -d <branch>` 删除本地功能分支。若因 squash 或 rebase 合并导致 `-d` 拒绝删除，先核对 PR 合并状态和改动是否完整保留，不直接强制删除。

设置入口：[GitHub 仓库设置](https://github.com/MilkBeeno/KMPApp/settings) 的 Pull Requests 部分。受保护的来源分支或其他仓库中的分支可能不自动删除，需先核对原因，不得为清理而绕过保护。

### main 分支保护

GitHub 上的 `main` 保护规则如下，管理员同样受约束，不设置 PR 绕过名单：

| 规则 | 合并要求 |
| --- | --- |
| 必须通过 PR | 禁止直接推送到 `main`，合并通过远端 PR 执行 |
| 必需 CI | 当前待合并提交的 `spec-check`、`android-web`、`ios-test` 全部通过，来源固定为 GitHub Actions |
| 主线同步 | 功能分支必须包含最新 `main`；同步或追加提交后等待对应 CI 重新通过 |
| 强制推送与删除 | 禁止强制推送或删除 `main` |
| 批准人数 | 当前为 0 人；仍须经过 PR，执行合并仍需用户明确授权 |

`ios-app` 只在手动触发时构建和打包，不是必需合并检查。文档改动也必须满足上述 CI 门禁，本地检查通过不能替代远端 CI。合并前将 Draft PR 标记为 Ready for review，核对最新提交的检查与主线同步状态；有冲突、检查未通过或主线落后时，先在功能分支处理并重新验证，不得绕过或临时关闭保护。

保护配置入口：[GitHub 分支设置](https://github.com/MilkBeeno/KMPApp/settings/branches)。以后调整检查名称或触发条件时，须同步更新远端必需检查配置及本节、`AGENTS.md` 和交付检查表，避免规则与实际 CI 脱节。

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
| 接口契约 | `shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/` | 开发 | [Kotlin 契约](../docs/api/README.md)；客户端直接复用，`:shared:contractTest` 校验并生成参考文档，纳入 CI |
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

- 每条验收在测试计划里选一层：`unit`（逻辑，`commonTest`）、`ui`（Compose UI 测试，`commonTest`，三端都跑）、`platform`（平台源集）、`manual`（写步骤人工走）。
- 自动化测试用 `@Verifies("REQ-…/AC<n>")` 绑定验收；测试函数名只描述行为。
- P0 验收做变异验证：临时改坏实现，确认测试变红。
- `ui` 层三端都跑：Android 用 Robolectric（不需要模拟器），iOS 用模拟器，Web 用浏览器。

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
- [ ] `./gradlew :shared:testDebugUnitTest :shared:wasmJsBrowserTest` 通过；`:shared:iosSimulatorArm64Test` 需要 macOS，本地没有时由 CI 的 `ios-test` 跑
- [ ] `./gradlew :androidApp:assembleDebug :webApp:wasmJsBrowserDistribution` 通过；改了 iOS 相关代码时 `:shared:compileKotlinIosSimulatorArm64` 通过
- [ ] `openspec validate <change-id> --strict` 通过，`git diff --check` 无输出
- [ ] 界面改动已在至少一端的真机或模拟器上按验收走过
- [ ] 对照验收逐条评审到 0 阻断、0 重要
- [ ] tasks.md 只勾了本里程碑
- [ ] Draft PR 已建，描述含 REQ 覆盖表与验证结果，CI 通过

整个需求在全部里程碑合并、change 归档后算完成。

## 门禁

| 层 | 内容 | 何时触发 |
| --- | --- | --- |
| L1 规范自动加载 | `AGENTS.md` 读取顺序 | AI 每次开工 |
| L2 skill | `kmp-prd`、`kmp-test`、`kmp-delivery` | 按任务类型 |
| L3 git 钩子 | `.githooks/pre-commit`、`.githooks/pre-push` | 提交、推送时 |
| L4 CI | `.github/workflows/build.yml` 的 `spec-check`、`android-web`、`ios-test` 三个 job | PR、推送到 `main` |

### git 钩子

每个克隆执行一次 `./gradlew installGitHooks`（即 `git config core.hooksPath .githooks`）。

**pre-commit** 只跑与暂存改动相关的快速检查：

| 暂存了什么 | 跑什么 |
| --- | --- |
| 任何文件 | `git diff --cached --check` |
| `docs/product/`、`openspec/`、`tools/spec-check/`、测试源集 | `prd_lint.py`、`trace_check.py` |
| `tools/spec-check/` | 脚本自身的单元测试 |
| `openspec/` | `openspec validate --all --strict`（本机没装 openspec 时跳过，CI 会查） |
| `shared/src/`、`config/detekt/` | `:shared:detekt` |
| `detekt-rules/` | `:detekt-rules:test :shared:detekt` |

**pre-push** 跑 `prd_lint.py`、`trace_check.py` 和 `:detekt-rules:test :shared:detekt :shared:contractTest`（包含 Android 单测与 Kotlin 契约校验/文档生成）。

钩子读的是工作区文件，未暂存的改动也会参与检查。仅在用户明确要求时可以用 `--no-verify` 跳过本地钩子；远端分支保护与必需 CI 仍须满足。

### CI

- `spec-check`：脚本自身的单元测试、`prd_lint.py`、`trace_check.py`、`openspec validate --all --strict`（固定 `@fission-ai/openspec@1.3.0`）。
- `android-web`：Kotlin 契约检查（`:shared:contractTest`）与协议参考文档产物、detekt 规则测试与设计规则检查、Android 单测、Web 浏览器测试、Android 与 Web 构建。
- `ios-test`：在 macOS 上用 iOS 模拟器跑共享测试（含界面测试）。只改文档（`docs/`、`openspec/`、`spec/` 和根目录的 Markdown）的 PR 会跳过 `ios-test`，GitHub 把跳过的必需检查算作通过；合入 `main` 后仍会运行。
- `ios-app`：只在手动触发时编译并打包 iOS 应用。

### 接口协议变更

先更新 commonMain 的 Kotlin 契约、字段约束和错误码，再更新客户端与兼容测试；不另建 TS 或其它手写 schema。执行 `./gradlew :shared:contractTest`，生成的参考文档由 CI 上传，不提交构建产物。严格协议验证与既有宽松响应兼容策略均须测试。说明与入口见 [Kotlin 接口契约](../docs/api/README.md)。
