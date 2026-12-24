## Context

动手之前，`App` 用两个 `rememberSaveable` 状态切换首页和设计系统预览页，没有网络、存储和 ViewModel。后端是 followme 现有接口，协议见 `contract/`，不能改。仓库是公开的，密钥、服务器地址不能进仓库。

## Goals / Non-Goals

**Goals:** 三端共用一套界面、流程和业务代码；平台差异收在少数接口后面；所有业务规则能用假服务端在 `commonTest` 里测。

**Non-Goals:** 不做 PRD「非目标」里的内容；不从契约自动生成 Kotlin；不搬 followme 的埋点、机构列表和聊天连接。

## Decisions

### 代码结构

```text
shared/src/commonMain/kotlin/com/hlc/kmpapp/
├── core/
│   ├── config/     AppConfig（构建时生成）
│   ├── crypto/     Des、Base64 封装、PasswordCipher、CodeRequestCipher
│   ├── network/    ApiClient、ApiResult、拦截逻辑
│   ├── storage/    KeyValueStore、SecureStore（expect/actual）
│   └── platform/   ImagePicker、GoogleAuthorizer、CaptchaHost、UrlOpener（接口）
├── auth/
│   ├── data/       AuthApi、AccountApi、SessionStore、SessionManager、数据类
│   ├── domain/     AuthValidation、CodeCountdown、AreaCatalog、ContactChangePlan
│   └── ui/         每个页面一个 Screen、ViewModel、TestTags
├── account/ui/
└── navigation/     AppRoute、AppNavigator
```

### 分层与状态

- 每个页面一个 ViewModel，对外给一个不可变的 `UiState`（`StateFlow`）和一次性事件（进入某页、提示）。界面只渲染状态、上报操作。
- ViewModel 用 JetBrains 的多平台 lifecycle 库：Android 旋转会销毁界面，表单与倒计时要跨旋转保留，而密码不能写进 `rememberSaveable`（会落到系统保存的状态里）。
- 依赖用手写的 `AppContainer` 组装，不引入依赖注入框架：依赖只有十来个，框架的好处抵不过多一个库。

### 导航

自写 `AppNavigator`：一个 `AppRoute` 列表当返回栈，支持前进、返回、清栈后进入。不用导航库，因为流程需要的只是「登录成功后清栈」「设置密码返回时跳过验证码页」这类栈操作，自写更容易单测。栈保存时只存路由名和非敏感参数；注册凭证放在 ViewModel 里，进程被杀后回到邮箱注册页重新验证。Web 端在应用内能返回时往浏览器历史里垫一条记录，浏览器后退等于返回上一页；不支持浏览器的前进。

### 网络

- Ktor 客户端：Android 用 OkHttp 引擎，iOS 用 Darwin 引擎，Web 用浏览器 fetch。`commonTest` 用 MockEngine。
- `ApiClient.request` 返回 `ApiResult`：`Success(data)`、`Failure(code, message)`、`NetworkError`。调用方不接触异常，提示口径在一处实现。
- 一次请求依次经过：加请求头 → 发送 → 处理新 token → 判断会话失效 → 判断人机验证 → 解外壳。
- 人机验证：`CaptchaGate` 用互斥锁保证同时只弹一次；拿到凭证后只重发一次。
- 不打印请求体；调试日志只含方法、路径、状态码和业务码。

### 加密

三端没有共同的 DES 实现（浏览器的 Web Crypto 不提供 DES），所以在 `commonMain` 写纯 Kotlin 的 DES/CBC/PKCS5，用公开标准测试向量验证，再用一组测试专用密钥与 JVM 的 `javax.crypto` 对比结果。DES 本身已不安全，这里只为兼容后端，不用于本地存储。

### 配置与密钥

Gradle 任务从 `local.properties`（已被 git 忽略）或环境变量读取服务器地址、两组密钥、Google 客户端 ID、协议与滑块页地址，生成 `AppConfig` 到 `build/`。缺项时生成空值：编译与测试照常，请求返回 `NetworkError`，Google 按钮隐藏。CI 不配置真实值。Web 包里的密钥任何人都能读到，这一点无法避免，只能由后端把它当作公开值看待。

### 会话

