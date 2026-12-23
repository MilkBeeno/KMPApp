# 接口契约

用 Prism 声明 KMPApp 调用的后端接口：路径、请求与响应字段、错误码。接口是 followme 现有的，这里只登记本应用用到的部分。需求见 [`docs/product/auth/`](../docs/product/auth/prd.md)。

字段名、类型和路径取自 followme Android 源码，没有经过后端确认。标了「待后端确认」或「联调时核对」的地方，对应 PRD 的待确认项。

## 目录

```text
contract/
├── src/apps/client/
│   ├── dict/     字段、实体、枚举、错误码（auth 登录注册，account 账号）
│   ├── apis/     接口：方法、路径、请求体、响应、可能的错误码
│   ├── tools/    Prism 要求至少登记一个 Tool，这里放默认区号查询
│   └── app.ts    组装入口
└── tests/        契约测试
```

Kotlin 代码不依赖这个包：Prism 目前只服务 TypeScript。客户端的请求与响应类型按契约手写，改接口时先改契约再改 Kotlin。

## 接口清单

| 接口 | 方法与路径 | 需求 |
| --- | --- | --- |
| 密码登录 | `POST /api/next/c/user/auth/loginByPassword` | REQ-APP-AUTH-LOGIN-EMAIL、REQ-APP-AUTH-LOGIN-PHONE |
| Google 登录 | `POST /api/next/c/user/third/appThirdLogin` | REQ-APP-AUTH-LOGIN-GOOGLE |
| 检查是否已注册 | `POST /api/next/c/user/v2/user/exist` | REQ-APP-AUTH-REGISTER-EMAIL、REQ-APP-ACCOUNT-BIND-CONTACT |
| 发送验证码 | `POST /api/next/c/auth/action/code?m=<收码目标>` | REQ-APP-AUTH-VERIFY-CODE |
| 校验验证码 | `POST /api/next/c/auth/action/code/verify?m=<收码目标>` | REQ-APP-AUTH-VERIFY-CODE |
| 邮箱注册 | `POST /api/next/c/user/v2/auth/register/email` | REQ-APP-AUTH-SET-PASSWORD |
| 重设密码 | `POST /api/next/c/user/user/passwordNew` | REQ-APP-AUTH-SET-PASSWORD |
| 按 IP 查地区 | `GET /api/next/c/aggregate/region/getRegionInfo` | REQ-APP-AUTH-LOGIN-PHONE |
| 登录状态 | `GET /api/next/c/user/auth/signinStatusV1` | REQ-APP-AUTH-SESSION |
| 生成用户名 | `GET /api/next/c/user/v2/user/create/nickname` | REQ-APP-AUTH-PROFILE-SETUP |
| 更新资料 | `POST /api/next/c/user/user/updateUserAfterRegister` | REQ-APP-AUTH-PROFILE-SETUP |
| 上传头像 | `POST /api/next/c/filegateway/uploadAvatar` | REQ-APP-AUTH-PROFILE-SETUP |
| 修改密码 | `POST /api/next/c/user/user/passwordUpdateByOld` | REQ-APP-ACCOUNT-CHANGE-PASSWORD |
| 绑定或更换联系方式 | `POST /api/next/c/user/v2/auth/concat/bind` | REQ-APP-ACCOUNT-BIND-CONTACT |
| 退出 | `POST /api/next/c/user/auth/logout` | REQ-APP-ACCOUNT-LOGOUT |

## 公共约定

**响应外壳**：`{ "code": 0, "message": "", "data": … }`。`code` 为 0 表示成功；其它值为失败，`message` 是给用户看的原因。

**请求头**：

| 请求头 | 值 |
| --- | --- |
| `Authorization` | `Bearer <token>`，未登录时不带 |
| `Cookie` | `USER_TOKEN=<token>`；浏览器不允许脚本设置，Web 端由浏览器自己带 |
| `x-app-info` | `<版本>;<终端>;<设备标识>;<机型>;<系统版本>;<渠道>`，终端 1 为 iOS、3 为 Android，Web 待后端确认；版本必须是整数，由版本号去掉点号再补一个 0 得到（`1.0.0` 为 `1000`），带点号时登录接口返回「Server Error」 |
| `lang` | `en-US` |
| `serviceArea` | 登录状态返回的 `userServiceArea` |
| `x-sdk-info` | followme 用来带统计与推送标识；本应用没有这些 SDK，三段都填设备标识，联调时核对 |
| `env` | 测试环境固定 `beta`，生产环境不带 |
| `x-tianyu-ticket` | 滑块验证通过后重发请求时带上 |

**加密**：

- 密码：DES/CBC/PKCS5Padding，密钥和 IV 都是固定的 8 字节，结果做 Base64。
- 发送验证码的 `z`：同样的算法，密钥与密码的不同，IV 为 `v` 的前 8 个字符，每次请求随机生成（followme 是每次启动生成一次）。
- 密钥和密码的 IV 在构建时从不进仓库的本地配置注入。**不要把密钥、服务器地址或真实账号写进本目录。**
- DES 强度很低，且随客户端分发的密钥可以被提取，所以它不能当作安全边界，传输安全靠 HTTPS。

**token**：登录成功后由响应头 `Set-Cookie` 的 `USER_TOKEN` 下发，登录状态接口的响应体里也有一份。没有单独的刷新接口：已登录时，任一响应的 `Set-Cookie` 带来新值就换用，应用运行期间 2 小时内最多换一次，重启后重新计时；登录状态响应体里的 token 不受此限制。浏览器脚本读不到 `Set-Cookie`，Web 端的取法见 PRD 待确认项 `Q-WEB-ACCESS`。

**会话失效**：HTTP 401 或 `code` 为 2010013。

**人机验证**：`code` 为 2000024 时弹滑块，拿到凭证后带 `x-tianyu-ticket` 重发原请求。

## 检查与生成文档

`@prism` 的包源需要公司账号登录，所以 GitHub CI 不检查本目录，改动后在本机运行：

```bash
bun install
```

```bash
bun run lint
```

```bash
bun run test
```

```bash
bun run build
```

`build` 把可浏览的接口文档生成到 `dist/docs/`（不提交）。
