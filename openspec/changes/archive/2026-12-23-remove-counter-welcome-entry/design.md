## Context

当前 auth 在独立分支保存，主页仍是计数演示；全端 platformRequiresSignIn=false 将访客送到演示首页。

## Decisions

- 移除 HomeScreen 和 Home 路由，以 Welcome/Account 作为访客/已登录根页面，登录和退出保持会话驱动。
- 删除只为演示提供的 Platform 名称与门禁开关，复用原有账号页面，不新增占位首页。
- FormPage 增加可选 actions 插槽，Welcome 用 KmpNavBar 的右侧插槽显示 KmpTextButton；安全区和固定顶栏由骨架统一管理。
- 访客返回栈可包含 DesignSystem，但必须以 Welcome 为根。旧 Home 名称恢复失败后使用当前会话启动路径。
- 计数器 PRD 改为归档并标 Deprecated；历史验收和 OpenSpec 归档保留，运行代码与测试删除。

## Risks

本变更依赖尚未全部完成的 auth 分支；保留其开发中状态和既有覆盖警告，不将注册等后续里程碑标为完成。

## Validation

Android/Web/iOS 共享测试、设计规则、构建及 Web 实际交互；检查入口在 Welcome 固定顶栏右侧，Gallery 返回后仍可登录。
