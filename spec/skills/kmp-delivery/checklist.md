# kmp-delivery 阶段自检

[`SKILL.md`](SKILL.md) 每个阶段的交付前自检。任一项不过，不进下一阶段。

## ① 冻结范围

- [ ] 有一句话范围声明
- [ ] 有非目标，每条带原因
- [ ] 关键未定项已找需求方确认；确认不了的标 `[?]`
- [ ] 背景信息没有被当成需求写进去

## ② 写 PRD 与 OpenSpec change

- [ ] PRD 在 `docs/product/<module>/`，过了 kmp-prd 的 C1–C4 自检
- [ ] 新模块已加进 `docs/product/README.md` 的模块清单
- [ ] change 有 proposal / design / specs / tasks 四样
- [ ] 每个 spec Requirement 在 SHALL / MUST 句的下一行写了承接的 REQ-ID；每条 REQ 都有 Requirement 承接
- [ ] tasks.md 按里程碑分组，写明里程碑之间的依赖
- [ ] 测试计划覆盖每条验收，选层符合 kmp-test 的原则
- [ ] `prd_lint.py`、`trace_check.py` 无 error
- [ ] 工作分支已在 fetch 后从最新 `origin/main` 建出，未经过 `dev`
- [ ] Mermaid 图已渲染确认
- [ ] `openspec validate <change-id> --strict` 通过

## ③ 评审

- [ ] 按维度并行评审，每条发现带严重度和证据
- [ ] 改-评循环到 0 阻断、0 重要（文档类：阻断清零 + 一轮精简复审）
- [ ] 最终版的图再渲染确认一次

## ④ 分阶段开发

- [ ] 分支在 fetch 后从最新 `origin/main` 建出，名字以 `codex/` 开头
- [ ] 只做了本里程碑的任务；PRD 状态已改为「开发中」
- [ ] 自动化验收都有 `@Verifies` 测试；P0 验收做过变异验证
- [ ] `trace_check.py` 无 error
- [ ] detekt、单测、构建、`openspec validate`、`git diff --check` 全绿（列出命令与结果）
- [ ] 界面改动已在至少一端的真机或模拟器上按验收走过一遍
- [ ] 对照本里程碑的验收与任务逐条评审，每条有状态和 `文件:行` 证据
- [ ] 改-评循环到 0 阻断、0 重要；关键修复自己复核过

## ⑤ 提 PR

- [ ] 提 PR 前检查再跑一遍
- [ ] tasks.md 只勾了本里程碑
- [ ] Draft PR 从功能分支合入 `main`，没有 `dev` 与 `main` 之间的同步 PR
- [ ] PR 描述含目的、改动、REQ 覆盖表、评审收尾、验证结果
- [ ] 有后续里程碑的，写明下一阶段的解锁条件

## 合并前

- [ ] 已取得用户明确合并授权，Draft 已标记为 Ready for review
- [ ] 功能分支包含最新 `main`，无冲突
- [ ] 当前待合并提交的 GitHub Actions 检查 `spec-check`、`android-web`、`ios-test` 全部通过；同步主线或追加提交后已重新验证
- [ ] `ios-app` 不作为必需检查；当前强制批准人数为 0，仍须通过 PR
- [ ] 通过远端 PR 合并；管理员同样遵守保护，不直接推送、强制推送、删除 `main` 或绕过门禁

## 合并后

- [ ] 确认远端功能分支已由 GitHub 自动删除；若仍存在，先核对保护规则或分支归属，不绕过保护
- [ ] 已执行 `git fetch origin --prune`，未复用已合并的功能分支
- [ ] 如需删除本地功能分支，已检查并保留工作区改动、切换并同步 `main`、确认改动完整合入后再删除；`main` 保留

---

## PR 描述模板

```markdown
## 目的

<这个 PR 交付哪个需求的哪个里程碑，一两句>

- PRD：`docs/product/<module>/<feature>-prd.md`
- OpenSpec：`openspec/changes/<change-id>/`（本 PR 完成里程碑 <M>）

## 改动

- <按模块列出>

## REQ 覆盖

测试计划：`docs/product/<module>/<feature>-test-plan.md`

| 验收 | 验证方式 |
| --- | --- |
| REQ-APP-XXX-YYY/AC1 | `XxxTest.<测试名>`（unit） |
| REQ-APP-XXX-YYY/AC2 | 手动：Android 模拟器按测试计划走过 |

变异验证：<怎么改坏的> → <哪个测试变红>

## 评审收尾

- 阻断（已修）：<一句>
- 重要（已修）：<一句>
- 遗留次要项：<列表，或「无」>

## 验证

- `./gradlew :detekt-rules:test :shared:detekt` 通过
- `./gradlew :shared:testDebugUnitTest :shared:wasmJsBrowserTest` 通过（N 个测试，0 失败）
- `./gradlew :androidApp:assembleDebug :webApp:wasmJsBrowserDistribution` 通过
- `openspec validate <change-id> --strict` 通过，`git diff --check` 无输出
- `prd_lint.py`、`trace_check.py` 无 error（warning：<列出或「无」>）

## 下一步

<下一个里程碑及其解锁条件；没有就写「本需求全部完成，待归档 change」>
```
