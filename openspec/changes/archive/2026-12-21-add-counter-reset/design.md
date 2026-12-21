## Context

计数状态在 `App` 里用 `rememberSaveable { mutableIntStateOf(0) }` 保存，`HomeScreen` 只接收 `count` 和回调。加一的逻辑直接写在 lambda 里（`count++`），没有可单测的入口。

## Goals / Non-Goals

**Goals:** 新增重置；把计数规则抽成纯函数，让 PRD 的验收能落到 `commonTest` 的单测。

**Non-Goals:** 不引入 ViewModel，不持久化计数，不配置 iOS 与 Android 的界面测试。

## Decisions

- 新增 `internal object Counter`（`com.hlc.kmpapp.counter`），提供 `increment(count)`、`reset()`、`canReset(count)` 三个纯函数，初始值为常量 `INITIAL = 0`。计数仍是一个 `Int`，继续用 `rememberSaveable` 保存，旋转后的保留行为不变。相比引入带 `Saver` 的状态类，这样改动最小。
- `HomeScreen` 新增 `onReset` 回调，「Reset」用 `ActionButton`，`intent = Neutral`（该意图固定为描边样式），与计数按钮区分主次；`enabled = Counter.canReset(count)`。它与卡片下方的「Design system」按钮样式相同，属于同级的次要操作，接受。
- 首页内容改为可纵向滚动。横屏手机高度不够时，新增的「Reset」会被压扁、下方的「Design system」入口被挤出屏幕；滚动后两者都能到达，内容放得下时仍然居中。
- 计数按钮与「Reset」加 testTag（`counter.home.incrementButton`、`counter.home.resetButton`），集中定义在 `CounterTestTags`。
- 界面绑定用 Compose UI 测试验证，放在 `wasmJsTest`，给它加 `compose.uiTest` 依赖。不放进 `commonTest`：那样会被编进 Android 的 JVM 单测，而 Android 侧还没配置 Robolectric。
- 文案「Reset」放进 `strings.xml` 的 `home_reset`，遵守 `HardcodedUiText` 规则。

## Risks / Trade-offs

- [界面测试只覆盖 Web] → Android 与 iOS 共用同一份 `HomeScreen`，绑定逻辑没有平台分支；Android 的旋转保留走手动验证。

## Migration Plan

单个里程碑完成，无数据迁移。回滚时删除按钮、回调和 `Counter`，恢复 `count++`。

## Open Questions

无。
