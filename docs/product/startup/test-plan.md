# 启动页 测试计划

对应 PRD：[prd.md](prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-STARTUP-CLEAN/AC1 | ui | 全部 | AuthNavigationUiTest：访客启动显示 Welcome，没有计数按钮 |
| REQ-APP-STARTUP-CLEAN/AC2 | unit | 全部 | SessionNavigationTest：会话和登录成功后账号页为根 |
| REQ-APP-STARTUP-CLEAN/AC3 | unit | 全部 | SessionNavigationTest：拒绝旧 Home 保存状态 |
| REQ-APP-STARTUP-CLEAN/AC3 | ui | Android | NavigationRestorationTest：进程被回收后恢复欢迎页加登录页的返回栈；与当前会话不符的保存状态被丢弃 |

验证记录：Android 96 项、Web 94 项、iOS 模拟器 95 项测试通过；Android APK 和 Web 生产构建通过。Web 实际检查 1280×720、390×844，右上角入口可打开 Gallery、返回 Welcome 并进入邮箱登录。

P0 变异验证：将已登录冷启动的 Account 错改为 Welcome，SessionNavigationTest.signedInStartupAndLoginUseAccountAsTheRoot 按预期失败；恢复源码后测试通过。

现有 auth 后续里程碑仍有 56 项覆盖警告，未作为本次需求完成项。

1.2 起欢迎页不再有设计系统入口，相关验收和验证记录里关于 Gallery 的部分不再适用；预览入口的验收见[开发工具测试计划](../devtools/test-plan.md)。
