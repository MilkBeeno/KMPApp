# KMPApp

基于 Kotlin Multiplatform 和 Compose Multiplatform 的 Android、iOS、Web 项目，包名 `com.hlc.kmpapp`。三端共享界面和业务代码，入口保持独立。

## 项目结构

每个目录的作用见 [STRUCTURE.md](STRUCTURE.md)，这里只列模块。

- `shared`：公共界面、业务代码、平台接口和共享测试。
- `androidApp`：Android 入口，最低 Android 7.0 / API 24。
- `iosApp`：SwiftUI 宿主，支持 Apple Silicon 模拟器和 ARM64 真机，最低 iOS 15.3。
- `webApp`：Kotlin/Wasm 浏览器入口，通过 ComposeViewport 加载共享 UI。
- `detekt-rules`：自定义 detekt 规则，禁止界面代码绕过设计 token：颜色、dp、sp、圆角、透明度、动画时长、缓动、文字样式、阴影，直接读取 `MaterialTheme`，以及写死界面文案；另检查 testTag 命名。
- `tools/spec-check`：PRD 形式检查与需求追溯检查脚本（Python 3，只用标准库）。
- `gradle/libs.versions.toml`：统一依赖版本管理。

未登录时启动进入 `WelcomeScreen`，登录后进入账号信息页。设计系统预览从开发工具页进入（见下文「开发工具」）。计数演示首页及相关状态已移除。
界面文案放在 `shared/src/commonMain/composeResources/values/strings.xml`。
UI 遵循 KMP 设计规范（`shared/.../designsystem/`），颜色、间距、字体等 token 与组件用法见 [docs/design-system/README.md](docs/design-system/README.md)。
登录与账号状态由 ViewModel 和会话层管理，返回栈在 `App` 入口恢复。
`shared` 开启显式 API 检查，CI 将 Kotlin 编译警告视为错误。平台信息函数保持 internal，仅导出应用入口。

## 环境

JDK 17、Android SDK 35、IntelliJ IDEA 或 Android Studio。项目自带 Gradle 8.14.3 Wrapper，无需单独安装 Gradle。

版本固定为 Kotlin 2.2.20、Compose Multiplatform 1.9.0、Android Gradle Plugin 8.10.1。版本选择参考 [Kotlin 官方兼容表](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)。

在项目根目录创建 `local.properties`，设置本机 SDK 路径（不提交 Git）：

```properties
sdk.dir=/your/path/to/Android/sdk
```

### 接口配置

登录等功能要访问后端，在 `local.properties` 里加下面几项，值向项目负责人要。**不要写进仓库里的任何文件。**

| 配置项 | 环境变量 | 说明 |
| --- | --- | --- |
| `kmpapp.api.baseUrl` | `KMPAPP_API_BASE_URL` | 服务器地址，`https://` 开头 |
| `kmpapp.api.environment` | `KMPAPP_API_ENVIRONMENT` | 测试环境填 `beta`，生产环境留空 |
| `kmpapp.password.key` | `KMPAPP_PASSWORD_KEY` | 密码加密的密钥，8 字节 |
| `kmpapp.password.iv` | `KMPAPP_PASSWORD_IV` | 密码加密的 IV，8 字节 |
| `kmpapp.code.key` | `KMPAPP_CODE_KEY` | 发送验证码加密的密钥，8 字节 |
| `kmpapp.url.userAgreement` | `KMPAPP_URL_USER_AGREEMENT` | 用户协议网页的地址；不配时注册页的协议名称不可点。followme 的用户协议页要在地址后带 `?clientType=fmApp` 才显示正文 |
| `kmpapp.url.privacyPolicy` | `KMPAPP_URL_PRIVACY_POLICY` | 隐私政策网页的地址；同上 |
| `kmpapp.url.captcha` | `KMPAPP_URL_CAPTCHA` | 滑块验证页的地址；不配时被要求人机验证的请求按失败处理 |
| `kmpapp.url.deleteAccount` | `KMPAPP_URL_DELETE_ACCOUNT` | 注销网页的地址；不配时账号信息页不显示「Delete account」 |

两处都有时以 `local.properties` 为准。不配置也能编译和跑测试，只是请求都按网络失败处理。这些值会编译进应用，能被提取出来，不能当作机密依赖。

后端还没有对浏览器放行跨域。本地运行 Web（`:webApp:wasmJsBrowserDevelopmentRun`）时，开发服务器会把 `/api` 转发到上面配置的地址，页面改为请求自己的地址；这只在 `localhost` 下生效，部署到其他域名不受影响；在本机用静态服务器预览发布产物时没有这层转发，请求会失败。

### 开发工具

联调用的悬浮球：点开后可以看设计系统预览、切换主题、切换接口域名（只能在下面配置的列表里选）。默认关闭，在 `local.properties` 里打开：

| 配置项 | 环境变量 | 说明 |
| --- | --- | --- |
| `kmpapp.devtools` | `KMPAPP_DEVTOOLS` | 填 `true` 打开；不填或填别的值时应用里没有悬浮球 |
| `kmpapp.api.hosts` | `KMPAPP_API_HOSTS` | 可切换的域名，格式 `名称=地址\|环境标记;名称=地址`，环境标记可省略 |

例如 `kmpapp.api.hosts=Release=https://api.example.com;Beta=https://beta.example.com|beta`。切换域名会退出登录；选择存在本机，重启后仍然有效；列表里没有 `kmpapp.api.baseUrl` 那个地址时，弹窗里会多一项「Use build default」用来换回去。各环境共用上面那组加密密钥。

