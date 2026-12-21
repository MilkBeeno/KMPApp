## Why

首页计数只能往上加，体验者想从 0 重新验证只能重启应用。需求见 `docs/product/counter/prd.md`（REQ-APP-COUNTER-INCREMENT、REQ-APP-COUNTER-RESET）。

## What Changes

- 首页计数卡片在计数按钮下方新增「Reset」按钮：计数大于 0 时可点，点击后计数归零；计数为 0 时禁用。
- 把计数的加一、归零、能否归零三条规则从界面里抽成可单测的 `Counter` 对象，`App` 和 `HomeScreen` 改为调用它。
- 新增文案 `home_reset`；两个按钮加 testTag。
- `shared` 的 `wasmJsTest` 加 Compose UI 测试依赖，用来在 Web 上自动验证界面绑定。

## Capabilities

### New Capabilities

- `counter`: 首页计数的累加、重置与旋转后的状态保留。

### Modified Capabilities

无。

## Impact

涉及 `shared/src/commonMain`（`App.kt`、`ui/HomeScreen.kt`、新增 `counter/Counter.kt`、`strings.xml`）、`shared/src/commonTest`（新增 `counter/CounterTest.kt`）、`shared/src/wasmJsTest`（新增 `ui/HomeScreenUiTest.kt`）和 `shared/build.gradle.kts`（测试依赖）。不涉及平台实现与 CI。
