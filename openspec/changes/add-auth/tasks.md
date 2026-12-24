每个里程碑一个分支、一个 PR，都从最新的 `origin/main` 建出，做完都要跑 `spec/workflow.md`「什么算完成」的全部检查，并走完测试计划里属于本里程碑的 manual 行。

依赖：M1 → M2 → M3 → M4 → M5 → M6；M7 依赖 M3 和外部配置，可以与 M4–M6 并行；M8 依赖 M5、M7 和后端放行跨域。

## 0. M0 文档冻结（当前）

- [x] 0.1 写 PRD、测试计划、接口契约和本 change。
- [x] 0.2 用户确认逻辑与待确认项，PRD 状态改为「已确认」。
- [ ] 0.3 定下仓库可见性后推送，文档单独提一个 PR。

## 1. M1 组件与依赖（依赖 M0）

- [x] 1.1 加入网络、序列化、ViewModel、图片加载依赖，三端构建通过。
- [x] 1.2 PRD 状态改为「开发中」；（登录 PRD；账号 PRD 在 M3 开工时改）实现 `KmpTextField`（含明文切换、错误文案）、`KmpCodeField`、`KmpTextButton`。
- [x] 1.3 实现 `KmpNavBar`、`KmpBottomSheet`、`KmpDialog`、`KmpToast`、`KmpLoadingOverlay`。
- [x] 1.4 补图标：Google、手机、邮箱、眼睛开合、相机、刷新、关闭、返回。
- [x] 1.5 预览页展示新组件的各种状态，更新设计规范文档；`KmpTextFieldUiTest`、`CodeFieldUiTest`。

## 2. M2 网络、加密与会话（依赖 M1）

- [x] 2.1 `AppConfig` 生成任务，README 写明本地要配哪些项；没有配置时能编译。
- [x] 2.2 `Des` 与两个加密器，标准向量测试与 JVM 对比测试。
- [x] 2.3 `KeyValueStore`、`SecureStore` 三端实现与 `KeyValueStoreTest`；Android 备份排除规则；iOS 重装清理。
- [x] 2.4 `ApiClient`、`ApiResult`、请求头、外壳解析，MockEngine 测试。
- [x] 2.5 `SessionStore`、`SessionManager`：续期、并发失效、冷启动同步，覆盖 REQ-APP-AUTH-SESSION 的 unit 行。
- [x] 2.6 人机验证重试逻辑（先接一个直接返回关闭的宿主），覆盖 REQ-APP-AUTH-CAPTCHA 的 unit 行。
- [x] 2.7 用测试环境与测试账号对契约里的接口做一次冒烟，差异改回契约。（Beta 环境，2026-12-23 至 12-24。契约里的 15 个接口走通了 14 个，Google 登录要等客户端 ID，归 M7 的 7.1。）
  - 2026-12-23，iOS 模拟器：邮箱登录、手机号登录、邮箱注册（含检查是否已注册、发送与校验验证码）、登录状态查询、退出，与契约一致。
  - 2026-12-24，Android 模拟器：生成用户名、上传头像、注册后更新资料、修改密码。查出两处差异并已改回契约：上传头像的响应字段是 `Url`；修改密码的新旧密码字段按字面含义填。
  - 2026-12-24，直接请求接口：按 IP 取默认区号，与契约一致；响应里多出的 `ip`、`serviceArea` 没有登记，客户端忽略。
  - 2026-12-24，需求方手动测试并报告通过：找回并重设密码、绑定手机、更换邮箱。
  - 已知限制：注册后只换头像、不改用户名会失败，等后端修（`Q-AVATAR-ONLY`）。

## 3. M3 欢迎页、邮箱登录与退出（依赖 M2，P0）

- [x] 3.1 `AppNavigator` 与返回栈，三端系统返回；`App` 接收 `AppContainer`。（原定的登录门槛开关随演示首页一起取消，见 design.md「范围变更」。）
- [x] 3.2 `AuthValidation` 的邮箱规则；欢迎页、邮箱登录页（REQ-APP-AUTH-WELCOME、REQ-APP-AUTH-LOGIN-EMAIL）；还没做的入口先隐藏，对应验收（WELCOME/AC2、LOGIN-EMAIL/AC7）在 M4、M5 补齐。
- [x] 3.3 账号信息页（已登录时的启动页）（手机、邮箱先只读）、退出（REQ-APP-ACCOUNT-OVERVIEW、REQ-APP-ACCOUNT-LOGOUT）。
- [x] 3.4 会话失效回欢迎页；`AuthNavigationUiTest` 的登录、退出、失效部分。
- [x] 3.5 P0 验收变异验证；Android 与 iOS 模拟器走一遍登录、重启、退出。（变异验证已做；iOS 模拟器 2026-12-23 已在 Beta 真实后端走通登录、重启保持、退出；Android 模拟器由需求方同日自行测试，报告通过。）
- [x] 3.6 Web 本地开发代理，用来在浏览器里调试接口。

## 4. M4 邮箱注册与完善资料（依赖 M3，P0）

