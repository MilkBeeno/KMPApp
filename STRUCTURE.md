# 项目结构

这份文档说明仓库里每个目录是干什么的。怎么运行和构建见 [README.md](README.md)，需求从 PRD 到代码的流程见 [spec/workflow.md](spec/workflow.md)。

## 总览

```text
KMPApp/
├── shared/            三端共享的界面、业务代码和测试
├── androidApp/        Android 入口
├── iosApp/            iOS 入口（SwiftUI 宿主）
├── webApp/            Web 入口（Kotlin/Wasm）
├── detekt-rules/      自定义代码检查规则
├── config/            检查工具的配置
├── tools/             Python 脚本：设计 token 生成、需求检查
├── docs/              产品需求文档和设计规范
├── openspec/          技术方案与行为规格
├── spec/              流程说明和 AI skill
├── .claude/           让 Claude Code 能找到 skill 的链接
├── .githooks/         提交前、推送前检查
├── .github/           CI 工作流
├── gradle/            依赖版本表和 Gradle Wrapper
└── kotlin-js-store/   Web 端 npm 依赖的锁文件
```

目录按用途分成四组：应用代码、质量检查、需求与流程、构建配置。

## 应用代码

### `shared/`

三端共享的全部界面和业务代码，也是绝大多数改动发生的地方。三个入口模块都只是薄薄一层，调用这里的 `App()`。

| 目录 | 作用 |
| --- | --- |
| `src/commonMain/` | 三端共用的代码和资源 |
| `src/androidMain/`、`src/iosMain/`、`src/wasmJsMain/` | 各平台的实现（`expect` / `actual`）：平台名称、系统返回键处理、本地存储、网络引擎；iOS 另有给 SwiftUI 用的 `MainViewController` |
| `src/commonTest/` | 三端都跑的单元测试和界面测试（Compose UI 测试） |
| `src/androidUnitTest/`、`src/iosTest/`、`src/wasmJsTest/` | 各平台的测试支撑（界面测试基类的平台实现）和只在该平台成立的测试 |
| `karma.config.d/` | 浏览器测试的补充配置：让测试能取到字符串资源，并放宽单个测试的超时 |

`src/commonMain/` 里面：

| 目录 | 作用 |
| --- | --- |
| `composeResources/values/` | 界面文案 `strings.xml`，文案不允许写死在代码里 |
| `kotlin/com/hlc/kmpapp/` | 应用入口 `App.kt`、依赖组装 `AppContainer.kt`，以及平台接口的声明 |
| `…/ui/` | 页面骨架 `FormPage`、消息与应用主题包装 `AppTheme` |
| `…/core/` | 与业务无关的底层：`config` 构建配置、`crypto` 请求加密、`network` 接口请求与人机验证重试、`storage` 本地存储、`platform` 各端的系统能力（从相册选图、图片编码、应用内网页、时区）、`web` 应用内网页发来的通知怎么解析 |
| `…/auth/` | 登录注册模块。`data/` 是接口、会话保存与会话管理，`domain/` 是输入校验、验证码倒计时、头像裁剪的计算和国家 / 地区列表，`ui/` 是欢迎、登录、注册、找回密码、设置密码、完善资料各页 |
| `…/account/ui/` | 账号信息页、退出、修改密码，以及绑定或更换手机与邮箱的几页（核实本人、验证码、输入新联系方式） |
| `…/navigation/` | 返回栈 `AppNavigator`，以及会话变化后去哪一页的规则 |
| `…/designsystem/foundation/` | 设计 token：颜色、间距、字体、阴影。由 `tools/design-tokens` 生成，是这些数值的唯一来源 |
| `…/designsystem/theme/` | 主题 `KmpTheme` 和阴影修饰符 |
| `…/designsystem/components/` | 通用组件：按钮、卡片、输入框、顶栏、底部面板、确认框、提示、加载 |
| `…/designsystem/icons/` | `KmpIcons`：应用用到的全部图标 |
| `…/designsystem/gallery/` | 设计系统展示页，从欢迎页右上角的「Design system」进入 |

`src/commonTest/` 里的 `testing/` 放测试辅助代码：`@Verifies` 注解用来把测试绑到 PRD 的验收编号上，`UiTestBase` 是界面测试的基类，`FakeBackend` 是接口测试用的假服务端。

### `androidApp/`

Android 入口。`src/main/` 里只有 `MainActivity`（调用共享的 `App()`）、`AndroidManifest.xml` 和 `res/` 下的应用图标、应用名与备份规则。

### `iosApp/`

iOS 入口，一个 Xcode 工程。

| 目录 | 作用 |
| --- | --- |
| `iosApp/` | SwiftUI 宿主代码（`iOSApp.swift`、`ContentView.swift`）、`Info.plist`、图标资源 |
| `iosApp.xcodeproj/` | Xcode 工程文件 |
| `Configuration/` | 构建配置 `Config.xcconfig`（应用名、包名等） |

### `webApp/`

Web 入口。`src/wasmJsMain/` 里只有 `main.kt`（把共享界面挂到页面上）和 `resources/index.html`。`webpack.config.d/api-proxy.js` 是本地开发时转发接口请求的代理配置。