**不要给对外发布的包打开这个开关**：拿到包的人能看到并切换到这里配置的所有地址。CI 不配置它，所以 CI 产物里没有开发工具。需求见 [`docs/product/devtools/prd.md`](docs/product/devtools/prd.md)。

## 运行和构建

```bash
# macOS / Linux；Windows 请使用 gradlew.bat
./gradlew :webApp:wasmJsBrowserDevelopmentRun
./gradlew :shared:wasmJsBrowserTest
./gradlew :shared:testDebugUnitTest
./gradlew :shared:iosSimulatorArm64Test
./gradlew :shared:allTests
./gradlew :shared:detekt
./gradlew :androidApp:assembleDebug
./gradlew :webApp:wasmJsBrowserDistribution
python3 tools/spec-check/prd_lint.py
python3 tools/spec-check/trace_check.py
```

Android APK 位于 `androidApp/build/outputs/apk/debug/androidApp-debug.apk`。连接设备或启动模拟器后：

```bash
./gradlew :androidApp:installDebug
adb shell am start -n com.hlc.kmpapp/.MainActivity
```

## Web

Web 使用 Kotlin/Wasm，要求支持 WasmGC 的现代浏览器；不提供旧浏览器的 JavaScript 回退。开发服务器由以下命令启动，访问地址见终端输出：

```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```

生产构建运行 `./gradlew :webApp:wasmJsBrowserDistribution`，静态文件位于 `webApp/build/dist/wasmJs/productionExecutable/`。将整个目录部署到静态服务器，确保 `.wasm` 以 `application/wasm` 提供；通过 HTTP(S) 访问，不要直接打开本地 HTML 文件。

首次 Web 构建会由 Kotlin Gradle 插件下载 Node.js、Yarn 和 npm 依赖，需要网络连接。浏览器测试使用 Chrome Headless，需要安装 Chrome/Chromium；非标准安装路径可通过 `CHROME_BIN` 指定。

## iOS

需要安装完整 Xcode，选择开发者目录并完成首次启动配置：

```bash
sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
open iosApp/iosApp.xcodeproj
```

选择 `iosApp` scheme 和可用的 ARM64 模拟器运行。Xcode 构建阶段会自动调用 `:shared:embedAndSignAppleFrameworkForXcode`。真机调试需在 `iosApp/Configuration/Config.xcconfig` 填写自己的 `TEAM_ID`，并配置 Apple 签名。

只有 Command Line Tools 的机器不能编译 iOS。本项目已在本机使用 Xcode 27.3、iPhone 17 Pro / iOS 26.5 模拟器完成编译、安装和启动验证。

可通过命令行检查完整的 SwiftUI 宿主与 Kotlin 框架构建：

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -configuration Debug -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO ARCHS=arm64 build
```

这条命令只用来检查能否编译：关掉签名的包没有钥匙串权限，登录状态存不下来，重启后会回到欢迎页。要在模拟器里实际使用，去掉 `CODE_SIGNING_ALLOWED=NO`，用 Xcode 默认的本地签名。

## 持续集成

GitHub Actions 在 PR 和推送到 `main` 时运行需求检查（PRD 形式、需求追溯、OpenSpec 校验）、设计规则检查、共享 Android 单测、Web 浏览器测试和 iOS 模拟器测试，构建 Android APK 与 Web 静态产物。没有 PR 的功能分支推送后不会自动运行；同一 PR 有新提交时，旧的一轮会取消。只改文档（`docs/`、`openspec/`、`spec/` 和根目录的 Markdown）的 PR 会跳过 `ios-test`。手动触发工作流会同时在 macOS 上编译 iOS 模拟器框架和完整 SwiftUI 宿主。成功后可在 Actions 的 Artifacts 中下载 Android APK、Web 静态文件，以及手动构建生成的 ARM64 iOS 模拟器应用压缩包。发布签名、商店上架和 Web 部署不包含在初始化中。

平台无关业务测试放在 `shared/src/commonTest`，由各平台测试任务执行。应用不再包含 JVM 桌面 target；`detekt-rules` 仍使用 JVM 运行构建检查。

## 接口协议

接口路径、模型、字段约束与错误码统一在 `shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/`，客户端直接复用。运行 `./gradlew :shared:contractTest` 校验并生成参考文档，CI 上传 `KMPApp-contract-reference`。维护方式与公共约定见 [Kotlin 接口契约](docs/api/README.md)。

## 协作流程

分支统一为 `main → codex/<task> → PR → main`：先执行 `git fetch origin --prune`，再用 `git switch -c codex/<task> origin/main` 建立功能分支。PR 默认 Draft，目标为 `main`，经审核和 CI 后按授权合并。`dev` 不再作为集成分支，也不再与 `main` 往返合并。

需求按「PRD → OpenSpec change → 实现与测试 → Draft PR」推进：PRD 放在 `docs/product/`，规则与 AI skill 在 `spec/`。流程、文件落点和完成标准见 [spec/workflow.md](spec/workflow.md)。

克隆后执行一次 `./gradlew installGitHooks`，启用提交前和推送前检查（见 spec/workflow.md 的「门禁」一节）。

## 来源

iOS 宿主、应用图标和 Gradle Wrapper 基于 [Kotlin 官方 KMP 模板](https://github.com/Kotlin/KMP-App-Template)，保留 Apache 2.0 许可；构建配置与共享示例已针对本项目重新编写。
