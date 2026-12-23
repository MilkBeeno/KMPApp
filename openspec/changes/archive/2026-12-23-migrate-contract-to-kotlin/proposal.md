## Why

协议在 TypeScript/Prism 与 Kotlin 两处维护，字段约束和未使用字段已经漂移；私有包源也使旧契约无法进入公共 CI。用户明确要求用 Kotlin 单一来源、完整保留元数据并通过 PR 在检查后合入 main。

## What Changes

- 在 commonMain/contract 定义模型、六组枚举、13 错误码、15 接口及逐接口元数据。
- Ktor 适配层直接复用请求/响应序列化器、方法、路径和错误码，删除私有 DTO。
- WireField/descriptor 驱动严格校验与文档生成；明确保留原客户端宽松响应容错。
- 删除 contract/ 的 TS/Prism/Bun 配置、依赖、测试和私有包源，Kotlin 测试覆盖原契约三测试。
- Gradle contractTest 与 CI 校验、参考文档 artifact，更新协作和流程说明。

## Capabilities

### New Capabilities
- `api-contract`: Kotlin 可执行协议、客户端复用与 CI。

### Modified Capabilities

无业务流程变更。原登录需求的协议落点说明同步更新，尚未由后端确认的事项保留。

## Impact

shared commonMain/commonTest、Android/JVM 文档测试、Gradle/CI、本地 pre-push、AGENTS、流程与产品文档。保持现有 spec-check/android-web/ios-test 合并门禁，不引入新私有包或修改加密实现。
