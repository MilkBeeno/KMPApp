# 账号与登录 · 账号管理 PRD

**目录**

1. [文档信息](#文档信息)
2. [背景与目标](#背景与目标)
3. [用户场景与故事](#用户场景与故事)
4. [主流程](#主流程)
5. [非目标](#非目标)
6. [详细功能需求](#详细功能需求)
7. [规则与口径](#规则与口径)
8. [待确认 Open Items](#待确认-open-items)
9. [关联文档](#关联文档)
10. [附录](#附录)

---

## 文档信息

| 项目 | 内容 |
| --- | --- |
| 文档版本 | 0.6 |
| 状态 | 开发中 |
| 创建日期 | 2026-12-22 |
| 最后更新 | 2026-12-24 |
| 作者 | hulinchun |
| 评审人 | 待定 |
| 模块 | auth |
| 端 | 三端共享 |
| 页面 | 账号信息、修改密码、身份核实、输入新联系方式、验证新联系方式、注销完成 |
| 原型 | 暂无原型（仅文字需求）；流程与文案以 followme Android 6.5.0 分支的现有页面为准，样式用本项目设计规范 |

---

## 背景与目标

### 业务背景

[登录注册](./login-prd.md)让用户进得来，但进来之后还要能退出、改密码、换绑手机和邮箱，否则换设备或联系方式变更时只能找客服。followme 在「Account Info」和「Setting」里提供这些能力，本需求把其中与账号本身有关的部分搬过来。

### 目标用户

| 用户角色 | 画像描述 | 核心诉求 | 当前痛点 | 使用频率 |
| --- | --- | --- | --- | --- |
| 已登录用户 | 已在本应用登录 followme 账号 | 查看账号、保证账号安全、随时退出 | 登录后没有任何账号入口 | 低 |

---

## 用户场景与故事

### 核心使用场景

- **退出**：账号信息 →「Sign Out」→ 确认 → 欢迎页。
- **换手机号**：账号信息 → 点手机 → 先用现有手机或邮箱核实本人 → 输入新手机号 → 验证 → 账号信息显示新手机号。
- **改密码**：账号信息 → 点密码 → 输入旧密码和两遍新密码 → 保存 → 重新登录。

### 用户故事

| 故事 ID | 角色 | 动作 | 价值 | 优先级 | 验收标准 | 关联 REQ |
| --- | --- | --- | --- | --- | --- | --- |
| US-001 | 已登录用户 | 我希望退出登录 | 以便换账号或在他人设备上保护自己 | P0 | 1. 需确认 2. 退出后回到欢迎页且重启不会自动登录 | REQ-APP-ACCOUNT-LOGOUT |
| US-002 | 已登录用户 | 我希望看到自己的账号信息 | 以便知道登录的是哪个账号、绑了什么 | P0 | 1. 显示用户名、手机、邮箱 2. 未绑定的显示「Add」 | REQ-APP-ACCOUNT-OVERVIEW |
| US-003 | 已登录用户 | 我希望修改密码 | 以便保护账号 | P1 | 1. 校验旧密码 2. 修改后重新登录 | REQ-APP-ACCOUNT-CHANGE-PASSWORD |
| US-004 | 已登录用户 | 我希望绑定或更换手机和邮箱 | 以便用它们登录和找回密码 | P1 | 1. 先核实本人 2. 新联系方式经验证才生效 | REQ-APP-ACCOUNT-VERIFY-IDENTITY、REQ-APP-ACCOUNT-BIND-CONTACT |
| US-005 | 已登录用户 | 我希望能申请注销账号 | 以便不再使用时删除数据 | P2 | 1. 打开注销页 2. 提交后退出登录 | REQ-APP-ACCOUNT-DELETE |

> 优先级判据：P0 = 退不出或不知道登录了谁，账号安全没有保障；P1 = 可以先在 followme 里操作；P2 = 极低频，且可以在 followme 里操作。

---

## 主流程

已登录用户启动后直接进入账号信息页，再进入各项管理。

```mermaid
flowchart TB
  HOME["已登录启动"] --> OVERVIEW["账号信息"]
  OVERVIEW -->|Sign Out| LOGOUT["退出确认"]
  LOGOUT -->|Confirm| WELCOME["欢迎页"]
  OVERVIEW -->|Password| CHANGE["修改密码"]
  CHANGE -->|成功| WELCOME
  CHANGE -->|Forgot Password?| RESET["找回密码"]
  OVERVIEW -->|手机 / 邮箱，已有联系方式| IDENTITY["身份核实"]
  OVERVIEW -->|手机 / 邮箱，没有联系方式| BIND["输入并验证新联系方式"]
  IDENTITY -->|通过| BIND
  BIND -->|成功| OVERVIEW
  OVERVIEW -->|Delete account| DELETE["注销网页"]
  DELETE -->|已提交| DELETED["注销完成"]
  DELETED -->|Close| WELCOME
```

| 路径 | 链路 | 一句话定位 |
| --- | --- | --- |
| **退出** | 账号信息 → 确认 → 欢迎页 | 离开账号（P0） |
| **修改密码** | 账号信息 → 修改密码 → 欢迎页 | 更换密码（P1） |
| **绑定或更换** | 账号信息 → 身份核实 → 新联系方式 → 账号信息 | 更新联系方式（P1） |

**异常支线**：网络失败时停在原页并保留输入；管理过程中会话失效，按[会话保持与失效](./login-prd.md#req-app-auth-session-会话保持与失效)处理。

---

## 非目标

- **不做实名认证**——followme 账号页有这一项，但它是独立的证件上传与审核流程，另立需求。
- **不做第三方账号绑定与解绑**——followme 的绑定列表含多个平台，本应用只接了 Google 登录。
- **不做登录后修改用户名和头像**——followme 有单独的昵称和资料页，属于个人资料功能，另立需求。
- **不做通知、语言、主题、地区、清缓存等设置**——它们是应用设置，不是账号管理。
- **不做语音验证码**——followme 绑定页的语音入口未启用。

---

## 详细功能需求

### REQ-APP-ACCOUNT-OVERVIEW 账号信息

- **功能描述**：主线 **OVERVIEW** 的入口——展示当前账号，并进入各项管理。
- **验收 AC1**：Given 已登录；When 启动应用；Then 进入标题为「Account Info」的页面，用户名、手机、邮箱等于会话里的值，手机显示为「+区号 号码」。
- **验收 AC2**：Given 账号没有绑定手机；When 查看账号信息；Then 手机一项显示「Add」；没有绑定邮箱时邮箱一项同样显示「Add」。
- **验收 AC3**：Given 会话里的信息已被更新；When 停留在账号信息页；Then 页面显示随之变为新值，不需要重新进入。

### REQ-APP-ACCOUNT-LOGOUT 退出登录

- **功能描述**：主线 **LOGOUT** 的一步——确认后退出当前账号。
- **验收 AC1**：Given 在账号信息页；When 点「Sign Out」；Then 弹出确认框「Are you sure to log out of Followme?」，含「Confirm」和「Cancel」；点框外或按系统返回不会关闭它。
- **验收 AC2**：Given 确认框已弹出；When 点「Cancel」；Then 确认框关闭，仍是登录状态。
- **验收 AC3**：Given 确认框已弹出；When 点「Confirm」；Then 通知服务端退出，清掉本地会话，进入欢迎页，按系统返回不会回到登录后的页面。
- **验收 AC4**：Given 确认框已弹出且没有网络；When 点「Confirm」；Then 仍清掉本地会话并进入欢迎页。
- **验收 AC5**：Given 已退出登录；When 重新打开应用；Then 显示欢迎页。

### REQ-APP-ACCOUNT-CHANGE-PASSWORD 修改密码

- **功能描述**：主线 **CHANGE** 的一步——用旧密码换新密码。
- **验收 AC1**：Given 在修改密码页；When 新密码符合[密码规则](./login-prd.md#校验规则)、两次输入相同且旧密码非空；Then「Save」可点；任一条件不满足时禁用。
- **验收 AC2**：Given 已输入新密码；When 确认密码输入了与它不同的内容；Then 确认密码下方立即显示「Passwords do not match.」，改成相同后消失。
- **验收 AC3**：Given 新密码不符合密码规则；When 新密码输入框失去焦点；Then 下方显示错误：少于 8 位为「Password cannot be less than 8 characters」，超过 32 位为「Password must be shorter than 32 characters.」，其余（字符种类不足、含空格或非英文字符）为「Password requires letters, symbols and numbers, at least two of them」；重新输入时错误消失。
- **验收 AC4**：Given 三项都有效；When 点「Save」且服务端返回成功；Then 提示「Password updated successfully」，退出登录，进入欢迎页。
- **验收 AC5**：Given 三项都有效；When 点「Save」且失败；Then 留在本页，已填内容保留；服务端带原因时提示该原因，没有原因或网络失败时提示「Password update failed」。
- **验收 AC6**：Given 在修改密码页；When 点「Forgot Password?」；Then 进入[找回密码](./login-prd.md#req-app-auth-reset-password-找回密码)页，返回时回到修改密码页。

### REQ-APP-ACCOUNT-VERIFY-IDENTITY 身份核实

- **功能描述**：主线 **IDENTITY** 的一步——变更联系方式前，用已绑定的手机或邮箱证明是本人。
- **验收 AC1**：Given 手机和邮箱都没绑定；When 点手机或邮箱；Then 不经过身份核实，直接进入输入新联系方式页。
- **验收 AC2**：Given 手机和邮箱只绑定了一种；When 点手机或邮箱任一项；Then 进入身份核实页，用已绑定的那一种核实，没有切换入口。
- **验收 AC3**：Given 手机和邮箱都已绑定；When 点手机；Then 默认用手机核实，可点「Verify E-mail」换成邮箱；点邮箱时默认用邮箱，可点「Verify phone」换成手机。
- **验收 AC4**：Given 在身份核实页；When 点「Next」；Then 进入验证码页并自动发送一次验证码，发送成功后开始 60 秒倒计时，页面显示收码的手机号或邮箱；发送失败时显示原因和可点的「Resend」。
- **验收 AC5**：Given 在验证码页；When 输入第 4 位验证码；Then 不用点按钮，自动提交校验；通过后进入输入新联系方式页。
- **验收 AC6**：Given 在验证码页；When 服务端判定验证码错误；Then 留在本页，清空验证码，提示服务端返回的原因。

### REQ-APP-ACCOUNT-BIND-CONTACT 绑定或更换联系方式

- **功能描述**：主线 **BIND** 的一步——输入新的手机或邮箱，验证后生效。
- **验收 AC1**：Given 在输入新联系方式页；When 输入的邮箱或手机号无效（按[校验规则](./login-prd.md#校验规则)）；Then「Next」禁用。
- **验收 AC2**：Given 输入了已被使用的手机或邮箱；When 点「Next」；Then 留在本页，显示「The account already exists, please re-enter!」，不发送验证码。
- **验收 AC3**：Given 输入了未被使用的手机或邮箱；When 点「Next」；Then 进入验证码页并自动向新联系方式发送验证码。
- **验收 AC4**：Given 新联系方式的验证码校验通过；When 服务端返回绑定成功；Then 回到账号信息页，对应一项显示新的手机或邮箱。
- **验收 AC5**：Given 新联系方式的验证码校验通过；When 服务端返回绑定失败；Then 留在验证码页，提示服务端返回的原因，账号信息不变。
- **验收 AC6**：Given 检查是否已被使用的请求因网络失败；When 点「Next」；Then 留在本页，提示「Request failed, please try again」，不发送验证码。
- **验收 AC7**：Given 进入输入新手机号页；When 查看区号；Then 等于当前账号手机号的区号；没有绑定手机时按[手机登录](./login-prd.md#req-app-auth-login-phone-手机登录)的规则取默认值。

### REQ-APP-ACCOUNT-DELETE 注销账号

- **功能描述**：主线 **DELETE** 的一步——打开 followme 的注销网页提交申请。
- **验收 AC1**：Given 在账号信息页；When 点「Delete account」；Then 打开 followme 的注销网页，网页识别出当前登录的账号。
- **验收 AC2**（Android / iOS）：Given 注销网页已打开；When 网页通知注销申请已提交；Then 清掉本地会话，显示注销完成页，含「The deletion application had submitted」和 15 天内重新登录可撤销的说明，说明里的日期等于设备时区的提交日加 15 天，格式如「06 Jan 2027」。
- **验收 AC3**：Given 注销网页已打开；When 用户没有提交就返回；Then 回到账号信息页，仍是登录状态。
- **验收 AC4**（Android / iOS）：Given 在注销完成页；When 点「Close」或返回；Then 进入欢迎页，不提示会话过期。

---

## 规则与口径

### 账号信息页

| 字段 | 作用 | 来源 | 展示形式 | 需求 |
| --- | --- | --- | --- | --- |
| Nick Name | 当前账号的用户名 | 会话 | 只读文本 | REQ-APP-ACCOUNT-OVERVIEW |
| Phone | 已绑定手机 | 会话 | 「+区号 号码」或「Add」 | REQ-APP-ACCOUNT-OVERVIEW |
| E-mail | 已绑定邮箱 | 会话 | 邮箱或「Add」 | REQ-APP-ACCOUNT-OVERVIEW |
| Password | 进入修改密码 | — | 入口 | REQ-APP-ACCOUNT-CHANGE-PASSWORD |
| Delete account | 进入注销 | — | 入口 | REQ-APP-ACCOUNT-DELETE |
| Sign Out | 退出 | — | 按钮 | REQ-APP-ACCOUNT-LOGOUT |

### 与 followme 的差异

除下表外，流程与规则和 followme 一致。

| 场景 | followme 现状 | 本应用 | 需求 |
| --- | --- | --- | --- |
| 「Sign Out」的位置 | 在设置页 | 在账号信息页：本应用没有设置页 | REQ-APP-ACCOUNT-LOGOUT |
| 核实本人通过后，从输入新联系方式页返回 | 回到身份核实页 | 回到账号信息页：验证码已经用掉，核实页不再有用 | REQ-APP-ACCOUNT-VERIFY-IDENTITY |
| 验证码页请求没连上 | 没有提示，也没有重试入口 | 提示请求失败，验证码保留，按键盘的完成键可以再提交；绑定这一步没连上时重试不用重新验证 | REQ-APP-ACCOUNT-BIND-CONTACT |
| 手机和邮箱都没绑定时绑定 | 验证码通过后不调用绑定接口，绑定不成功 | 调用绑定接口 | REQ-APP-ACCOUNT-BIND-CONTACT |
| 身份核实与绑定时验证码错误 | 不清空、不提示 | 清空并提示原因 | REQ-APP-ACCOUNT-VERIFY-IDENTITY |
| 新邮箱校验 | 含「@」就能点「Next」 | 按统一的邮箱规则 | REQ-APP-ACCOUNT-BIND-CONTACT |
| 检查是否被使用失败 | 同时提示「账号已存在」和「请求失败」 | 只提示请求失败 | REQ-APP-ACCOUNT-BIND-CONTACT |
| 旧密码为空时修改密码 | 仍可提交 | 「Save」禁用 | REQ-APP-ACCOUNT-CHANGE-PASSWORD |
| 注销完成后 | 同时弹「登录已过期」 | 不弹 | REQ-APP-ACCOUNT-DELETE |

### 文案

| 位置 | 文案 |
| --- | --- |
| 账号信息 | 「Account Info」「Login And Security」「Nick Name」「Phone」「E-mail」「Password」「Delete account」「Sign Out」 |
| 修改密码 | 「Change Password」「Current Password」「Set New Password」「Confirm Password」「Forgot Password?」「Save」 |
| 身份核实 | 「Verify Your Phone」「Verify Your Email」「Verify phone」「Verify E-mail」「Next」 |
| 验证码 | 「Please enter the confirmation code.」；手机「We've sent a text message with your confirmation code to 号码.」；邮箱「We've sent an email with your confirmation code to 邮箱.」；「Resend」 |
| 新联系方式 | 「Add phone number」「Add E-mail address」 |
| 注销完成 | 「The deletion application had submitted」；「After being reviewed, your account will be deleted after 15 days (日期). Before that, you can revoke the deletion by logging in again.」 |

---

## 待确认 Open Items

| ID | 项 | 建议默认值 | 责任人 | 是否阻塞交付 |
| --- | --- | --- | --- | --- |
| `Q-LOGOUT-FAILURE` | followme 有两套退出实现：线上设置页不论接口结果都清本地，较新的页面接口失败就不退出 | 按线上设置页，接口失败也退出 | hulinchun | 不阻塞 |

---

## 关联文档

| 文档 | 它管什么 | 与本册的界 |
| --- | --- | --- |
| [`prd.md`](./prd.md) | 模块总纲 | 本册只写登录后的账号管理 |
| [`login-prd.md`](./login-prd.md) | 登录、注册、找回密码、会话 | 校验规则、提示口径、会话失效以它为准 |
| `shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/` | 接口路径、字段、错误码 | 本册不写接口细节 |
| `openspec/changes/add-auth/` | 设计方案与任务拆分 | 方案以它为准，本册不写实现 |
| [`account-test-plan.md`](./account-test-plan.md) | 每条验收怎么测 | 验收以本册为准，测试计划只引用编号 |

---

## 附录

### 版本记录

| 版本 | 日期 | 变更类型 | 变更摘要 |
| --- | --- | --- | --- |
| 0.6 | 2026-12-24 | 细节级 | 关闭 `Q-DELETE-URL`：注销网页的地址在 followme 站点下发的路由表里（`ssr-setting.accountCancellation`），构建时配置；身份靠请求头和网页索要登录信息时的回话带入，Beta 环境实测可用 |
| 0.5 | 2026-12-24 | 细节级 | 关闭 `Q-OLD-PASSWORD-FIELD`：Beta 环境实测，服务端按字段名的字面含义读取新旧密码，followme Android 是填反了 |
| 0.4 | 2026-12-22 | 细节级 | 「与 followme 的差异」补两行：核实通过后返回的去向、验证码页断网后的重试 |
| 0.3 | 2026-12-22 | 范围级 | 计数演示首页退役，已登录启动与登录成功后直接进入账号信息页 |
| 0.2 | 2026-12-22 | 章节级 | 按评审修订，单列与 followme 的差异；需求方确认逻辑 |
| 0.1 | 2026-12-22 | 范围级 | 初稿：按 followme Android 现有流程梳理退出、修改密码、绑定与注销 |
