# 登录注册 测试计划

对应 PRD：[`login-prd.md`](./login-prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-AUTH-WELCOME/AC1 | ui | 全部 | `WelcomeScreenUiTest`：没有会话时显示标题、副标题和两个按钮 |
| REQ-APP-AUTH-WELCOME/AC2 | ui | 全部 | `AuthNavigationUiTest`：点「Get Started」后显示注册方式页 |
| REQ-APP-AUTH-WELCOME/AC3 | ui | 全部 | `AuthNavigationUiTest`：点「Sign In」后显示邮箱登录页 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC1 | unit | 全部 | `AuthValidationTest`、`EmailLoginViewModelTest`：邮箱边界值与按钮可用状态 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC1 | ui | 全部 | `EmailLoginScreenUiTest`：无效时按钮禁用，有效时可点 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC2 | unit | 全部 | `EmailLoginViewModelTest`：成功后写入会话并产生进入账号信息页事件 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC2 | ui | 全部 | `AuthNavigationUiTest`：登录成功后显示账号信息页且返回栈里没有登录页 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC3 | unit | 全部 | `EmailLoginViewModelTest`：失败时保留输入，提示等于服务端原因 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC4 | unit | 全部 | `EmailLoginViewModelTest`：网络异常时提示通用失败文案 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC5 | unit | 全部 | `EmailLoginViewModelTest`：请求未返回时连点两次，假服务端只收到 1 个请求 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC6 | ui | 全部 | `KmpTextFieldUiTest`：点眼睛图标切换明文与圆点 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC7 | ui | 全部 | `AuthNavigationUiTest`：三个入口分别到达对应页面 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC8 | unit | 全部 | `SessionManagerTest`：登录成功但登录状态失败时会话为空，返回失败 |
| REQ-APP-AUTH-LOGIN-EMAIL/AC9 | ui | 全部 | `AuthNavigationUiTest`：从欢迎页进入后点返回，显示欢迎页；从注册方式页进入的情况在 M4 补 |
| REQ-APP-AUTH-LOGIN-PHONE/AC1 | unit | 全部 | `PhoneLoginViewModelTest`：存有上次区号 65 时初始区号为 65，不请求地区接口 |
| REQ-APP-AUTH-LOGIN-PHONE/AC2 | unit | 全部 | `PhoneLoginViewModelTest`：无记录时取接口值；接口失败时为空且按钮禁用 |
| REQ-APP-AUTH-LOGIN-PHONE/AC3 | unit | 全部 | `PhoneLoginViewModelTest`：成功后会话与区号都已保存 |
| REQ-APP-AUTH-LOGIN-PHONE/AC4 | unit | 全部 | `PhoneLoginViewModelTest`：失败时保留输入，已存区号不变 |
| REQ-APP-AUTH-AREA-PICKER/AC1 | ui | 全部 | `AreaPickerUiTest`：显示标题和分组；当前区号为 1 时，美国与加拿大都是选中样式 |
| REQ-APP-AUTH-AREA-PICKER/AC2 | unit | 全部 | `AreaSearchTest`：「sing」「65」「SG」都能搜到 Singapore，不区分大小写 |
| REQ-APP-AUTH-AREA-PICKER/AC3 | ui | 全部 | `AreaPickerUiTest`：搜「zzzz」显示空结果文案 |
| REQ-APP-AUTH-AREA-PICKER/AC4 | ui | 全部 | `AreaPickerUiTest`：点 Singapore 后面板关闭且区号为 65 |
| REQ-APP-AUTH-AREA-PICKER/AC5 | ui | 全部 | `AreaPickerUiTest`：点索引 S 后 S 组标题可见 |
| REQ-APP-AUTH-LOGIN-GOOGLE/AC1 | unit | 全部 | `GoogleLoginViewModelTest`：用假授权器返回凭证，登录成功后进入账号信息页 |
| REQ-APP-AUTH-LOGIN-GOOGLE/AC1 | manual | 全部 | 配置客户端 ID 后，在每一端点 Google 按钮，用测试账号授权；期望：进入账号信息页，不出现完善资料页 |
| REQ-APP-AUTH-LOGIN-GOOGLE/AC2 | unit | 全部 | `GoogleLoginViewModelTest`：授权器返回取消时没有请求也没有提示 |
| REQ-APP-AUTH-LOGIN-GOOGLE/AC3 | unit | 全部 | `GoogleLoginViewModelTest`：服务端失败时提示其原因 |
| REQ-APP-AUTH-LOGIN-GOOGLE/AC4 | ui | 全部 | `EmailLoginScreenUiTest`、`RegisterEntryScreenUiTest`：未配置时没有 Google 按钮；注册方式页没有「or」，邮箱登录页的「or」随手机登录入口保留 |
| REQ-APP-AUTH-REGISTER-ENTRY/AC1 | ui | 全部 | `AuthNavigationUiTest`：进入邮箱注册页 |
| REQ-APP-AUTH-REGISTER-ENTRY/AC2 | ui | 全部 | `RegisterEntryScreenUiTest`：协议文案逐字一致 |
| REQ-APP-AUTH-REGISTER-ENTRY/AC3 | ui | 全部 | `RegisterEntryScreenUiTest`：点两个链接分别用对应地址调用打开网页 |
| REQ-APP-AUTH-REGISTER-ENTRY/AC4 | ui | 全部 | `AuthNavigationUiTest`：进入邮箱登录页 |
| REQ-APP-AUTH-REGISTER-ENTRY/AC5 | ui | 全部 | `AuthNavigationUiTest`：从邮箱登录页进入后返回，显示欢迎页 |
| REQ-APP-AUTH-REGISTER-EMAIL/AC1 | unit | 全部 | `RegisterViewModelTest`：邮箱未注册时发出注册用途的验证码请求并开始倒计时 |
| REQ-APP-AUTH-REGISTER-EMAIL/AC2 | unit | 全部 | `RegisterViewModelTest`：邮箱已注册时没有发码请求、没有倒计时，提示文案一致 |
| REQ-APP-AUTH-REGISTER-EMAIL/AC3 | unit | 全部 | `RegisterViewModelTest`：校验通过后带着凭证进入设置密码 |
| REQ-APP-AUTH-REGISTER-EMAIL/AC4 | unit | 全部 | `RegisterViewModelTest`：检查请求失败时没有发码请求 |
| REQ-APP-AUTH-VERIFY-CODE/AC1 | unit | 全部 | `CodeCountdownTest`：虚拟时间下每秒减 1，从 60 开始且不可点 |
| REQ-APP-AUTH-VERIFY-CODE/AC2 | unit | 全部 | `CodeCountdownTest`：60 秒后可重发 |
| REQ-APP-AUTH-VERIFY-CODE/AC2 | ui | 全部 | `CodeFieldUiTest`：结束后显示「Resend code」 |
| REQ-APP-AUTH-VERIFY-CODE/AC3 | unit | 全部 | `RegisterViewModelTest`：倒计时中改成无效邮箱，按钮为「Resend code」且禁用；改回后可点 |
| REQ-APP-AUTH-VERIFY-CODE/AC4 | unit | 全部 | `RegisterViewModelTest`：校验失败时验证码清空，提示等于服务端原因 |
| REQ-APP-AUTH-VERIFY-CODE/AC5 | unit | 全部 | `RegisterViewModelTest`：发送失败时倒计时停止、按钮可点 |
| REQ-APP-AUTH-VERIFY-CODE/AC6 | unit | 全部 | `CodeCountdownTest`：时钟跳过 15 秒后，剩余从 40 变为 25 |
| REQ-APP-AUTH-VERIFY-CODE/AC6 | manual | Android, iOS | 发送验证码，剩 40 秒时切到后台 15 秒再回来；期望：剩余显示 25 秒，误差不超过 1 秒 |
| REQ-APP-AUTH-VERIFY-CODE/AC7 | unit | 全部 | `RegisterViewModelTest`：改成另一个有效邮箱后倒计时继续、验证码保留 |
| REQ-APP-AUTH-SET-PASSWORD/AC1 | unit | 全部 | `AuthValidationTest`：「abc123」长度未通过、字符通过 |
| REQ-APP-AUTH-SET-PASSWORD/AC1 | ui | 全部 | `SetPasswordScreenUiTest`：两条规则的状态与按钮禁用 |
| REQ-APP-AUTH-SET-PASSWORD/AC2 | unit | 全部 | `AuthValidationTest`：「abcd1234」通过；7、8、32、33 位与含空格、非英文字符的边界值 |
| REQ-APP-AUTH-SET-PASSWORD/AC3 | unit | 全部 | `SetPasswordViewModelTest`：注册成功后写入会话并进入完善资料 |
| REQ-APP-AUTH-SET-PASSWORD/AC4 | unit | 全部 | `SetPasswordViewModelTest`：重设成功后会话为空并进入欢迎页 |
| REQ-APP-AUTH-SET-PASSWORD/AC5 | unit | 全部 | `SetPasswordViewModelTest`：失败时留在本页并提示原因 |
| REQ-APP-AUTH-SET-PASSWORD/AC6 | ui | 全部 | `AuthNavigationUiTest`：注册、登录页找回、修改密码页找回三种来源分别返回到各自页面 |
| REQ-APP-AUTH-PROFILE-SETUP/AC1 | unit | 全部 | `ProfileSetupViewModelTest`：用户名与头像等于登录状态的值，不可继续 |
| REQ-APP-AUTH-PROFILE-SETUP/AC2 | unit | 全部 | `ProfileSetupViewModelTest`：刷新后等于第二次返回值 |
| REQ-APP-AUTH-PROFILE-SETUP/AC3 | unit | 全部 | `AuthValidationTest`：2、3、30、31 位的边界值 |
| REQ-APP-AUTH-PROFILE-SETUP/AC3 | ui | 全部 | `ProfileSetupScreenUiTest`：输入「ab」显示长度错误文案 |
| REQ-APP-AUTH-PROFILE-SETUP/AC4 | unit | 全部 | `AuthValidationTest`：含空格与「!」不通过，含「-」「_」通过 |
| REQ-APP-AUTH-PROFILE-SETUP/AC5 | unit | 全部 | `ProfileSetupViewModelTest`：只改名时没有上传请求，更新请求带原头像地址，会话用户名为新值 |
| REQ-APP-AUTH-PROFILE-SETUP/AC6 | unit | 全部 | `ProfileSetupViewModelTest`：先上传后更新，会话头像等于上传返回地址 |
| REQ-APP-AUTH-PROFILE-SETUP/AC6 | manual | 全部 | 在每一端选一张长方形照片，裁剪后点「Continue」，再用同一账号打开 followme；期望：followme 里的头像是裁剪后的正方形图片 |
| REQ-APP-AUTH-PROFILE-SETUP/AC7 | unit | 全部 | `ProfileSetupViewModelTest`：上传失败时没有更新请求，已选内容保留 |
| REQ-APP-AUTH-PROFILE-SETUP/AC8 | unit | 全部 | `ProfileSetupViewModelTest`：跳过时没有更新请求并进入账号信息页 |
| REQ-APP-AUTH-PROFILE-SETUP/AC9 | unit | 全部 | `ProfileSetupViewModelTest`：未改、只改名、只刷新、只选头像四种情况的可点状态 |
| REQ-APP-AUTH-PROFILE-SETUP/AC10 | unit | 全部 | `ProfileSetupViewModelTest`：两个请求分别失败时内容不变并提示原因 |
| REQ-APP-AUTH-RESET-PASSWORD/AC1 | ui | 全部 | `ResetPasswordScreenUiTest`：默认邮箱，文案一致 |
| REQ-APP-AUTH-RESET-PASSWORD/AC2 | unit | 全部 | `ResetPasswordViewModelTest`：切换后输入、验证码、倒计时清空 |
| REQ-APP-AUTH-RESET-PASSWORD/AC2 | ui | 全部 | `ResetPasswordScreenUiTest`：切换后显示手机输入与对应文案 |
| REQ-APP-AUTH-RESET-PASSWORD/AC3 | unit | 全部 | `ResetPasswordViewModelTest`：发出找回用途的验证码请求，没有检查是否存在的请求 |
| REQ-APP-AUTH-RESET-PASSWORD/AC4 | unit | 全部 | `ResetPasswordViewModelTest`：校验通过后带着凭证进入设置密码 |
| REQ-APP-AUTH-RESET-PASSWORD/AC5 | unit | 全部 | `ResetPasswordViewModelTest`：有上次区号用上次的，没有则取接口值 |
| REQ-APP-AUTH-SESSION/AC1 | unit | 全部 | `SessionStoreTest`：写入后用同一存储重建，状态为已登录 |
| REQ-APP-AUTH-SESSION/AC1 | platform | Android, Web | `SecureStoreTest`：写入后重新打开仍能读到 |
| REQ-APP-AUTH-SESSION/AC1 | manual | 全部 | 登录后结束进程（Web 关闭标签页）再打开；期望：直接进入账号信息页。iOS 的钥匙串只靠这一行验证 |
| REQ-APP-AUTH-SESSION/AC2 | unit | 全部 | `SessionManagerTest`：冷启动请求一次登录状态，本地信息等于返回值 |
| REQ-APP-AUTH-SESSION/AC3 | unit | 全部 | `SessionManagerTest`：请求网络失败时仍为已登录 |
| REQ-APP-AUTH-SESSION/AC4 | unit | 全部 | `SessionManagerTest`：401、登录失效码、登录状态返回未登录三种情况都清会话并提示 |
| REQ-APP-AUTH-SESSION/AC4 | ui | 全部 | `AuthNavigationUiTest`：会话失效后显示欢迎页 |
| REQ-APP-AUTH-SESSION/AC5 | unit | 全部 | `SessionManagerTest`：5 个并发失效响应只产生 1 次失效事件 |
| REQ-APP-AUTH-SESSION/AC6 | unit | Android, iOS | `TokenRenewalTest`：启动后首次、距上次 2 小时整，两种情况都换新 token 并落盘 |
| REQ-APP-AUTH-SESSION/AC7 | unit | Android, iOS | `TokenRenewalTest`：本次启动已续期、距上次 1 小时 59 分时保持原 token |
| REQ-APP-AUTH-SESSION/AC8 | unit | 全部 | `TokenRenewalTest`：未登录时响应带 token 不建立会话 |
| REQ-APP-AUTH-SESSION/AC9 | unit | 全部 | `TokenRenewalTest`：登录状态响应体的 token 在 2 小时内也生效 |
| REQ-APP-AUTH-CAPTCHA/AC1 | unit | 全部 | `CaptchaInterceptorTest`：收到人机验证码时发出一次弹出请求 |
| REQ-APP-AUTH-CAPTCHA/AC1 | manual | 全部 | 在测试环境连续错误登录触发风控；期望：弹出滑块验证页 |
| REQ-APP-AUTH-CAPTCHA/AC1 | ui | 全部 | `AuthNavigationUiTest`：登录被要求人机验证时出现滑块页，地址是配置的滑块地址 |
| REQ-APP-AUTH-CAPTCHA/AC2 | unit | 全部 | `CaptchaInterceptorTest`：得到凭证后重发 1 次且带凭证，调用方拿到重发结果 |
| REQ-APP-AUTH-CAPTCHA/AC2 | ui | 全部 | `AuthNavigationUiTest`：网页交回凭证后登录成功，两次登录请求的内容相同，第二次带凭证 |
| REQ-APP-AUTH-CAPTCHA/AC3 | unit | 全部 | `CaptchaInterceptorTest`：关闭后按失败返回，没有重发 |
| REQ-APP-AUTH-CAPTCHA/AC3 | ui | 全部 | `AuthNavigationUiTest`：关闭滑块页后提示请求失败，已填的邮箱还在，没有重发 |
| REQ-APP-AUTH-CAPTCHA/AC4 | unit | 全部 | `CaptchaInterceptorTest`：重发后仍要求验证时不再弹出 |

> 接口一律用假服务端（Ktor MockEngine）测，不访问真实环境；真实联调只在 manual 行，用测试环境与测试账号。
> 加密算法没有对应的验收，单独用公开的 DES 标准测试向量验证，不使用真实密钥。
