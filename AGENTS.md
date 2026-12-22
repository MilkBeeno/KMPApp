# 仓库协作约定

## 分支与 Pull Request

- `main` 是唯一集成分支。所有改动（包括代码、配置、文档和生成文件）都必须从最新的 `origin/main` 新建独立功能分支，再开始修改；分支名默认使用 `codex/` 前缀。
- 统一路径为 `main → codex/<task> → PR → main`。不再使用 `dev` 集成或中转改动，不创建 `dev → main` 或 `main → dev` 的 PR。功能分支需要同步主线时，只同步 `origin/main`。
- 禁止直接在本地 `main` 上创建提交，也禁止直接推送到远端 `main`，包括空提交和强制推送。
- 开始工作前检查当前分支与工作区状态，保留用户已有的未提交改动，避免覆盖或混入其他任务。
- 只将提交推送到对应工作分支，并创建以 `main` 为目标分支的 Pull Request（PR，亦称 MR）。新 PR 默认设为 Draft。
- 所有改动必须通过远端 PR 合并进入 `main`；不得通过本地合并后推送、绕过分支保护或其他方式直接更新远端 `main`。
- PR 中说明改动目的、内容和相关验证结果。仅在用户明确要求合并时执行合并，并遵守仓库的审核及 CI 要求。

## 需求到代码的流程

需求从 PRD 走到代码的完整流程、文件落点和完成标准见 [`spec/workflow.md`](spec/workflow.md)。克隆后执行一次 `./gradlew installGitHooks` 启用提交前与推送前检查；不要用 `--no-verify` 绕过，除非用户明确要求。开工前按任务类型先读：

- 写或改 PRD：[`spec/skills/kmp-prd/SKILL.md`](spec/skills/kmp-prd/SKILL.md)，新文档从其 `references/prd-template.md` 复制，放到 `docs/product/<module>/`。
- 写测试或测试计划：[`spec/skills/kmp-test/SKILL.md`](spec/skills/kmp-test/SKILL.md)，测试计划从其 `references/test-plan-template.md` 复制，放在 PRD 旁边。
- 交付一个需求（从需求到 PR）：[`spec/skills/kmp-delivery/SKILL.md`](spec/skills/kmp-delivery/SKILL.md) 与同目录的 `checklist.md`。
- 改界面：[`docs/design-system/README.md`](docs/design-system/README.md)，以及相关 PRD 的验收标准。

需求统一用 `REQ-<SCOPE>-<MODULE>-<FEATURE>` 编号，验收用 `<REQ-ID>/AC<n>`；OpenSpec spec、测试计划和测试代码的 `@Verifies` 都引用这些编号。改了 PRD、测试计划或测试后运行 `python3 tools/spec-check/prd_lint.py` 与 `python3 tools/spec-check/trace_check.py`。
