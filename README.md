# KMPApp

基于 Kotlin Multiplatform 和 Compose Multiplatform 的 Android、iOS、桌面端项目，包名 `com.hlc.kmpapp`。三端共享界面和业务代码，入口保持独立。

## 项目结构

- `shared`：公共界面、业务代码、平台接口和共享测试。
- `androidApp`：Android 入口，最低 Android 7.0 / API 24。
- `iosApp`：SwiftUI 宿主，支持 Apple Silicon 模拟器和 ARM64 真机，最低 iOS 15.3。
- `desktopApp`：JVM 桌面入口，支持 macOS、Windows、Linux。
- `detekt-rules`：自定义 detekt 规则，禁止在界面代码里写死颜色值、dp、sp、圆角、透明度和动画时长。
- `gradle/libs.versions.toml`：统一依赖版本管理。

共享 UI 的状态保留在 `App` 入口，`ui/HomeScreen` 只接收状态和事件回调，便于预览和复用。
界面文案放在 `shared/src/commonMain/composeResources/values/strings.xml`。
UI 遵循 KMP 设计规范（`shared/.../designsystem/`），颜色、间距、字体等 token 与组件用法见 [docs/design-system/README.md](docs/design-system/README.md)。
当前计数器是界面本地状态，使用 `rememberSaveable`；后续引入业务状态时再添加 ViewModel。
`shared` 开启显式 API 检查，CI 将 Kotlin 编译警告视为错误。平台信息函数保持 internal，仅导出应用入口。

## 环境

JDK 17、Android SDK 35、IntelliJ IDEA 或 Android Studio。项目自带 Gradle 8.14.3 Wrapper，无需单独安装 Gradle。

版本固定为 Kotlin 2.2.20、Compose Multiplatform 1.9.0、Android Gradle Plugin 8.10.1。版本选择参考 [Kotlin 官方兼容表](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)。

在项目根目录创建 `local.properties`，设置本机 SDK 路径（不提交 Git）：

```properties
sdk.dir=/your/path/to/Android/sdk
```

## 运行和构建

```bash
# macOS / Linux；Windows 请使用 gradlew.bat
./gradlew :desktopApp:run
./gradlew :shared:jvmTest
./gradlew :shared:testDebugUnitTest
./gradlew :shared:allTests
./gradlew :shared:detekt
./gradlew :androidApp:assembleDebug
./gradlew :desktopApp:createDistributable
```

Android APK 位于 `androidApp/build/outputs/apk/debug/androidApp-debug.apk`。连接设备或启动模拟器后：

```bash
./gradlew :androidApp:installDebug
adb shell am start -n com.hlc.kmpapp/.MainActivity
```

桌面应用目录位于 `desktopApp/build/compose/binaries/main/app/`。原生安装包需在相应操作系统构建：

```bash
./gradlew :desktopApp:packageDistributionForCurrentOS
```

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

## 持续集成

GitHub Actions 在 push / pull request 时运行共享 JVM 测试与 Android 单测任务、构建 Android APK，并生成完整 Linux 桌面应用。手动触发工作流会同时在 macOS 上编译 iOS 模拟器框架和完整 SwiftUI 宿主。成功后可在 Actions 的 Artifacts 中下载 Android APK、Linux 桌面应用压缩包，以及手动构建生成的 ARM64 iOS 模拟器应用压缩包。发布签名和商店上架不包含在初始化中。

平台信息实现的测试放在 `shared/src/jvmTest`；新增平台无关业务测试时放在 `commonTest`。

## 来源

iOS 宿主、应用图标和 Gradle Wrapper 基于 [Kotlin 官方 KMP 模板](https://github.com/Kotlin/KMP-App-Template)，保留 Apache 2.0 许可；构建配置与共享示例已针对本项目重新编写。
