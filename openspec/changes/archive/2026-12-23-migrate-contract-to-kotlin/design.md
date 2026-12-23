## Context

旧 TS 定义 15 个接口、约束与错误码，Kotlin 适配器另有 DTO 与 path 字面量。TS 严格定义与 Kotlin 响应兼容存在差异，如 id 缺省、数字区号字符串兼容。

## Decisions

- 使用 shared/commonMain/contract 内部包，无需新模块或跨平台反射；客户端直接导入类型。
- 复用 kotlinx.serialization 的 descriptor 和 @SerialInfo WireField：字段元数据、pattern/minLength、严格必需/null 规则与实际模型一起维护；枚举由序列化名派生。
- 严格 JSON 验证按原 TS optional/nullish、safe integer、六组值域与字段约束执行。客户端已有默认值保留，必要时 required 标注声明严格协议必需。
- 请求在编码时严格校验。客户端响应沿用 ApiJson 的未知字段与数字字符串兼容，不用 strict 验证偷偷改变会话处理；独立测试覆盖两种策略。
- 通用方法/路径/序列化器由 ContractEndpoint 参数化绑定，query 与 multipart 显式声明，avatar 不伪装成 JSON。领域 UserProfile 映射留在 auth 层。
- 原注册等不读取的响应仍由客户端忽略，但文档和严格校验保留 null 的声明。
- 文档由同一份定义渲染；Android/JVM 测试写到 build/reports/contract/reference.md，Gradle contractTest 复用现有测试设施。CI 显式执行并上传，不更改必需 job 名。

## Risks and Mitigations

- 强制旧 TS 响应缺字段策略会破坏会话：保留容错模型与现有 SessionManagerTest。
- Kotlin Long 比原 JSON safe integer 范围宽：严格校验保持 ±(2^53-1)。
- 原 optional 不等于 nullable：用 WireField 的 Forbidden 明确编码文档与校验，不丢弃兼容策略。
- 测试假时钟曾为 10 位数，不满足旧协议 13 位时间戳：改为真实形状的固定 13 位假时间，同步期望，未放宽协议。
- 原数据未由后端确认：说明及 Q-CLIENT-ID-VALUES、Q-OLD-PASSWORD-FIELD 继续存在。

## Validation

原 15 路由与错误码 golden、字段边界与所有枚举、响应附加字段、原三测试等价覆盖、全客户端回归、三端共享测试与 Android/Web 构建、CI artifact；P0 变异验证后恢复源码。由两个独立视角对原 TS 与迁移 diff 复核。
