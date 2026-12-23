# 仓库协作约定

## 分支与 Pull Request

- `main` 是唯一集成分支。所有改动（包括代码、配置、文档和生成文件）都必须从最新的 `origin/main` 新建独立功能分支，再开始修改；分支名默认使用 `codex/` 前缀。
- 统一路径为 `main → codex/<task> → PR → main`。不再使用 `dev` 集成或中转改动，不创建 `dev → main` 或 `main → dev` 的 PR。功能分支需要同步主线时，只同步 `origin/main`。
- 禁止直接在本地 `main` 上创建提交，也禁止直接推送到远端 `main`，包括空提交和强制推送。
- 开始工作前检查当前分支与工作区状态，保留用户已有的未提交改动，避免覆盖或混入其他任务。
- 只将提交推送到对应工作分支，并创建以 `main` 为目标分支的 Pull Request（PR，亦称 MR）。新 PR 默认设为 Draft。
- 所有改动必须通过远端 PR 合并进入 `main`；不得通过本地合并后推送、绕过分支保护或其他方式直接更新远端 `main`。
- `main` 的远端保护对管理员同样生效：必须通过 PR 合并，禁止直接推送、强制推送和删除分支；不得绕过或临时关闭保护来完成合并。
- 合并前功能分支必须包含最新 `main`，且当前待合并提交的 `spec-check`、`android-web`、`ios-test` 三项必需检查全部通过，检查来源固定为 GitHub Actions。只改文档的 PR 由 CI 自动跳过 `ios-test`，跳过视为通过。更新主线或追加提交后，须等待对应 CI 重新通过；本地检查不能替代远端门禁。
- `ios-app` 仅手动触发，不是必需合并检查。目前不强制要求批准人数（0 人），但仍必须经过 PR，并遵守下述合并授权要求。
- 仓库已启用 PR 合并后自动删除远端来源分支（`delete_branch_on_merge=true`）。合并后确认远端功能分支已删除，不继续复用该分支；`main` 仍受保护，不得删除。
- 自动删除仅处理远端分支，不会删除本地分支。合并后执行 `git fetch origin --prune` 更新远端跟踪引用；需要清理本地分支时，先切换并同步 `main`，确认改动已合入主线、工作区无待保留改动，再删除对应本地功能分支。
- PR 中说明改动目的、内容和相关验证结果。仅在用户明确要求合并时执行合并，并遵守仓库的审核及 CI 要求。

## 需求到代码的流程

需求从 PRD 走到代码的完整流程、文件落点和完成标准见 [`spec/workflow.md`](spec/workflow.md)。克隆后执行一次 `./gradlew installGitHooks` 启用提交前与推送前检查；不要用 `--no-verify` 绕过，除非用户明确要求。开工前按任务类型先读：

- 写或改 PRD：[`spec/skills/kmp-prd/SKILL.md`](spec/skills/kmp-prd/SKILL.md)，新文档从其 `references/prd-template.md` 复制，放到 `docs/product/<module>/`。
- 写测试或测试计划：[`spec/skills/kmp-test/SKILL.md`](spec/skills/kmp-test/SKILL.md)，测试计划从其 `references/test-plan-template.md` 复制，放在 PRD 旁边。
- 交付一个需求（从需求到 PR）：[`spec/skills/kmp-delivery/SKILL.md`](spec/skills/kmp-delivery/SKILL.md) 与同目录的 `checklist.md`。
- 改界面：[`docs/design-system/README.md`](docs/design-system/README.md)，以及相关 PRD 的验收标准。

需求统一用 `REQ-<SCOPE>-<MODULE>-<FEATURE>` 编号，验收用 `<REQ-ID>/AC<n>`；OpenSpec spec、测试计划和测试代码的 `@Verifies` 都引用这些编号。改了 PRD、测试计划或测试后运行 `python3 tools/spec-check/prd_lint.py` 与 `python3 tools/spec-check/trace_check.py`。

## 接口协议

接口协议统一定义在 `shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/`，Ktor 客户端直接复用；不维护第二套 TypeScript/Prism 或手写 schema。改协议时同步字段约束、错误码、说明与兼容测试，运行 `./gradlew :shared:contractTest`。严格声明与客户端宽松响应兼容策略须分别验证。生成文档由 CI 上传，不提交构建产物，详见 [docs/api/README.md](docs/api/README.md)。