- `SessionStore` 存 token 与资料；`SessionManager` 是唯一能改会话的地方，对外给 `StateFlow<SessionState>` 和带原因的变更事件。
- 去向由原因决定，不由「有没有会话」决定：登录进账号信息页，注册进完善资料，注销进完成页，退出、改密码、重设密码、失效进欢迎页。
- 存储：token 在 iOS 放钥匙串；Android 放应用私有 SharedPreferences 并从备份规则里排除（与 followme 的存法一致，多了排除备份）；Web 放 localStorage。
- iOS 钥匙串在卸载后仍保留：首次启动标记放在 NSUserDefaults，标记不存在时先清钥匙串，避免重装后自动登录旧账号。
- 续期：已登录时响应头带来的新 token 在本次启动内 2 小时最多换一次，计时只放内存；登录、注册响应和登录状态响应体的 token 立即生效。
- 失效：多个并发 401 只处理一次，用会话版本号判断，旧会话的迟到响应不会清掉新会话。
- 退出：先记下 token、清本地会话并跳转，再在后台用记下的 token 通知服务端，网络失败不影响退出。

### 注册

- 注册接口成功后要拿到 token 才能取登录状态。响应头带了就用它；没带（浏览器读不到，或服务端没下发）就用刚设的密码登录一次。这样 Web 端不必等 `Q-WEB-ACCESS` 定下注册后的取法。
- 验证码通过后得到的凭证只放内存（`PendingRegistration`），不进系统保存的状态；进程被回收后回到邮箱注册页重新验证。
- 从设置密码页返回时跳过验证码页，直接回到注册方式页：验证码已经用掉。
- 注册接口成功之后再出错（取不到 token、取不到登录状态），账号其实已经建好：这时提示用户去登录并进入邮箱登录页，不留在设置密码页重试。
- 注册成功后返回栈是「账号信息 → 完善资料」，跳过、返回和保存成功都落到账号信息页。
- 两个协议页的地址在构建时注入（`Q-H5-URL`）；没配时协议名称显示为普通文字。

### 手机登录与找回密码

- 国家 / 地区列表从 followme 的数据生成成一份 Kotlin 常量（`AreaData.kt`），不在运行时读文件；它的内容与 followme 逐条一致。
- 默认区号：上次用手机号登录成功时的区号 → 地区接口返回的区号 → 空（由用户自己选）。上次的区号放在普通的本地存储里，退出登录后保留。
- 国家 / 地区面板是页面里的一个底部面板，不是单独的一页，所以不进返回栈。
- 注册和找回密码共用「发验证码」的倒计时逻辑（`CodeSender`）和设置密码页；设置密码页做哪一样由通过验证时记下的用途决定。
- 找回密码不检查账号是否存在，对没注册的账号也一样回应，不泄露谁注册过。
- 重设成功后结束本机会话并回到欢迎页，不另外提示，与 followme 一致。
- 从设置密码页返回时跳过找回密码页，回到邮箱登录页；找回密码若是从手机登录页进去的，手机登录页也一并跳过，与 PRD 和 followme 一致。
- 手机号只收数字，粘贴或自动填充带进来的加号、空格、横线都去掉（followme 的输入框也只能输数字）。

### 修改密码与联系方式

- 修改密码的请求里，新密码放在 `NewPassword`、当前密码放在 `OldPassword`，与字段名一致。followme Android 填反了，照它的填法，后端回「Account or Password Error」（2026-12-24 在 Beta 环境实测）。成功后结束本机会话回到欢迎页，并提示修改成功。
- 换绑分几步由 `ContactChangePlan` 决定：账号绑了联系方式的先用其中一个核实本人，两种都绑了默认用和要改的同一种、可以切换；都没绑的直接输入新的。
- 验证码用途：核实本人是 `verify`；新联系方式在账号原来就有这一种时是 `update`（更换），没有时是 `tobind`（新增）。
- 绑定接口用的是新联系方式验证码换来的凭证，核实本人得到的凭证不上传，与 followme 一致。
- 换绑的进度（`ContactChangeFlow`）只放内存，不进系统保存的状态；进程被回收后回到账号信息页重新开始。
- 核实本人通过后，返回栈换成「账号信息 → 输入新联系方式」，验证码页不留在栈里；绑定成功后回到账号信息页，本地会话里对应的一项直接换成新值。
- 验证码页进入时自动发一次，填满 4 位自动提交。

### 应用内网页：滑块验证与注销

