## Context

当前三个薄宿主共享 App() 和设计系统。shared 包含 android、iOS ARM64 和 JVM target；CI 构建 Android 与 Linux 桌面应用。已有未提交的 detekt 规则改动需要保留。

## Goals / Non-Goals

**Goals:** 用 Web 替代桌面宿主，继续共享 UI；提供开发服务器、静态发布产物和 CI 构建；保留 Android/iOS。

**Non-Goals:** 不引入 DOM UI、JS 兼容回退、PWA、部署服务、浏览器历史路由或业务架构重构。

## Decisions

- 使用 wasmJs browser target。相比重新用 DOM 编写界面，Kotlin/Wasm 能直接复用 Compose UI；暂不增加第二个 JS target，以保持此次替换范围小。
- 独立 webApp 模块通过 ComposeViewport 调用 App()，HTML 设置 viewport、全屏容器与脚本入口。shared 仅提供 wasmJs 库 target。
- 移除 shared 的 jvm target 和 JVM actual，新增 wasmJs actual：平台名返回 Web，系统返回处理为空实现，Gallery 继续通过页面返回按钮退出。不接管浏览器历史。
- 将平台名称非空测试移到 commonTest，保留 Android 执行并可在 Web/iOS 执行。detekt-rules 的 JVM 插件不移除，因为它是构建工具。
- CI 保留自定义设计规则检查、Android 单测/APK 与手动 iOS 构建，用 Web 静态产物替代桌面产物。README 同步运行与发布路径。

## Risks / Trade-offs

- [Wasm 浏览器兼容性] → README 明确要求支持 WasmGC 的现代浏览器；暂不承诺旧浏览器回退。
- [平台依赖不能发布到 wasmJs] → 构建生产 bundle 验证现有 Compose、资源和图标依赖。
- [共享测试跨平台执行差异] → Android 单测、iOS 编译和 Web 构建分别验证；可用时运行浏览器测试。
- [生成产物需要 Node/Yarn 下载] → 使用 Kotlin Gradle 管理的工具链并记录实际验证环境限制。

## Migration Plan

创建 webApp 并切换 shared target，删除已跟踪的桌面源码，更新 CI/文档后执行检查。不进行部署。回滚时恢复桌面模块和 JVM target，移除 webApp。

## Open Questions

无阻塞问题。若后续需要旧浏览器支持，再单独评估 JS 兼容分发。