- [x] 4.1 `CodeCountdown`；注册方式页、邮箱注册页（REQ-APP-AUTH-REGISTER-ENTRY、REQ-APP-AUTH-REGISTER-EMAIL、REQ-APP-AUTH-VERIFY-CODE）。
- [x] 4.2 密码规则与设置密码页的注册分支（REQ-APP-AUTH-SET-PASSWORD）。
- [x] 4.3 三端选图、共享裁剪界面、完善资料页（REQ-APP-AUTH-PROFILE-SETUP）。
- [x] 4.4 P0 验收变异验证；用测试邮箱完整注册一次。（变异验证已做；2026-12-23 需求方在模拟器上对真实后端完整注册通过。）
  - VERIFY-CODE/AC6（手工，2026-12-24，Beta 环境）：在邮箱注册页发码后把应用切到后台约 15 秒再回来，倒计时按实际经过的时间减少。iOS 模拟器前后两次截图相隔 17.0 秒，读数从 50 秒变为 33 秒；Android 模拟器相隔 16.3 秒，读数从 55 秒变为 38 秒。两端误差都在 1 秒以内。
  - PROFILE-SETUP/AC6 的手工项（裁剪后到 followme 里核对头像）还没做：要新注册一个账号，两台模拟器上也都没装 followme。
- [x] 4.5 走测试计划里 M4 的 manual 行（2026-12-24，Beta 环境）。需求方同日确认头像不再继续测，按完结处理；没测的部分列在下面。
  - VERIFY-CODE/AC6：Android、iOS 模拟器通过。切到后台约 15 秒再回来，剩余秒数与实际经过的时间一致，误差不到 1 秒。
  - PROFILE-SETUP/AC6：查出上传响应的字段是 `Url` 而不是 `url`，头像一直保存失败，已修复。Android 上同时换头像和用户名已通过，重启后从服务器取回的是裁剪后的图；没测：在 followme 里核对、iOS 修复后重测；Web 要等 M8。
  - 只换头像、不改用户名仍然失败，需求方决定等后端修（`Q-AVATAR-ONLY`）。

## 5. M5 手机登录与找回密码（依赖 M4，P1）

- [x] 5.1 区号数据、搜索、国家 / 地区面板（REQ-APP-AUTH-AREA-PICKER）；数据与 followme 一致，并核对有疑问的区号（如阿尔巴尼亚登记为 335）。（数据照搬未改；有疑问的条目记为 `Q-AREA-CODES`，待后端确认。）
- [x] 5.2 手机登录与默认区号（REQ-APP-AUTH-LOGIN-PHONE）。
- [x] 5.3 找回密码与设置密码页的重设分支（REQ-APP-AUTH-RESET-PASSWORD）。
- [x] 5.4 补齐 `AuthNavigationUiTest`。

## 6. M6 修改密码与联系方式（依赖 M5，P1）

- [x] 6.1 修改密码（REQ-APP-ACCOUNT-CHANGE-PASSWORD），联调确认新旧密码字段。（功能已做。2026-12-24 在 Beta 环境、Android 模拟器联调：followme 的填法把新旧密码放反了，改成与字段名一致后修改成功。需求方随后确认：旧密码登录失败，新密码登录成功。）
- [x] 6.2 `ContactChangePlan`、身份核实、验证码页（REQ-APP-ACCOUNT-VERIFY-IDENTITY）。
- [x] 6.3 输入并绑定新联系方式（REQ-APP-ACCOUNT-BIND-CONTACT）。

## 7. M7 Google、人机验证与注销（依赖 M3，需要客户端 ID 与网页地址）

- [ ] 7.1 Android、iOS 的 Google 授权与登录（REQ-APP-AUTH-LOGIN-GOOGLE）。（登录接口、按钮、取消与失败的处理已做并有测试；两端真正的授权要等客户端 ID，`Q-GOOGLE-CLIENT`。）
- [x] 7.2 Android、iOS 的滑块网页宿主（REQ-APP-AUTH-CAPTCHA）。（Beta 环境，2026-12-24。）
  - 真实滑块页的地址来自站点下发的路由表，已配进本机；宿主补了 iOS 的消息通道、打开网页的请求头和对网页索要登录信息的回话，见 7.3。
  - 滑块验证由需求方手动测试，报告通过。
  - 注册页的协议链接：iOS 模拟器上点「User Agreement」会在系统浏览器里打开。用户协议页的地址要带 `clientType=fmApp` 才显示正文，否则是空白页，已写进 README；隐私政策页不需要。2026-12-24 补看：iOS、Android 模拟器上点「User Agreement」，都在系统浏览器里打开并显示协议正文。
- [x] 7.3 注销网页与完成页（REQ-APP-ACCOUNT-DELETE）。（Beta 环境，2026-12-24。）
  - 真实注销网页的地址来自站点下发的路由表，已配进本机。
  - 联调查出三处问题并修复：打开网页的请求缺 `x-app-info`、`env` 等请求头；没有回答网页索要登录信息的请求（`401004`）；iOS 没有注册真实网页用的消息通道。
  - DELETE/AC1：Android、iOS 模拟器上打开注销网页，网页显示当前账号的头像、用户名、手机和邮箱。
  - DELETE/AC3：Android 模拟器上直接返回，回到账号信息页，账号信息还在。
  - 需求方在 iOS 模拟器上自行走完注销流程，报告注销账号测试完全通过。

## 8. M8 Web 端接通真实后端（依赖 M5、M7，需要后端放行跨域）

- [ ] 8.1 Web 端登录、注册走通。
- [ ] 8.2 按后端给的方案实现 token 续期；补 Web 的 REQ-APP-AUTH-SESSION 验收与测试。
- [ ] 8.3 Web 的 Google 授权、滑块宿主。

## 9. 收尾（全部合入后）

- [ ] 9.1 三端完整回归一遍主流程。
- [ ] 9.2 PRD 状态改为「已发布」，`trace_check.py` 无 error。
- [ ] 9.3 `openspec archive add-auth -y`，spec 并入 `openspec/specs/`。