- 滑块验证页和注销网页都在应用里打开（Android 用 WebView，iOS 用 WKWebView，Web 用 iframe），由共享的 `WebPageScreen` 包一层顶栏。
- 网页通知应用沿用 followme 的约定：页面调用 `__fm_native__.syncAppState(json)`，`json` 里的 `code` 说明是什么事（滑块凭证、注销已提交）；`__fm_native__.closeWebView()` 要求关掉页面。iOS 上注入一个同名对象，把调用转成 WebKit 的消息，followme 的网页在 iOS 上其实不找这个对象，而是直接给名为 `syncAppState`、`closeWebView` 的 WebKit 消息通道发消息，所以这两个通道也要注册；注入的同名对象留给按 Android 写法调用的网页（比如本机测试页）。
- 网页发来的内容不可信：解析放在共享的 `WebBridge` 里，认不出的一律忽略；凭证限制长度、不许带控制字符。
- 只让页面留在原来的站点（协议、主机、端口都相同）；跳到别的站点后，那里的脚本通知不到应用。Android 上页面里嵌的第三方 iframe 目前仍能调用这个入口（它最多能让本机退出登录或关掉页面），改用带来源校验的消息通道留作后续。
- 打开网页的请求除了登录凭证，还要带 `x-app-info`、`x-sdk-info`、`lang`，测试环境再带 `env`，与 followme 一致（`WebPageIdentity.headers`）。少了它们，网页当自己是在普通浏览器里：不找应用要登录信息，随后跳去网站的登录页（2026-12-24 在 Beta 环境实测）。
- 网页一打开就向应用要登录信息（消息的 `code` 为 `401004`），应用要回话，否则网页一直停在加载中。回话方式是 followme 约定的：执行 `window.__fm_native_callback__.<resolveName>(<JSON>)`，内容有 `USER_TOKEN`（带 `Bearer ` 前缀，没有凭证时为空）、`clientType`、`lang`、`xAppInfo`、`xSDKInfo`、`systemLanguage`。回调名来自网页、要拼进脚本执行，所以只认 `resolve_<数字>`；回话只在还停在原来站点的页面里执行。其余消息不回。
- 这些只给和接口同一个站点的网页；别的站点的网页既不带请求头也不回话。
- followme 还会给地址加语言、主题等参数、在 User-Agent 后面加标记；这里没做，注销页不依赖它们，滑块页待实测。
- 还没做、联调时要逐条看的：系统返回先让网页后退一步、加载失败的提示页、网页里的 `alert` / `confirm`、旋转屏幕后网页从头加载。
- 登录凭证只交给和接口同一个站点的 https 页面（本机调试的 localhost 例外），滑块页不给。带法与 followme 一致：打开网页的第一个请求加 `Authorization: Bearer <凭证>` 请求头，网页来要时再回给它一次（见上），不用 Cookie。会话变化时清掉网页留下的 Cookie 和本地存储（iOS 用不落盘的数据存储）。
- 接口层要滑块凭证时在 `CaptchaController` 里挂起，界面据此把滑块页盖在当前页面上；用户完成后同一个请求带着凭证重发，关闭则按失败处理。没配滑块地址时直接按失败处理。
- 注销网页通知「已提交」后本机退出登录，进入注销完成页；这一页只出现一次，进程被回收后回到欢迎页。日期按设备时区的提交当天加 15 天算（followme 是加 15×24 小时，跨夏令时切换的那几天可能差一天）。
- Web 端的 iframe 带不了请求头，网页怎样通知父页面也没约定，留到任务 8.3。

### Google 登录

- 各端的授权藏在 `GoogleAuthorizer` 接口后面，容器里没有它时两个页面都不显示 Google 按钮；邮箱登录页的「or」隔开的是密码登录和其他登录方式，还有手机登录入口时保留。目前三端都还没有实现，等客户端 ID（`Q-GOOGLE-CLIENT`）。
- 授权取消不提示、不发请求；授权成功后用凭证调登录接口，之后和密码登录一样取登录状态、建立会话，直接进账号信息页。

### 平台能力

| 能力 | Android | iOS | Web |
| --- | --- | --- | --- |
| Google 授权 | Credential Manager | ASWebAuthenticationSession + OAuth PKCE | Google Identity Services 渲染的官方按钮，叠在画布上 |
| 选头像 | 系统照片选择器 | PHPicker | 文件选择框 |
| 滑块与注销网页 | WebView | WKWebView | iframe |
| 系统返回 | 现有 `SystemBackHandler` | 边缘返回手势 | 浏览器后退 |

