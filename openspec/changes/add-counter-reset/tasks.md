## 1. M1 计数规则与重置（单个里程碑，无前置依赖）

- [x] 1.1 PRD 状态改为「开发中」；新增 `Counter` 对象（`increment` / `reset` / `canReset`），`App` 改为调用它。
- [x] 1.2 `HomeScreen` 新增「Reset」按钮与 `onReset` 回调，文案放进 `strings.xml`，两个按钮加 testTag，更新预览。
- [x] 1.3 `CounterTest`（unit）与 `HomeScreenUiTest`（ui，wasmJsTest）覆盖测试计划，用 `@Verifies` 绑定验收；对 P0 验收做变异验证。
- [x] 1.4 按测试计划走 manual 行（Android 模拟器旋转）。
- [x] 1.5 跑「什么算完成」的全部检查。

## 2. 收尾（M1 合入后）

- [ ] 2.1 PRD 状态改为「已发布」，`trace_check.py` 无 error。
- [ ] 2.2 `openspec archive add-counter-reset -y`，spec 并入 `openspec/specs/`。
