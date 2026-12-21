# 计数器 测试计划

对应 PRD：[`prd.md`](./prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-COUNTER-INCREMENT/AC1 | unit | 全部 | `CounterTest`：计数加一的规则 |
| REQ-APP-COUNTER-INCREMENT/AC1 | ui | Web | `HomeScreenUiTest`：点计数按钮后文案变为「Clicked 1 times」 |
| REQ-APP-COUNTER-INCREMENT/AC2 | manual | Android | Pixel_5 模拟器竖屏点计数按钮 3 次，旋转为横屏；期望：按钮仍显示「Clicked 3 times」 |
| REQ-APP-COUNTER-RESET/AC1 | unit | 全部 | `CounterTest`：重置后计数为 0 |
| REQ-APP-COUNTER-RESET/AC1 | ui | Web | `HomeScreenUiTest`：点 3 次后点「Reset」，文案变为「Clicked 0 times」 |
| REQ-APP-COUNTER-RESET/AC2 | unit | 全部 | `CounterTest`：计数为 0 时不可重置 |
| REQ-APP-COUNTER-RESET/AC2 | ui | Web | `HomeScreenUiTest`：初始状态下「Reset」不可用 |
| REQ-APP-COUNTER-RESET/AC3 | unit | 全部 | `CounterTest`：计数加一后可重置 |
| REQ-APP-COUNTER-RESET/AC3 | ui | Web | `HomeScreenUiTest`：点计数按钮 1 次后「Reset」可用 |

> `ui` 层测试放在 `wasmJsTest`，只在 Web 上跑：`commonTest` 里的界面测试在 Android 的 JVM 单测里还跑不起来，iOS 的界面测试本期不配置。旋转只在 Android 上走：Android 旋转会重建 Activity，才真正考验 `rememberSaveable`；iOS 旋转不重建界面，走了也发现不了回归。
