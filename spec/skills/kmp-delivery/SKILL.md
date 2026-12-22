---
name: kmp-delivery
description: |
  KMPApp 需求交付流程：把一个需求从「聊清楚」走到「PR 合进 main」的五个阶段——冻结范围 → 写 PRD 与 OpenSpec change → 评审 → 分阶段开发 → 提 PR 并同步进度。
  每个阶段有通过条件，不过不进下一步。改编自 cellor-core 的 delivery skill，按 GitHub + Gradle + OpenSpec 裁剪。
  Use when: 按标准流程交付一个需求、从需求做到 PR、开始一个新功能。
  Triggers: "按标准流程走", "交付一个需求", "从需求到PR", "走交付流程", "deliver a feature"
---

# kmp-delivery：从需求到 PR

本 skill 只管流程编排：每一步做什么、产物放哪、什么条件算过。一条需求怎么写归 [`kmp-prd`](../kmp-prd/SKILL.md)；仓库的分支与 PR 规则见根目录 [`AGENTS.md`](../../../AGENTS.md)；整条链路的文件落点见 [`spec/workflow.md`](../../workflow.md)。

## 五个阶段

```mermaid
flowchart TD
  SCOPE["① 聊需求、冻结范围"]
  DOC["② 写 PRD 与 OpenSpec change"]
  REVIEW["③ 评审 PRD 与 change"]
  BUILD["④ 分阶段开发"]
  SHIP["⑤ 提 PR、同步进度"]
  SCOPE --> DOC --> REVIEW --> BUILD --> SHIP
  SHIP -. 下一个里程碑 .-> BUILD
  REVIEW -. 范围变了 .-> SCOPE
```

| 阶段 | 产出 | 放在哪 | 通过条件 |
| --- | --- | --- | --- |
| ① 冻结范围 | 一句话范围 + 非目标 | 对话里，随后写进 PRD | 范围和非目标已与需求方确认 |
| ② 写文档 | PRD；OpenSpec change（proposal / design / specs / tasks） | `docs/product/<module>/`；`openspec/changes/<change>/` | PRD 过 kmp-prd 自检；`openspec validate <change> --strict` 通过 |
| ③ 评审 | 收敛后的 PRD 与 change | 同上 | 按改-评循环的文档类停止条件：阻断清零 + 一轮精简复审 |
| ④ 分阶段开发 | 某个里程碑的代码与测试 | `shared/`、各端入口、`shared/src/*Test/` | 本地检查全绿；对照验收逐条评审到 0 阻断、0 重要 |
| ⑤ 提 PR | Draft PR；tasks.md 勾选本阶段 | GitHub；`openspec/changes/<change>/tasks.md` | PR 已建且描述完整；只勾了本阶段的任务 |

### ① 聊需求、冻结范围

- 用 kmp-prd 的「反向提问 8 问」把需求问清楚，拿不准的标 `[?]` 找需求方确认，不自己假设。
- 区分背景和需求：「以后要做成平台」「目标市场是海外」这类是背景，不要默默变成功能或字段。
- **范围没定，不写文档、不改代码**。这是返工最大的来源。

### ② 写 PRD 与 OpenSpec change

0. **建分支**：检查工作区并保留已有改动，确认工作区干净后执行 `git fetch origin --prune`，再从最新的 `origin/main` 建分支 `git switch -c codex/<change-id> origin/main`（`AGENTS.md` 要求任何改动先建分支）。
1. **PRD**：按 kmp-prd 写到 `docs/product/<module>/<feature>-prd.md`。
2. **OpenSpec change**：`openspec new change <change-id>` 建目录，在 `openspec/changes/<change-id>/` 下写四样东西（写法参考已归档的 `openspec/changes/archive/2026-12-21-add-counter-reset/`）：
   - `proposal.md`：Why / What Changes / Capabilities / Impact。
   - `design.md`：方案、取舍、页面状态与事件、平台差异（`expect`/`actual` 放哪）。
   - `specs/<capability>/spec.md`：`### Requirement:` 下用 `#### Scenario:` + WHEN / THEN。**每个 Requirement 先写含 SHALL / MUST 的那句，下一行写它承接的 REQ-ID**，例如 `承接 REQ-APP-COUNTER-INCREMENT。`（REQ-ID 放在第一行，`openspec validate --strict` 会报缺 SHALL）
   - `tasks.md`：**按里程碑分组**的 `- [ ]` 任务清单，标明里程碑之间的依赖。
3. **测试计划**：按 [`kmp-test`](../kmp-test/SKILL.md) 写 `docs/product/<module>/<feature>-test-plan.md`，给每条验收选测试层。
4. 运行 `openspec validate <change-id> --strict`、`python3 tools/spec-check/prd_lint.py`、`python3 tools/spec-check/trace_check.py`。
5. 图用 Mermaid，提交前在 GitHub 预览或本地渲染确认能出图，不只看文本。

> 需求很小（一个里程碑能做完）时，PRD、change 和实现可以放在同一个 PR。跨多个里程碑的，先把 PRD + change 单独提一个 PR，合并即视为范围冻结，之后每个里程碑一个 PR。

### ③ 评审 PRD 与 change