裁剪界面写在共享代码里，输出边长不超过 1024 的 JPEG。三端都只从相册选图（followme 也没有拍照入口），系统照片选择器不需要相册权限。Web 的 Google 凭证只能由官方按钮触发，所以 Web 上不用自绘按钮；它不通知取消，取消时页面本来就没有变化。滑块页与注销页用一层桥接传递消息，网页能调用的方法只有「交回凭证」「通知注销已提交」，并只接受配置里的域名。

### 三端差异

- Web 读不到 `Set-Cookie`，也不能设置 `Cookie`。登录后改用登录响应体里的 `user.token`（是否必有要后端确认）；注册响应没有已知的 token，注册后怎样取得、以及怎样续期，都等 `Q-WEB-ACCESS` 定下来。续期做好之前，token 过期就重新登录。
- Web 开发时用 webpack 开发服务器把接口代理到测试环境，绕过跨域；这只用于本地开发。
- `x-app-info` 的终端标识、注册来源等值按端不同，放在 `ClientInfo` 的平台实现里。

### 设计系统

新增 `KmpTextField`、`KmpCodeField`、`KmpNavBar`、`KmpBottomSheet`、`KmpDialog`、`KmpToast`、`KmpLoadingOverlay`、`KmpTextButton`，全部只用现有 token，并在预览页展示各种状态。按设计规范，「Sign in」「Continue」这类主操作用 `Primary` 意图，不用 `Brand`。图标用矢量资源自绘或取自 Material 图标；Google 标识按 Google 的品牌规范使用官方配色。

### 范围变更（2026-12-22）

原方案有一个按端的「必须登录」开关：关闭时冷启动进演示首页，点账号入口才进欢迎页。M3 期间 `remove-counter-welcome-entry` 删除了演示首页，这个开关随之取消：

- 没登录时冷启动进欢迎页，已登录时进账号信息页；登录成功后也进账号信息页。
- 影响的里程碑：M3 不再有首页账号入口；M5 的「打开登录门槛」（5.4）和 M8 的「打开 Web 的登录门槛」（8.1）不再需要。
- 没有配置接口的构建（包括 CI 产物）只能停在欢迎页，登录会提示「Request failed, please try again」。原方案「中途合并的里程碑不把人挡在应用外」不再成立，这是接受的结果：应用里已经没有不用登录的内容。
- Web 端在后端放行跨域（`Q-WEB-ACCESS`）之前，只有本地开发代理下能登录，线上打开会停在欢迎页。

`App` 接收可替换的 `AppContainer`，测试用它注入假服务端和已登录会话。

## Risks / Trade-offs

- [公开仓库含私有接口信息] → 需求方 2026-12-22 决定仓库保持公开，接口路径和字段名可以公开；密钥、服务器地址、token、客户端 ID 不进仓库，只放本机配置。
- [Web 跨域未放行] → Web 端先靠代理开发与测试；上线依赖后端，单独作为最后一个里程碑。
- [测试环境触发人机验证后登录不了] → 滑块地址未定前按失败提示处理；联调时请后端把测试账号加入白名单。
- [契约取自源码，没有经过后端确认] → M2 结束时用测试账号逐个接口冒烟，差异先改契约。
- [改密码的字段疑似写反] → 按 followme 的发送方式实现，联调用测试账号验证旧密码失效、新密码可用。
- [iOS 模拟器的单测进程可能没有钥匙串权限] → M2 先验证；不行就只在宿主应用里手动验证 `SecureStore`。
- [自写 DES 出错会导致全部登录失败] → 标准向量加 JVM 实现对比双重验证。
- [新增依赖与 Kotlin 2.2.20、Compose 1.9.0 不兼容] → M1 第一步就把依赖加进来，三端都构建通过再往下做。

## Migration Plan

按 `tasks.md` 的里程碑逐个 PR 合并。没有存量数据迁移。

## Open Questions

见两份 PRD 的「待确认 Open Items」。对应的里程碑：`Q-CLIENT-ID-VALUES` 影响 M2 的 iOS 冒烟，`Q-GOOGLE-CLIENT` 影响 M7，`Q-WEB-ACCESS`、`Q-CAPTCHA-WEB` 影响 M8。