## 质量检查

### `detekt-rules/`

项目自己写的代码检查规则，不进应用。它拦住违反设计规范的写法：写死颜色、尺寸、字号、圆角、透明度、动画参数、文字样式、阴影，绕过项目主题，写死界面文案，以及 testTag 命名不规范。

| 目录 | 作用 |
| --- | --- |
| `src/main/` | 规则实现，每条规则一个文件 |
| `src/test/` | 每条规则的单元测试 |

### `config/`

`detekt/detekt.yml`：上面这些规则的开关和例外目录。

### `tools/`

两组 Python 脚本，只用标准库。

| 目录 | 作用 |
| --- | --- |
| `design-tokens/` | 从 `kmp-tokens.json` 生成 `shared` 里的设计 token 代码 |
| `spec-check/` | 需求检查：`prd_lint.py` 查 PRD 写得合不合规，`trace_check.py` 查每条验收有没有测试计划和测试 |
| `spec-check/tests/` | 这两个脚本自己的单元测试 |

### `.githooks/`

git 钩子，克隆后执行一次 `./gradlew installGitHooks` 启用。

- `pre-commit`：提交前只跑和这次改动有关的检查。
- `pre-push`：推送前跑需求检查、设计规则检查和 Android 单测。

### `.github/`

`workflows/build.yml`：GitHub Actions 的 CI。PR 和推送到 `main` 时跑需求检查、设计规则检查、Android 单测、Web 浏览器测试、iOS 模拟器测试，并构建 Android 与 Web 产物；iOS 应用的构建打包只在手动触发时跑。同一 PR 有新提交时取消旧的一轮；只改文档（`docs/`、`openspec/`、`spec/` 和根目录的 Markdown）的 PR 会跳过 `ios-test`。

## 需求与流程

### `docs/`

给人看的文档。

| 目录 | 作用 |
| --- | --- |
| `product/` | 产品需求文档，每个模块一个子目录。`README.md` 说明放置规则并登记模块 |
| `design-system/` | 设计规范说明和展示页截图 |

### Kotlin 接口协议

`shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/` 保存客户端直接使用的请求/响应模型、方法与路径、字段约束、错误码和说明。`:shared:contractTest` 运行校验并生成参考文档，CI 上传产物。用法见 [docs/api/README.md](docs/api/README.md)。

### `openspec/`

由 OpenSpec 工具管理。PRD 说要什么，这里说技术上怎么做。

| 目录 | 作用 |
| --- | --- |
| `specs/` | 已生效的行为规格，每个能力一个子目录（目前有 `counter`、`web-app-host`） |
| `changes/` | 进行中的改动，每个改动一个子目录，含方案、设计、规格和任务清单。目前没有进行中的 |
| `changes/archive/` | 做完并归档的改动，按日期命名 |

### `spec/`

流程本身的规则。

| 路径 | 作用 |
| --- | --- |
| `workflow.md` | 需求从 PRD 到代码的完整流程、文件放哪、怎么算完成、有哪些检查 |
| `skills/kmp-prd/` | 怎么写 PRD，`references/` 里是 PRD 模板 |
| `skills/kmp-test/` | 怎么写测试计划和测试，`references/` 里是测试计划模板 |
| `skills/kmp-delivery/` | 一个需求从开工到合并的五个阶段，附检查清单 |

### `.claude/`

`skills/` 下是三个指向 `spec/skills/` 的符号链接，让 Claude Code 能自动加载这些 skill。内容以 `spec/skills/` 为准，不要直接改这里。

## 构建配置

| 路径 | 作用 |
| --- | --- |
| `gradle/libs.versions.toml` | 所有依赖和插件的版本，统一在这里改 |
| `gradle/wrapper/` | Gradle Wrapper，固定 Gradle 版本，不需要单独安装 Gradle |
| `kotlin-js-store/` | Web 端 npm 依赖的锁文件 `yarn.lock`，由构建自动维护，需要提交 |
| `settings.gradle.kts` | 声明有哪些模块 |
| `build.gradle.kts` | 根构建脚本：声明插件，注册 `installGitHooks` 任务 |
| `gradle.properties` | Gradle 运行参数 |
| `gradlew`、`gradlew.bat` | Gradle Wrapper 的启动脚本 |

## 根目录的其他文件

| 文件 | 作用 |
| --- | --- |
| `README.md` | 项目介绍、环境要求、运行与构建命令 |
| `AGENTS.md` | 给 AI 助手和协作者的约定：分支与 PR 规则、开工前该读什么 |
| `STRUCTURE.md` | 本文件 |
| `LICENSE` | 许可证 |
| `.gitignore` | 不进 Git 的文件 |

## 不进 Git 的目录

这些目录本地会出现，但都被忽略，删掉后会自动重新生成：

- `build/`、各模块下的 `build/`：构建产物。
- `.gradle/`、`.kotlin/`：构建缓存。
- `.idea/`：IDE 配置。
- `local.properties`：本机 Android SDK 路径，需要自己创建。
