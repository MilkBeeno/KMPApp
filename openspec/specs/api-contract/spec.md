# api-contract Specification

## Purpose

统一声明 KMPApp 调用的后端接口协议，让 Android、iOS、Web 客户端、严格 wire 校验和协议参考文档共享同一份 Kotlin 定义。保留原有字段、约束、错误码、说明与客户端响应兼容行为，并通过 Gradle 和 CI 验证，避免再次维护独立的 TypeScript 契约。

## Requirements
### Requirement: Kotlin wire contract completeness
The shared Kotlin contract SHALL preserve the original fifteen endpoint definitions, wire fields and constraints, six enum domains, thirteen business codes, endpoint code associations, descriptions and unresolved backend notes.
承接 REQ-APP-CONTRACT-KOTLIN。

#### Scenario: Check wire compatibility
- **WHEN** Kotlin contract tests compare the migrated declarations with the original wire samples
- **THEN** methods, paths, fields, four-digit codes, thirteen-digit timestamps, minimum nonce length, enum values and optional/nullish semantics match the recorded contract

#### Scenario: Generate field reference
- **WHEN** the reference is rendered from actual serializers and metadata
- **THEN** previously unused fields, code explanations and pending backend confirmation notes remain present

### Requirement: Client reuse of contract definitions
The Ktor client SHALL use shared Kotlin endpoint and serialization definitions instead of maintaining private copies, while preserving established response compatibility.
承接 REQ-APP-CONTRACT-REUSE。

#### Scenario: Build a request
- **WHEN** the client constructs a declared endpoint request
- **THEN** its method, path, body and query derive from the shared definition and invalid constrained input is rejected before transport

#### Scenario: Decode compatible replies
- **WHEN** backend replies contain missing session fields, numeric dial codes or region envelope data
- **THEN** existing session compatibility is preserved and the shared response retains the registered region fields

### Requirement: Contract verification in CI
The repository SHALL validate Kotlin contracts and generate reference documentation with Gradle in existing CI, without TypeScript or Prism dependencies.
承接 REQ-APP-CONTRACT-CI。

#### Scenario: Run contract verification
- **WHEN** contractTest runs in android-web
- **THEN** protocol and client regression tests run and a reference artifact is generated and uploaded

#### Scenario: Inspect repository structure
- **WHEN** verification scans migrated sources
- **THEN** legacy TS source, dependency configuration and adapter DTO/path copies are absent
