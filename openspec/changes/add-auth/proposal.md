## Why

动手之前 KMPApp 打开就是演示首页，没有账号概念，后续需要身份的功能都无法开始。followme 已有在线运行的账号体系，本 change 把它的登录、注册、找回密码、会话和账号管理搬到三端共享的 KMPApp。需求见 `docs/product/auth/login-prd.md` 与 `docs/product/auth/account-prd.md`。

## What Changes

- 应用启动时按本地会话决定进欢迎页还是账号信息页。
- 新增页面：欢迎页、邮箱登录、手机登录、注册方式、邮箱注册、设置密码、完善资料、找回密码、账号信息、修改密码、身份核实、绑定或更换联系方式、注销完成。
- 新增网络层、加密、会话存储与续期、人机验证重试。
- 设计系统新增组件：输入框、验证码输入、顶部导航栏、底部面板、确认框、轻提示、加载遮罩、文字按钮；新增对应图标。
- 接口协议已由 `migrate-contract-to-kotlin` 迁移为 commonMain 的 Kotlin 契约，客户端直接复用并通过 CI 校验。
- 新增依赖：HTTP 客户端、JSON 序列化、ViewModel、图片加载；Android 另加 Google 凭证库。

## Capabilities

### New Capabilities

- `auth`: 欢迎页、登录、注册、验证码、设置密码、完善资料、找回密码、会话与人机验证。
- `account`: 账号信息、退出、修改密码、身份核实、绑定或更换联系方式、注销。

### Modified Capabilities

无。演示首页与计数已由 `remove-counter-welcome-entry` 移除。

## Impact

涉及 `shared` 全部源集、`androidApp`（网络权限、备份规则、Google 配置）、`iosApp`（URL scheme）、`webApp`（本地代理）、`gradle/libs.versions.toml`、`contract/`、`docs/product/auth/`。构建需要本地配置密钥与服务器地址；没有配置时仍能编译和跑测试，但不能连真实后端。
