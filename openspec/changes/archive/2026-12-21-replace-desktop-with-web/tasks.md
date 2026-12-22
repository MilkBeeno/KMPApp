## 1. 平台替换

- [x] 1.1 创建 webApp 的 wasmJs 浏览器宿主和 HTML 入口，替换 settings 中的 desktopApp。
- [x] 1.2 将 shared 的 JVM target/actual 替换为 wasmJs，迁移平台测试至 commonTest，更新 detekt 扫描路径及入口注释。
- [x] 1.3 删除已跟踪的桌面宿主源码。

## 2. 构建与文档

- [x] 2.1 更新 CI：Android 测试/APK、Web 静态产物、设计规则检查及手动 iOS 构建。
- [x] 2.2 更新 README 的目标平台、Web 开发命令、发布路径和浏览器要求。

## 3. 验证

- [x] 3.1 验证 OpenSpec、设计规则和 Android 测试/构建，以及 iOS 共享框架编译。
- [x] 3.2 构建 Web 生产分发并运行可用的浏览器测试/冒烟检查，记录环境限制。

## 验证记录

- `openspec validate replace-desktop-with-web --strict`、`git diff --check` 通过。
- Gradle `:shared:testDebugUnitTest :shared:compileKotlinIosSimulatorArm64 :shared:detekt :detekt-rules:test :androidApp:assembleDebug :webApp:wasmJsBrowserDistribution` 通过（本机设置 ANDROID_HOME）。
- `:shared:wasmJsBrowserTest` 通过，CHROME_BIN 指向本机 Playwright Chromium headless shell。
- 通过本地 HTTP 服务加载生产分发，用 Chromium 实际鼠标点击验证 Web 平台名、计数递增、Gallery、System→Light→Dark、页面返回及计数保留；检查 1280×800 和 390×844 视口，未发现 pageerror。
- 生产分发含 HTML、JS、Wasm 和共享字符串资源，位于 `webApp/build/dist/wasmJs/productionExecutable/`。
- Webpack 提示资源体积警告（Skiko Wasm 约 8 MiB、应用 Wasm 约 2 MiB）；不影响本次构建，网络体积优化留待后续评估。
- iOS 验证范围是共享代码模拟器编译，未重新运行 SwiftUI 宿主/真机；未部署 Web 或运行远端 CI。
