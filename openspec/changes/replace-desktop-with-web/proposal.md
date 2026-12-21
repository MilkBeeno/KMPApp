## Why

项目的目标平台是 Android、iOS 和 Web，现有 JVM 桌面宿主与目标不符。用浏览器宿主替换桌面端，同时继续复用共享 Compose UI。

## What Changes

- **BREAKING**：移除 desktopApp 模块及 shared 的 JVM 应用 target，停止产出桌面安装包。
- 新增 webApp Kotlin/Wasm 浏览器入口，展示现有首页和设计系统。
- shared 增加 wasmJs 平台实现，将平台信息测试迁移为共享测试。
- 更新设计规则扫描、CI 和运行文档，保留 Android、iOS 入口及框架集成。

## Capabilities

### New Capabilities

- `web-app-host`: 浏览器共享 UI 宿主、开发运行和静态产物构建，以及目标平台替换。

### Modified Capabilities

无。项目此前没有 OpenSpec 规格。

## Impact

涉及 settings.gradle.kts、shared、desktopApp/webApp、README 和 GitHub Actions。使用现有 Kotlin 2.2.20 / Compose 1.9.0，不升级依赖；detekt-rules 仍作为 JVM 构建工具运行，不属于应用平台。