走下面的「改-评循环」。评审维度至少包括：需求可测性（kmp-prd 自检）、测试计划的选层是否合理（kmp-test）、PRD ↔ spec 一致（每条 REQ 都有 Requirement 承接、没有 spec 里多出来的需求）、方案可行性（三端能否实现、平台差异）、任务拆分是否可独立交付。

### ④ 分阶段开发

1. 分支：一个 PR 做完的需求沿用第 ② 步的分支；多里程碑的需求，每个里程碑先 fetch，再从最新的 `origin/main` 建 `codex/<change-id>-<milestone>`。不经过 `dev`，不创建 `dev` 与 `main` 之间的同步 PR。
2. 只做当前里程碑的任务。开始写代码时把 PRD 状态改为「开发中」；测试按 [`kmp-test`](../kmp-test/SKILL.md) 写，P0 验收做变异验证。
3. 本地检查：按 [`spec/workflow.md` 的「什么算完成」](../../workflow.md#什么算完成) 逐项跑，PR 前必须全绿。git 钩子会在提交和推送时自动跑其中一部分（见同文的「门禁」），不能替代完整检查。

4. **界面改动要在真机或模拟器上看一眼**：至少一端跑起来，按 PRD 验收手动走一遍（Android 模拟器、iOS 模拟器或 `./gradlew :webApp:wasmJsBrowserDevelopmentRun`）。测试全绿不等于界面对。
5. 派评审对着**本里程碑的验收标准和 tasks.md 逐条**判 diff，每条给状态（done / partial / missing / wrong / na）和 `文件:行` 证据，再走改-评循环。

### ⑤ 提 PR、同步进度

1. 提 PR 前再跑一遍第 ④ 步的检查。
2. 在 `tasks.md` 里**只勾本里程碑**完成的任务，跟代码一起提交。
3. 推送并建 Draft PR，目标 `main`：

   ```bash
   git push -u origin <branch>
   gh pr create --draft --base main --title "<一句话说明>" --body-file <pr.md>
   ```

4. PR 描述写清：目的、改动内容、REQ 覆盖表（REQ-ID → 测试 / 手动验证）、评审收尾（已修的阻断和重要项、遗留的次要项）、验证命令与结果。模板见 [`checklist.md`](checklist.md)。
5. 合并按 [`AGENTS.md`](../../../AGENTS.md) 的分支与 PR 规则：取得用户明确合并授权后，将 Draft 标记为 Ready for review；确认功能分支包含最新 `main`，当前待合并提交的 GitHub Actions 检查 `spec-check`、`android-web`、`ios-test` 全部通过，再执行远端 PR 合并。同步主线或追加提交后须等待对应 CI 重新通过。`ios-app` 不作为必需检查。目前不强制批准人数，但管理员也不得直接推送、强制推送、删除 `main` 或绕过保护。
6. PR 合并后确认 GitHub 已自动删除仓库内远端功能分支（仓库已启用 `delete_branch_on_merge`），不复用已合并分支。执行 `git fetch origin --prune` 更新远端跟踪引用；本地分支不会自动删除，按 [`spec/workflow.md` 的「合并后的分支清理」](../../workflow.md#合并后的分支清理) 检查工作区、同步 `main` 并核对改动已合入后再清理。保留受保护的 `main`。
7. 所有里程碑合并后，把 PRD 状态改为「已发布」（`trace_check.py` 随之要求全覆盖），运行 `openspec archive <change-id> -y` 归档，把 spec 并入 `openspec/specs/`，单独提一个 PR。归档后还要做几件事：删掉生成的 spec 文件末尾多出的空行（否则 `git diff --check` 不通过）；给新生成的 `openspec/specs/<capability>/spec.md` 写「Purpose」（不少于 50 个字符，否则 `openspec validate --all --strict` 不通过）；把 PRD「关联文档」里指向 change 的路径改成归档后的路径；首次归档的模块在 `docs/product/README.md` 的模块表加一行。

## 改-评循环（③④ 共用）

- **多视角并行评审**：按维度拆给多个评审者（可用多个 subagent），每条发现带严重度（blocking / important / minor）、`文件:行` 或章节证据、修改建议。
- **改完再评**：修订后重新跑一轮，直到停止条件。
- **停止条件**：0 阻断 + 0 重要。只剩次要项可以放行，但在 PR 描述里列明。
- **文档类例外**：评审对象是 PRD、skill、说明文档时，「还缺什么」会越评越多。改成「阻断清零 + 一轮精简复审」，复审问的是「哪段能删、能合」。
- **关键结论自己复核**：阻断项修好了没有，打开文件确认，不只转述评审结论。

## 范围冻结后要改需求

PRD + change 合并后视为冻结。要改：

1. 先更新 PRD（REQ-ID 不变，改正文，版本记录记一行）和对应的 spec Requirement。
2. 在 change 的 `design.md` 或 `tasks.md` 写明变了什么、影响哪些里程碑。
3. 正在开发的里程碑同步调整，不悄悄改。

## 铁律

1. 范围没冻结不动手。
2. 阶段不过不进下一步；评审到 0 阻断、0 重要。
3. 图要真能渲染。
4. 阶段评审逐条对验收给证据。
5. 分支与 PR 遵守 `AGENTS.md`。
6. tasks.md 只勾本阶段。
7. 冻结后的需求变更显式记录，不悄悄改。
