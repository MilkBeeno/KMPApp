# 账号与登录 · 登录注册 PRD

**目录**

1. [文档信息](#文档信息)
2. [背景与目标](#背景与目标)
3. [用户场景与故事](#用户场景与故事)
4. [主流程](#主流程)
5. [非目标](#非目标)
6. [详细功能需求](#详细功能需求)
7. [规则与口径](#规则与口径)
8. [非功能需求](#非功能需求)
9. [数据需求](#数据需求)
10. [待确认 Open Items](#待确认-open-items)
11. [关联文档](#关联文档)
12. [附录](#附录)

---

## 文档信息

| 项目 | 内容 |
| --- | --- |
| 文档版本 | 0.9 |
| 状态 | 开发中 |
| 创建日期 | 2026-12-22 |
| 最后更新 | 2026-12-24 |
| 作者 | hulinchun |
| 评审人 | 待定 |
| 模块 | auth |
| 端 | 三端共享 |
| 页面 | 欢迎页、邮箱登录、手机登录、注册方式、邮箱注册、设置密码、完善资料、找回密码、国家 / 地区选择、滑块验证 |
| 原型 | 暂无原型（仅文字需求）；流程与文案以 followme Android 6.5.0 分支的现有页面为准，样式用本项目设计规范 |

---

## 背景与目标

### 业务背景

KMPApp 目前打开就是账号信息页，没有账号概念，后续需要身份的功能都无从做起。followme 已有一套在线上运行的账号体系和接口，本需求把它的登录注册搬到三端共享的 KMPApp：接口、流程、规则、文案与 followme 一致，界面用本项目的设计系统。

### 目标用户

| 用户角色 | 画像描述 | 核心诉求 | 当前痛点 | 使用频率 |
| --- | --- | --- | --- | --- |
| 新用户 | 没有 followme 账号，第一次打开应用 | 用邮箱或 Google 尽快注册进来 | 应用没有注册入口 | 低（一次） |
| 老用户 | 已有 followme 账号，换端或重新登录 | 用原账号登录，之后不用反复登录 | 应用没有登录入口 | 中 |

---

## 用户场景与故事

### 核心使用场景

- **新用户注册**：打开应用 → 欢迎页点「Get Started」→ 选邮箱 → 收验证码 → 设密码 → 填头像和用户名（可跳过）→ 进账号信息页。
- **老用户登录**：打开应用 → 欢迎页点「Sign In」→ 输入邮箱和密码 → 进账号信息页；下次打开直接在账号信息页。
- **忘记密码**：登录页点「Forgot password?」→ 邮箱或手机收验证码 → 设新密码 → 回欢迎页，用新密码登录。

### 用户故事

| 故事 ID | 角色 | 动作 | 价值 | 优先级 | 验收标准 | 关联 REQ |
| --- | --- | --- | --- | --- | --- | --- |
| US-001 | 老用户 | 我希望用邮箱和密码登录 | 以便使用原来的账号 | P0 | 1. 登录成功进账号信息页 2. 失败时看到原因 | REQ-APP-AUTH-WELCOME、REQ-APP-AUTH-LOGIN-EMAIL |
| US-002 | 老用户 | 我希望重启应用后仍是登录状态 | 以便不用反复输密码 | P0 | 1. 冷启动直接进账号信息页 2. 会话失效时回到登录 | REQ-APP-AUTH-SESSION |
| US-003 | 新用户 | 我希望用邮箱注册 | 以便获得账号 | P0 | 1. 验证邮箱 2. 设密码 3. 自动登录 | REQ-APP-AUTH-REGISTER-ENTRY、REQ-APP-AUTH-REGISTER-EMAIL、REQ-APP-AUTH-VERIFY-CODE、REQ-APP-AUTH-SET-PASSWORD |
| US-004 | 老用户 | 我希望用手机号和密码登录 | 以便不用记邮箱 | P1 | 1. 选区号 2. 登录成功进账号信息页 3. 下次默认上次的区号 | REQ-APP-AUTH-LOGIN-PHONE、REQ-APP-AUTH-AREA-PICKER |
| US-005 | 老用户 | 我希望忘记密码时能自己重设 | 以便找回账号 | P1 | 1. 邮箱或手机验证 2. 设新密码 3. 回欢迎页重新登录 | REQ-APP-AUTH-RESET-PASSWORD |
| US-006 | 新用户 | 我希望用 Google 注册或登录 | 以便少填一套密码 | P1 | 1. 授权后进账号信息页 2. 取消授权留在原页 | REQ-APP-AUTH-LOGIN-GOOGLE |
| US-007 | 新用户 | 我希望注册后设置头像和用户名 | 以便别人认出我 | P2 | 1. 可改名、可传头像 2. 可跳过 | REQ-APP-AUTH-PROFILE-SETUP |
| US-008 | 老用户 | 我希望触发风控时能完成滑块验证继续操作 | 以便不被挡在登录外 | P1 | 1. 完成后自动继续 2. 关闭则本次操作失败 | REQ-APP-AUTH-CAPTCHA |

> 优先级判据：P0 = 用户进不了应用或每次都要重登；P1 = 一部分用户换条路仍能进来；P2 = 不影响使用账号。

---

## 主流程

没登录的用户从欢迎页进入，登录、注册或 Google 授权成功后到账号信息页；已登录的用户冷启动直接到账号信息页。

```mermaid
flowchart TB
  START["冷启动"] --> SESSION{"本地有会话?"}
  SESSION -->|有| HOME["账号信息页"]
  SESSION -->|没有| WELCOME["欢迎页"]
  WELCOME -->|Sign In| LOGIN_EMAIL["邮箱登录"]
  WELCOME -->|Get Started| REGISTER_ENTRY["注册方式"]
  REGISTER_ENTRY <-->|Sign in / Sign up| LOGIN_EMAIL
  LOGIN_EMAIL -->|Continue with Phone Number| LOGIN_PHONE["手机登录"]
  LOGIN_PHONE -->|点区号| AREA["国家/地区选择"]
  LOGIN_EMAIL -->|成功| HOME
  LOGIN_PHONE -->|成功| HOME
  LOGIN_EMAIL -->|Google| GOOGLE["Google 授权"]
  REGISTER_ENTRY -->|Google| GOOGLE
  GOOGLE -->|成功| HOME
  REGISTER_ENTRY -->|Email| REGISTER["邮箱注册"]
  REGISTER --> CODE["验证码"]
  CODE -->|注册| PASSWORD["设置密码"]
  PASSWORD -->|注册成功| PROFILE["完善资料"]
  PROFILE --> HOME
  LOGIN_EMAIL -->|Forgot password?| RESET["找回密码"]
  LOGIN_PHONE -->|Forgot password?| RESET
  RESET --> CODE
  CODE -->|找回| PASSWORD
  PASSWORD -->|重设成功| WELCOME
  HOME -->|会话失效| WELCOME
  CAPTCHA["滑块验证"] -.->|任一请求被风控时弹出| CODE
```

| 路径 | 链路 | 一句话定位 |
| --- | --- | --- |
| **邮箱登录** | 欢迎页 → 邮箱登录 → 账号信息页 | 老用户主路径（P0） |
| **邮箱注册** | 欢迎页 → 注册方式 → 邮箱注册 → 设置密码 → 完善资料 → 账号信息页 | 新用户主路径（P0） |
| **找回密码** | 登录页 → 找回密码 → 设置密码 → 欢迎页 | 自助找回（P1） |

**异常支线**：任何请求网络失败都停在原页、保留已填内容并提示[通用失败文案](#文案)；会话失效时清掉本地会话回欢迎页；触发风控时弹滑块验证，通过后自动重发刚才的请求。

---

## 非目标

- **不做手机号注册**——followme 只开放邮箱和 Google 注册，与它一致。
- **不做验证码登录、语音验证码**——followme 现有登录页没有这两个入口。
- **不做注册问卷**——followme 代码里有四步问卷但已停用（直接跳过），不搬停用的功能。
- **不做 Facebook、微信等其它第三方登录**——followme 登录页只展示 Google。
- **不在登录后拉取机构列表、连接聊天**——followme 登录后会做，但它们服务于交易与聊天功能，本应用还没有这些功能。
- **不做多语言**——本应用目前只有英文文案；所有文案进资源文件，以后可加语言。
- **不做客户端登录次数锁定**——频率与次数限制由服务端判定，客户端展示服务端返回的原因。

---

## 详细功能需求

### REQ-APP-AUTH-WELCOME 欢迎页

- **功能描述**：主线 **WELCOME** 的入口——没登录的用户在这里选择登录或注册。
- **验收 AC1**：Given 本地没有会话；When 冷启动应用；Then 显示欢迎页，含标题「Followme Trading Community」、副标题「Over a million real traders worldwide」、「Get Started」和「Sign In」两个按钮。
- **验收 AC2**：Given 在欢迎页；When 点「Get Started」；Then 进入注册方式页。
- **验收 AC3**：Given 在欢迎页；When 点「Sign In」；Then 进入邮箱登录页。

### REQ-APP-AUTH-LOGIN-EMAIL 邮箱登录

- **功能描述**：主线 **LOGIN_EMAIL** 的一步——用邮箱和密码登录。
- **验收 AC1**：Given 邮箱符合[邮箱规则](#校验规则)且密码非空；When 查看「Sign in」；Then 按钮可点；邮箱不符合规则或密码为空时按钮禁用。
- **验收 AC2**：Given 已填邮箱和密码；When 点「Sign in」，登录成功且随后取到登录状态；Then 保存会话并进入账号信息页，按系统返回不会回到登录页。
- **验收 AC3**：Given 已填邮箱和密码；When 点「Sign in」且服务端返回失败；Then 留在本页，提示服务端返回的原因，邮箱和密码保留。
- **验收 AC4**：Given 已填邮箱和密码；When 点「Sign in」且网络请求失败；Then 留在本页，提示「Request failed, please try again」。
- **验收 AC5**：Given 登录请求未返回；When 再次点「Sign in」；Then 不发出第二个登录请求，页面显示加载状态。
- **验收 AC6**：Given 密码以圆点显示；When 点密码框里的眼睛图标；Then 密码以明文显示，再点一次恢复圆点。
- **验收 AC7**：Given 在邮箱登录页；When 分别点「Continue with Phone Number」「Sign up」「Forgot password?」；Then 分别进入手机登录、注册方式、找回密码页。
- **验收 AC8**：Given 登录接口已返回成功；When 随后获取登录状态失败；Then 不建立会话，留在本页，结束加载状态，按[提示口径](#提示口径)提示。Google 登录、手机登录和注册同样处理。
- **验收 AC9**：Given 从任意页面进入邮箱登录页；When 返回；Then 进入欢迎页。

### REQ-APP-AUTH-LOGIN-PHONE 手机登录

- **功能描述**：主线 **LOGIN_PHONE** 的一步——用区号、手机号和密码登录。
- **验收 AC1**：Given 本机曾用手机号登录成功；When 打开手机登录页；Then 区号等于上次登录成功时的区号。
- **验收 AC2**：Given 本机没有手机登录记录；When 打开手机登录页；Then 区号等于地区接口返回的区号；接口失败时区号为空，「Sign in」禁用，用户可手动选择。
- **验收 AC3**：Given 区号、手机号和密码都非空；When 点「Sign in」且服务端返回登录成功；Then 保存会话和本次区号，进入账号信息页。
- **验收 AC4**：Given 已填手机号和密码；When 点「Sign in」且服务端返回失败；Then 留在本页，提示服务端返回的原因，已填内容保留，上次登录区号不变。

### REQ-APP-AUTH-AREA-PICKER 国家与地区选择

- **功能描述**：主线 **AREA** 的一步——从列表选国家 / 地区得到电话区号。
- **验收 AC1**：Given 在手机号输入框；When 点区号；Then 弹出标题为「Select Country/Region」的面板，按首字母 A–Z 分组列出国家名和区号；与当前区号相同的行都是选中样式（如 1 对应美国、加拿大等多行）。
- **验收 AC2**：Given 面板已打开；When 在搜索框输入「sing」；Then 只列出名称、区号或两位国家代码包含该关键字的条目（不区分大小写），含「Singapore」。
- **验收 AC3**：Given 面板已打开；When 搜索「zzzz」；Then 列表为空，显示「No results related to zzzz」。
- **验收 AC4**：Given 面板已打开；When 点「Singapore」；Then 面板关闭，区号变为 65。
- **验收 AC5**：Given 面板已打开；When 点右侧字母索引「S」；Then 列表滚动到 S 组。

### REQ-APP-AUTH-LOGIN-GOOGLE Google 登录与注册

- **功能描述**：主线 **GOOGLE** 的一步——用 Google 授权直接登录，没有账号时由服务端创建。
- **验收 AC1**：Given 在邮箱登录或注册方式页；When 点 Google 按钮并完成授权、服务端返回成功；Then 保存会话并进入账号信息页，不经过完善资料页。
- **验收 AC2**：Given 已打开 Google 授权界面；When 取消授权；Then 回到原页，不显示提示，不发登录请求。
- **验收 AC3**：Given 已完成 Google 授权；When 服务端返回失败；Then 留在原页，提示服务端返回的原因。
- **验收 AC4**：Given 当前构建没有配置 Google 客户端 ID；When 打开邮箱登录或注册方式页；Then 不显示 Google 按钮；注册方式页的「or」分隔线也不显示，邮箱登录页的「or」在还有手机登录入口时保留（它隔开的是密码登录和其他登录方式，与 followme 的布局一致）。

### REQ-APP-AUTH-REGISTER-ENTRY 注册方式

- **功能描述**：主线 **REGISTER_ENTRY** 的一步——选择用邮箱还是 Google 注册，并告知协议。
- **验收 AC1**：Given 在注册方式页；When 点「Sign up with Email」；Then 进入邮箱注册页。
- **验收 AC2**：Given 在注册方式页；When 查看页面底部；Then 显示「By continuing, you agree to our User Agreement and acknowledge that you understand the Privacy Policy.」。
- **验收 AC3**：Given 在注册方式页；When 点「User Agreement」或「Privacy Policy」；Then 打开对应的协议网页，返回后仍在注册方式页。
- **验收 AC4**：Given 在注册方式页；When 点「Sign in」；Then 进入邮箱登录页。
- **验收 AC5**：Given 从任意页面进入注册方式页；When 返回；Then 进入欢迎页。

### REQ-APP-AUTH-REGISTER-EMAIL 邮箱注册

- **功能描述**：主线 **REGISTER** 的一步——证明邮箱属于自己，为设置密码做准备。
- **验收 AC1**：Given 邮箱符合[邮箱规则](#校验规则)且未注册；When 点「Send Code」；Then 向该邮箱发送注册验证码，按钮进入[倒计时](#校验规则)。
- **验收 AC2**：Given 邮箱已注册；When 点「Send Code」；Then 不发送验证码、不进入倒计时，提示「Email has been used, please try another one or log in.」。
- **验收 AC3**：Given 邮箱符合规则且验证码已填满 4 位；When 点「Verify Email」且服务端校验通过；Then 进入设置密码页。
- **验收 AC4**：Given 检查邮箱是否已注册的请求失败；When 点「Send Code」；Then 不发送验证码、不进入倒计时，提示失败原因。

### REQ-APP-AUTH-VERIFY-CODE 验证码

- **功能描述**：主线 **CODE** 的一步——注册、找回密码共用的验证码发送与校验。
- **验收 AC1**：Given 刚点过「Send Code」；When 倒计时未结束；Then 按钮每秒显示剩余秒数（从 60 开始）且不可点。
- **验收 AC2**：Given 倒计时走到 0；When 查看按钮；Then 显示「Resend code」且可点。
- **验收 AC3**：Given 倒计时进行中；When 把邮箱或手机号改成不符合规则的值；Then 倒计时停止，按钮显示「Resend code」且禁用；改回有效值后可点。
- **验收 AC4**：Given 已输入验证码；When 提交后服务端判定验证码错误；Then 留在本页，清空验证码输入框，提示服务端返回的原因。
- **验收 AC5**：Given 已点「Send Code」；When 服务端返回发送失败（含次数超限）；Then 提示服务端返回的原因，倒计时停止，按钮可再次点击。
- **验收 AC6**（Android / iOS）：Given 倒计时剩余 40 秒；When 应用退到后台 15 秒再回来；Then 剩余秒数为 25（误差不超过 1 秒）。
- **验收 AC7**：Given 已发送验证码且倒计时进行中；When 把邮箱或手机号改成另一个有效值；Then 倒计时继续，验证码保留；提交时由服务端判定验证码与新值不匹配。

### REQ-APP-AUTH-SET-PASSWORD 设置密码

- **功能描述**：主线 **PASSWORD** 的一步——注册与找回密码共用的设密码页。
- **验收 AC1**：Given 在设置密码页；When 输入「abc123」；Then 长度规则「Password must be 8-32 characters」显示为未通过，字符规则显示为通过，「Confirm」禁用。
- **验收 AC2**：Given 在设置密码页；When 输入「abcd1234」；Then 两条规则都显示为通过，「Confirm」可点。
- **验收 AC3**：Given 从注册进入且密码符合[密码规则](#校验规则)；When 点「Confirm」且服务端返回注册成功；Then 保存会话并进入完善资料页。
- **验收 AC4**：Given 从找回密码进入且密码符合规则；When 点「Confirm」且服务端返回成功；Then 清掉本地会话并进入欢迎页。
- **验收 AC5**：Given 密码符合规则；When 点「Confirm」且服务端返回失败（含验证凭证过期）；Then 留在本页，提示服务端返回的原因。
- **验收 AC6**：Given 在设置密码页；When 返回；Then 从注册进入的回到注册方式页，从登录页找回密码进入的回到邮箱登录页，从修改密码页进入的回到修改密码页，都不回到验证码页。

### REQ-APP-AUTH-PROFILE-SETUP 完善资料

- **功能描述**：主线 **PROFILE** 的一步——注册成功后设置头像和用户名，可跳过。
- **验收 AC1**：Given 刚注册成功；When 进入完善资料页；Then 用户名和头像等于登录状态返回的值，「Continue」禁用，「Skip」可点。
- **验收 AC2**：Given 在完善资料页；When 点用户名旁的刷新图标；Then 用户名替换为服务端新生成的用户名。
- **验收 AC3**：Given 把用户名改成「ab」；When 查看页面；Then 显示「Username must have between 3 and 30 characters」，「Continue」禁用。
- **验收 AC4**：Given 把用户名改成「bad name!」；When 查看页面；Then 显示「Username can only contain letters, numbers, -, and _.」，「Continue」禁用。
- **验收 AC5**：Given 用户名改成符合[用户名规则](#校验规则)的新值；When 点「Continue」且服务端返回成功；Then 头像保持不变，进入账号信息页，会话里的用户名等于新值。
- **验收 AC6**：Given 选了一张图片并裁成正方形；When 点「Continue」；Then 先上传头像再更新资料，成功后进入账号信息页，会话里的头像等于上传返回的地址。
- **验收 AC7**：Given 已改用户名或头像；When 点「Continue」且上传或更新失败；Then 留在本页，提示失败原因，已选头像和用户名保留。
- **验收 AC8**：Given 在完善资料页；When 点「Skip」或返回；Then 不提交任何修改，进入账号信息页。
- **验收 AC9**：Given 用户名符合规则；When 用户名与初始值不同（含点刷新得到的）或已选头像；Then「Continue」可点；两者都没变时禁用。
- **验收 AC10**：Given 在完善资料页；When 获取登录状态或刷新用户名失败；Then 输入框内容不变，提示失败原因，「Skip」仍可点。

### REQ-APP-AUTH-RESET-PASSWORD 找回密码

- **功能描述**：主线 **RESET** 的一步——用邮箱或手机验证身份后重设密码。
- **验收 AC1**：Given 从登录页点「Forgot password?」；When 进入找回密码页；Then 默认用邮箱验证，说明文案为「Secure your account with email verification」，切换按钮为「Via Phone」。
- **验收 AC2**：Given 用邮箱验证且已填内容；When 点「Via Phone」；Then 换成区号加手机号输入，说明文案为「Secure your account with phone verification」，切换按钮为「Via email」，之前的输入、验证码和倒计时都清空。
- **验收 AC3**：Given 邮箱或手机号有效；When 点「Send Code」；Then 发送找回密码验证码并进入倒计时，不检查账号是否存在。
- **验收 AC4**：Given 账号有效且验证码已填满 4 位；When 点「Continue」且服务端校验通过；Then 进入设置密码页。
- **验收 AC5**：Given 切换到手机验证；When 查看区号；Then 默认区号的取值规则与[手机登录](#req-app-auth-login-phone-手机登录)相同。

### REQ-APP-AUTH-SESSION 会话保持与失效

- **功能描述**：主线 **SESSION** 的一步——决定冷启动去哪，并保持登录状态有效。
- **验收 AC1**：Given 已登录；When 结束应用进程（Web 为关闭标签页）后重新打开；Then 直接进入账号信息页，不出现欢迎页。
- **验收 AC2**：Given 已登录且冷启动；When 应用进入账号信息页；Then 在后台请求一次最新登录状态，成功后本地用户信息等于返回值。
- **验收 AC3**：Given 已登录且冷启动；When 最新登录状态的请求因网络失败；Then 仍停在账号信息页，保留登录状态。
- **验收 AC4**：Given 已登录；When 任一请求返回 HTTP 401 或登录失效码，或登录状态接口返回未登录；Then 清掉本地会话，回到欢迎页，提示「Login expired, please login again」。
- **验收 AC5**：Given 已登录；When 多个并发请求同时返回登录失效；Then 只清一次会话、只提示一次。
- **验收 AC6**（Android / iOS）：Given 已登录，且本次启动后还没续期过或距上次续期不少于 2 小时；When 响应头带来新的 token；Then 之后的请求使用新 token，冷启动后仍使用新 token。
- **验收 AC7**（Android / iOS）：Given 已登录，且本次启动后续期过、距上次不足 2 小时；When 响应头带来新的 token；Then 继续使用原 token。
- **验收 AC8**：Given 没有登录；When 登录、Google 登录、注册以外的响应带来 token；Then 不建立会话，冷启动仍显示欢迎页。
- **验收 AC9**：Given 已登录；When 登录状态接口的响应体带有 token；Then 之后的请求使用这个 token，不受 2 小时限制。

### REQ-APP-AUTH-CAPTCHA 滑块验证

- **功能描述**：主线 **CAPTCHA** 的一步——请求被服务端要求人机验证时，由用户完成滑块后继续。
- **验收 AC1**：Given 任一请求已发出；When 服务端要求人机验证；Then 弹出滑块验证页。
- **验收 AC2**：Given 滑块验证页已弹出；When 用户完成滑块；Then 页面关闭，刚才的请求带着验证凭证自动重发一次，用户不用重新填写。
- **验收 AC3**：Given 滑块验证页已弹出；When 用户关闭它；Then 本次操作按失败处理，提示「Request failed, please try again」，已填内容保留。
- **验收 AC4**：Given 重发的请求再次要求人机验证；When 收到响应；Then 不再自动弹出，按失败处理。

---

## 规则与口径

### 校验规则

| 对象 | 规则 | 需求 |
| --- | --- | --- |
| 邮箱 | 匹配 `^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`；首尾有空格也算无效 | REQ-APP-AUTH-LOGIN-EMAIL、REQ-APP-AUTH-REGISTER-EMAIL |
| 手机号 | 区号与号码都非空即有效，号码格式由服务端判定 | REQ-APP-AUTH-LOGIN-PHONE、REQ-APP-AUTH-RESET-PASSWORD |
| 密码（登录时） | 非空，最多输入 32 位 | REQ-APP-AUTH-LOGIN-EMAIL |
| 密码（设置时）· 长度 | 去掉首尾空格后 8–32 位 | REQ-APP-AUTH-SET-PASSWORD |
| 密码（设置时）· 字符 | 每个字符都是 ASCII 33–126（不含空格与非英文字符），且数字、字母、符号三类里至少两类；大小写算同一类 | REQ-APP-AUTH-SET-PASSWORD |
| 验证码 | 固定 4 位，最多输入 4 位，填满才能提交；倒计时 60 秒，按真实时间计算 | REQ-APP-AUTH-VERIFY-CODE |
| 用户名 | 3–30 位，只含字母、数字、`-`、`_` | REQ-APP-AUTH-PROFILE-SETUP |

> 密码字符规则按 followme 代码的实际判定写。它的界面文案说「四类里至少两类」（大小写分开算），与判定不一致：「Abcdefgh」按文案通过、按代码不通过。处理方式见 `Q-PASSWORD-COPY`。

### 提示口径

| 情形 | 提示 |
| --- | --- |
| 服务端返回失败且带原因 | 显示响应里的原因；followme 的错误码文案表见 `Q-ERROR-TEXT` |
| 服务端返回失败但没有原因、网络失败、超时 | 「Request failed, please try again」 |
| 会话失效 | 「Login expired, please login again」 |

### 与 followme 的差异

除下表外，流程与规则和 followme 一致。表里的 followme 做法都是源码现状，本应用改掉它们是因为会让用户卡住或看不到结果。

| 场景 | followme 现状 | 本应用 | 需求 |
| --- | --- | --- | --- |
| 登录后获取登录状态失败 | 加载框不消失，也没有提示 | 结束加载并提示 | REQ-APP-AUTH-LOGIN-EMAIL |
| 发送验证码失败 | 倒计时继续走完 60 秒 | 倒计时停止，可立即重发 | REQ-APP-AUTH-VERIFY-CODE |
| 应用退到后台 | 倒计时按系统计时器走 | 按真实时间计算 | REQ-APP-AUTH-VERIFY-CODE |
| 用户名含非法字符，或过短但已选头像 | 显示错误但「Continue」仍可点 | 「Continue」禁用 | REQ-APP-AUTH-PROFILE-SETUP |
| 滑块验证完成后 | 重发请求的结果被丢弃，页面不继续 | 用重发结果继续原操作，最多重发一次 | REQ-APP-AUTH-CAPTCHA |
| 密码遮挡符号 | `*` | 圆点，沿用三端系统习惯 | REQ-APP-AUTH-LOGIN-EMAIL |
| 注册接口成功，但随后没能登录（如刚好断网） | 加载框不消失 | 提示「Account created. Please sign in.」并进入邮箱登录页；账号已建好，留在原页重试只会报邮箱已存在 | REQ-APP-AUTH-SET-PASSWORD |
| 提示出现的位置 | 屏幕中间 | 屏幕底部、键盘上方，不挡正在填的输入框 | REQ-APP-AUTH-LOGIN-EMAIL |

### 枚举

| 枚举 | 取值 | 含义 |
| --- | --- | --- |
| VerifyPurpose | `Register` / `ResetPassword` / `VerifyIdentity` / `BindContact` / `ChangeContact` | 验证码用途：注册、找回密码、核实本人、新增联系方式、更换联系方式 |
| ContactType | `Email` / `Phone` | 联系方式类型 |
| SessionState | `SignedOut` / `SignedIn` | 会话状态 |

### 文案

| 位置 | 文案 |
| --- | --- |
| 欢迎页特性 | 「Copy Trading」「Connect with 1M+ Real Traders」「Integrated with 4,300+ Brokers」 |
| 邮箱登录 | 标题与按钮「Sign in」；「or」；「Continue with Google」；「Continue with Phone Number」；「Don't have an account?」「Sign up」；「Forgot password?」 |
| 手机登录 | 标题「Log in with your phone number」；占位「Phone Number」 |
| 注册方式 | 标题「Start for free. Be part of a community of over 1,000,000 traders.」；说明「Connect, share, and improve with real trading insights」；「Sign up with Email」「Sign up with Google」；「Already have an account?」「Sign in」 |
| 邮箱注册 | 标题「Verify Email Address」；说明「Send the code, check your inbox, and enter it to complete verification」；占位「Email」「Verification Code」；「Send Code」「Resend code」；「Verify Email」 |
| 设置密码 | 标题「Set Password」；说明「Create a secure password to protect your account.」；「Password must be 8-32 characters」；「Password must contain characters from two of the following four categories: Uppercase A-Z, Lowercase a-z ,Digits 0-9, Special characters (~, !, $, #, %, etc.)」；「Confirm」 |
| 完善资料 | 标题「Welcome to Followme」；说明「Set up your profile with a display name and avatar to start connecting with millions of real traders worldwide.」；「Continue」「Skip」 |
| 找回密码 | 标题「Reset Password」；「Continue」 |
| 注册后需登录 | 「Account created. Please sign in.」 |
| 通用失败 | 「Request failed, please try again」 |

---

## 非功能需求

| # | 类别 | 约束 / 阈值 | 测量方式 | 违反后果 |
| --- | --- | --- | --- | --- |
| NFR-001 | 安全 | 密码离开设备前加密（算法按契约），日志、崩溃信息和界面状态保存里不出现密码、验证码和 token | 代码审查 | 账号泄露 |
| NFR-002 | 安全 | 加密密钥、服务器地址、Google 客户端 ID 在构建时注入，仓库里没有它们的值 | 代码审查、仓库全文搜索 | 公开仓库泄露公司凭据 |
| NFR-003 | 安全 | token 在 iOS 存钥匙串，在 Android 存应用私有存储且不进系统备份，在 Web 存浏览器本地存储 | 代码审查 | token 被带到别的设备 |
| NFR-004 | 兼容性 | Android 7.0 及以上、当前项目的 iOS 最低版本、支持 Wasm GC 的浏览器 | 三端 CI 与手动验证 | 部分用户打不开 |
| NFR-005 | 无障碍 | 所有图标按钮有可读标签，输入框错误能被读屏读到，触摸目标不小于 48dp | 界面测试、代码审查 | 读屏用户无法登录 |
| NFR-006 | 布局 | 手机竖屏弹出键盘时，主按钮和当前输入框可滚动到可见区；宽屏时表单宽度不超过 480dp | 手动验证 | 看不到按钮，无法提交 |

---

## 数据需求

**数据模型（概念级）**：会话包含 token、用户 ID、用户名、头像、手机（含区号）、邮箱和上次续期时间；设备标识是首次启动生成的随机值，与账号无关。

**数据与实时性**：

| 项 | 口径 |
| --- | --- |
| 会话 | 本地存储；登录、注册、冷启动、资料或联系方式变更后刷新；重启后保留；退出、失效、重设密码后删除 |
| 上次手机登录的区号 | 本地存储；手机登录成功时更新；退出后保留 |
| 设备标识 | 本地存储；首次启动生成；退出后保留 |
| 国家 / 地区列表 | 随应用打包，与 followme 的列表一致 |
| 表单输入 | 内存状态；旋转屏幕后保留（密码与验证码也保留在内存，不写入磁盘）；进程结束后丢弃 |

---

## 待确认 Open Items

| ID | 项 | 建议默认值 | 责任人 | 是否阻塞交付 |
| --- | --- | --- | --- | --- |
| `Q-WEB-ACCESS` | 浏览器跨域请求与 token 续期都需要后端配合；测试环境的预检请求返回 405，生产环境没有跨域头；浏览器读不到登录、注册响应里的 Cookie | 后端对 Web 域名放行跨域，并确认登录响应体必带 token、注册响应与续期怎样把 token 给到 Web；放行前 Web 用本地代理开发 | 后端 | 阻塞 Web 端上线，不阻塞 Android / iOS |
| `Q-GOOGLE-CLIENT` | 三端的 Google 客户端 ID，且后端要接受它们签发的凭证 | 先做其余功能；没配置时隐藏 Google 按钮 | hulinchun、后端 | 阻塞 Google 登录 |
| `Q-CLIENT-ID-VALUES` | iOS 与 Web 在接口里的平台、来源标识取什么值 | iOS 用 followme iOS 端的值；Web 用 followme 网页端的值。目前按 followme Android 源码的注释暂定：注册来源 iOS 为 3（移动端）、Web 为 0（官网），发码来源 iOS 为 `iosapp`、Web 为 `main`，登录平台 iOS 为 `ios`、Web 为 `web` | 后端 | 阻塞 iOS / Web 联调 |
| `Q-H5-URL` | 滑块验证页与两个协议页的地址由 followme 的配置下发，本应用没有这份配置。2026-12-24 查明：站点的 `/app.json` 就是这份路由表，三个页面分别是 `ssr-ca-hub.slideCaptcha`、`ssr-ca-hub.hybrid.help.userProtocol`、`ssr-setting.privacyPolicyDetailPage`；用户协议页要带 `clientType=fmApp` 才显示正文 | 构建时按路由表配置固定地址。站点改版后地址可能变，届时改配置；要不要改成启动时拉取路由表，后续再定 | hulinchun | 不阻塞 |
| `Q-CAPTCHA-WEB` | 滑块页在 Web 端怎么把验证凭证交回来 | 用内嵌页面加消息通信，需要滑块页配合 | 后端、前端 | 阻塞 Web 端滑块验证 |
| `Q-AREA-CODES` | 国家 / 地区列表照搬 followme，其中 Albania 登记为 335（国际通用 355）、Kazakhstan 为 327（通用 7）、Bermuda 为 441（通用 1441）；不清楚服务端是否就按这些值识别 | 先与 followme 保持一致；后端确认是笔误后再改成通用值 | 后端 | 不阻塞；这三个地区的手机号可能收不到验证码 |
| `Q-ERROR-TEXT` | followme 先按错误码查一张从服务端下载的文案表，查不到才用响应里的原因 | 直接用响应里的原因；联调时发现原因不可读再接文案表 | hulinchun、后端 | 不阻塞 |
| `Q-PASSWORD-COPY` | 密码字符规则的文案与实际判定不一致 | 判定保持三类里至少两类，文案照搬 followme | hulinchun | 不阻塞 |
| `Q-AVATAR-ONLY` | 完善资料的更新接口必须带一个没被占用的用户名：带账号当前的用户名回「Nickname Already Exists」，传空字符串回「Invalid Parameter」（2026-12-24 在 Beta 环境实测），所以只换头像、不改用户名时保存失败，REQ-APP-AUTH-PROFILE-SETUP/AC6 只在同时改名时成立 | 由后端修：查重时排除账号自己（需求方 2026-12-24 决定），客户端不改；修好前只换头像会提示服务端的原因并留在本页 | 后端 | 阻塞「只换头像」 |
| `Q-BRAND` | 是否沿用 Followme 的名称、标识与宣传数字 | 沿用文案，标识用文字代替，等设计提供图形 | hulinchun | 不阻塞 |

---

## 关联文档

| 文档 | 它管什么 | 与本册的界 |
| --- | --- | --- |
| [`prd.md`](./prd.md) | 模块总纲 | 本册只写未登录的页面与会话 |
| [`account-prd.md`](./account-prd.md) | 登录后的账号管理 | 校验规则与提示口径以本册为准 |
| `shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/` | 接口路径、字段、错误码 | 本册不写接口细节 |
| `openspec/changes/add-auth/` | 本需求的设计方案与任务拆分 | 方案以它为准，本册不写实现 |
| [`login-test-plan.md`](./login-test-plan.md) | 每条验收怎么测 | 验收以本册为准，测试计划只引用编号 |
| [设计规范](../../design-system/README.md) | 组件样式与 token | 本册不规定样式 |

---

## 附录

### 版本记录

| 版本 | 日期 | 变更类型 | 变更摘要 |
| --- | --- | --- | --- |
| 0.9 | 2026-12-24 | 细节级 | 关闭 `Q-REPO-VISIBILITY`：需求方 2026-12-22 决定仓库保持公开，接口路径和字段名可以公开；密钥、服务器地址、token、客户端 ID 不进仓库 |
| 0.8 | 2026-12-24 | 细节级 | 更新 `Q-H5-URL`：网页地址的来源已查明，不再依赖后端提供；用户协议页需要 `clientType=fmApp` 参数 |
| 0.7 | 2026-12-24 | 细节级 | 新增待确认项 `Q-AVATAR-ONLY`：真实后端不接受只换头像的更新 |
| 0.6 | 2026-12-23 | 细节级 | REQ-APP-AUTH-LOGIN-GOOGLE/AC4：邮箱登录页的「or」在有手机登录入口时保留，与 followme 布局一致 |
| 0.5 | 2026-12-22 | 细节级 | 新增待确认项 `Q-AREA-CODES`：国家 / 地区列表里与国际通用不符的区号 |
| 0.4 | 2026-12-22 | 章节级 | 补充两条与 followme 的差异：注册成功但没登录上时的去向、提示显示的位置；新增对应文案 |
| 0.3 | 2026-12-22 | 范围级 | 计数演示首页退役，已登录启动与登录成功后直接进入账号信息页 |
| 0.2 | 2026-12-22 | 章节级 | 按评审修订，单列与 followme 的差异；需求方确认逻辑 |
| 0.1 | 2026-12-22 | 范围级 | 初稿：按 followme Android 现有流程梳理登录、注册、找回密码与会话 |
