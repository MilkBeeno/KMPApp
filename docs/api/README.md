# Kotlin 接口契约

接口协议的唯一可执行定义在 [`shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/`](../../shared/src/commonMain/kotlin/com/hlc/kmpapp/contract/)，Android、iOS、Web 的 Ktor 客户端直接复用定义。无需 TypeScript、Prism、Bun 或公司私有包源。

协议取自 followme 现有 Android 源码，尚未经后端确认。原有「待后端确认」「联调时核对」与 PRD 的待确认项继续有效；本迁移不改变网络协议或既有加密互操作实现。

## 定义与维护

| 文件 | 职责 |
| --- | --- |
| `WireModels.kt` | 请求与响应类型、六组 wire 枚举、字段说明与可执行约束 |
| `ContractEndpoints.kt` | 15 个接口的方法、路径、请求/响应序列化器、query、multipart、REQ 和错误码关联；响应外壳 |
| `BusinessCode.kt` | 13 个业务错误码及其原说明；显示原因仍以服务端 message 为准 |
| `WireSchema.kt` | 从模型 descriptor 和 `WireField` 注解读取严格校验规则与字段文档 |
| `ContractReference.kt` | 从上述定义生成完整接口参考文档，不另外手写路径与字段表 |

改接口时先改 Kotlin 契约及兼容测试，再改使用方；禁止在 AuthApi/AccountApi 重新声明路径或 DTO。业务会话与用户资料映射留在 auth 层，不进入 wire 模型。文件上传保留 multipart `file`，不是 JSON 字节数组。原来只为 Prism 提供的空页面/权限和组装脚手架已经移除；地区查询的只读、无登录要求及工具说明保留在 Kotlin 元数据中。

## 严格协议与客户端兼容

- 请求通过契约构造器序列化并校验：验证码恰好 4 位 ASCII 数字、时间戳恰好 13 位数字、随机串至少 8 个字符；六组枚举保持原始大小写。
- optional 不等于 nullable：原协议只允许省略的字段显式标注禁止 null；nullish 字段继续允许 null。原有默认值只用于客户端兼容，`WireField(required = true)` 保留严格协议的必需标记。
- 严格响应校验用于契约验证和联调，并不偷偷替换客户端已有的宽松解码。缺少账号 id 时不覆盖本地会话，数字区号仍可转成字符串；缺少状态字段仍被现有客户端拒绝。忽略未知响应字段的策略保持不变。
- 原契约中 `remember=true`、注册用户名空字符串、当前客户端发送 text 等只是约定，未擅自改成新服务端限制。
- 测试、日志与生成文档不得包含密钥、服务器地址、真实账号或请求字段值。

## 检查与生成文档

```bash
./gradlew :shared:contractTest
```

使用现有 Android/JVM 测试设施运行 Kotlin 契约测试和客户端回归，生成 `shared/build/reports/contract/reference.md`（构建产物，不提交）。该文件包含全部接口、字段、可选/null 标记、枚举、约束、说明、REQ 关联和逐接口错误码。

GitHub CI 的 `android-web` job 显式执行此任务并上传 `KMPApp-contract-reference`。共享契约测试也随 Web 和 iOS 测试运行；三项必需检查名称保持 `spec-check`、`android-web`、`ios-test`，不更改 main 保护或绕过门禁。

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
