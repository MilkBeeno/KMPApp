# 从需求到代码：KMPApp 工作流程

本文说明一个需求在 KMPApp 里怎么从 PRD 走到合并进 `main` 的代码：每一步的产物放在哪、谁读什么、怎么验证、什么算完成。流程改编自 cellor-core，去掉了 TypeScript 专用的部分（Prism 契约层、bun 脚本、jest），换成 Kotlin Multiplatform 的对应做法。

## 全链路

```mermaid
flowchart LR
  PRD["PRD<br/>docs/product/{module}/"]
  SPEC["OpenSpec change<br/>openspec/changes/{id}/"]
  CODE["实现<br/>shared/src/commonMain/"]
  TEST["测试<br/>shared/src/commonTest/"]
  PR["Draft PR → main"]
  PRD -->|REQ-ID| SPEC -->|tasks.md 里程碑| CODE --> TEST --> PR
  PR -. 全部里程碑合并后 .-> ARCHIVE["openspec archive<br/>并入 openspec/specs/"]
```

一条需求靠 **REQ-ID**（如 `REQ-APP-COUNTER-INCREMENT`）串起各层：PRD 里定义，spec Requirement 里承接，PR 描述的 REQ 覆盖表里对应到测试。

## 文件放在哪

| 产物 | 位置 | 谁写 | 规则 |
| --- | --- | --- | --- |
| PRD | `docs/product/<module>/<feature>-prd.md` | 产品 / AI 协助 | [`kmp-prd`](skills/kmp-prd/SKILL.md) |
| 模块总纲 | `docs/product/<module>/prd.md` | 产品 | 同上 |
| 设计方案与任务 | `openspec/changes/<change-id>/`（proposal、design、specs、tasks） | 开发 | [`kmp-delivery`](skills/kmp-delivery/SKILL.md) 第 ② 步 |
| 已生效的规格 | `openspec/specs/<capability>/spec.md` | `openspec archive` 生成 | 不手改 |
| 共享界面与业务 | `shared/src/commonMain/kotlin/com/hlc/kmpapp/` | 开发 | [设计规范](../docs/design-system/README.md)、detekt 规则 |
| 平台实现 | `shared/src/{androidMain,iosMain,wasmJsMain}/` | 开发 | `expect`/`actual` |
| 界面文案 | `shared/src/commonMain/composeResources/values/strings.xml` | 开发 | 文案字面量以 PRD 为准 |
| 测试 | `shared/src/commonTest/kotlin/`（三端共享）；平台专属放 `androidUnitTest` / `iosTest` / `wasmJsTest` | 开发 | 见下文「测试」 |
| 各端入口 | `androidApp/`、`iosApp/`、`webApp/` | 开发 | 只做宿主，不放业务 |

## 生命周期

| 阶段 | 做什么 | 先读 | 产物 | 通过条件 |
| --- | --- | --- | --- | --- |
| ① 冻结范围 | 问清需求，定范围和非目标 | `kmp-prd` 反向提问 8 问 | 一句话范围 + 非目标 | 需求方确认 |
| ② 写文档 | 建分支，写 PRD 和 OpenSpec change | `kmp-prd`、`kmp-delivery` ② | PRD；change 四件套 | PRD 自检 C1–C4 全过；`openspec validate --strict` 通过 |
| ③ 评审 | 评审 PRD 与 change | `kmp-delivery` 改-评循环 | 收敛后的文档 | 阻断清零 + 一轮精简复审 |
| ④ 分阶段开发 | 按里程碑写代码和测试 | 设计规范、本文「测试」 | 代码与测试 | 下文「什么算完成」全过 |
| ⑤ 提 PR、归档 | 提 Draft PR，勾 tasks.md 本阶段；全部合并后 `openspec archive -y` | `kmp-delivery` ⑤、`checklist.md` | PR；`openspec/specs/` 更新 | CI 绿；描述含 REQ 覆盖表 |

阶段编号与 [`kmp-delivery`](skills/kmp-delivery/SKILL.md) 一致。

## AI 读取顺序

按任务类型先读什么，写在根目录 [`AGENTS.md`](../AGENTS.md) 的「需求到代码的流程」一节。Claude Code 还会通过 `.claude/skills/` 下的符号链接自动发现 `kmp-prd` 和 `kmp-delivery`。

## 测试

- 业务逻辑与状态（ViewModel、状态归约、格式化）写在 `commonTest`，三端都会跑。
- 界面行为用 Compose UI 测试（`runComposeUiTest`）。目前 `shared` 只依赖 `kotlin-test`，第一次写界面测试时要加 Compose 的 `uiTest` 依赖；而且 `:shared:testDebugUnitTest` 在 JVM 上跑，Android 侧的界面测试需要另配 Robolectric 或仪器测试。配好之前，界面测试只在 Web / iOS 上跑，Android 的界面行为在 PR 里记录手动验证。
- 平台专属行为（系统返回、平台 API）放在 `androidUnitTest` / `iosTest` / `wasmJsTest`，或在 PR 里记录手动验证步骤。
- 每条 REQ 的每条验收，至少对应一个自动化测试或一条手动验证记录，在 PR 描述的「REQ 覆盖」表里列出。

运行：

```bash
./gradlew :shared:testDebugUnitTest      # Android 侧单测
./gradlew :shared:wasmJsBrowserTest      # Web 侧，需要 Chrome
./gradlew :shared:allTests               # 全部 target
```

> 测试矩阵、测试名与 REQ 的绑定方式、testTag 命名约定会在下一阶段随测试 skill 和检查脚本一起定下来。在那之前，以 PR 描述里的 REQ 覆盖表为准。

## 什么算完成

一个里程碑满足以下全部条件才算完成：

- [ ] 本里程碑涉及的每条 REQ，验收都有测试或手动验证记录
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
| L2 skill | `kmp-prd`、`kmp-delivery` | 已有；测试 skill 待补 |
| L3 git 钩子 | 提交前跑 detekt 与文档检查 | 待接入 |
| L4 CI | detekt、Android 单测、Web 浏览器测试、构建 | 已有；PRD 与追溯检查待接入 |
