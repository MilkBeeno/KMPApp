# 计数器 测试计划

> 历史计划：计数器已退役，相关测试代码已删除，不再执行。当前启动行为见 `docs/product/startup/test-plan.md`。

对应 PRD：[`prd.md`](./prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-COUNTER-INCREMENT/AC1 | unit | 全部 | `CounterTest`：计数加一的规则 |
| REQ-APP-COUNTER-INCREMENT/AC1 | ui | 全部 | `HomeScreenUiTest`：点计数按钮后文案变为「Clicked 1 times」 |
| REQ-APP-COUNTER-INCREMENT/AC2 | ui | Android | `HomeScreenRestorationTest`：点 3 次后模拟界面销毁重建，文案仍为「Clicked 3 times」 |
| REQ-APP-COUNTER-RESET/AC1 | unit | 全部 | `CounterTest`：重置后计数为 0 |
| REQ-APP-COUNTER-RESET/AC1 | ui | 全部 | `HomeScreenUiTest`：点 3 次后点「Reset」，文案变为「Clicked 0 times」 |
| REQ-APP-COUNTER-RESET/AC2 | unit | 全部 | `CounterTest`：计数为 0 时不可重置 |
| REQ-APP-COUNTER-RESET/AC2 | ui | 全部 | `HomeScreenUiTest`：初始状态下「Reset」不可用 |
| REQ-APP-COUNTER-RESET/AC3 | unit | 全部 | `CounterTest`：计数加一后可重置 |
| REQ-APP-COUNTER-RESET/AC3 | ui | 全部 | `HomeScreenUiTest`：点计数按钮 1 次后「Reset」可用 |

> `ui` 层测试写在 `commonTest`，三端都跑。旋转这条只在 Android 上测：Android 旋转会销毁并重建界面，才真正考验 `rememberSaveable`；iOS 旋转不重建界面，测了也发现不了回归。测试用状态保存与恢复来模拟重建，放在 `androidUnitTest`。
