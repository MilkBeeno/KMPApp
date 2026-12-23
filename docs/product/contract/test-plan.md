# Kotlin 协议迁移 测试计划

对应 PRD：[prd.md](prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-CONTRACT-KOTLIN/AC1 | unit | 全部 | ContractTest：原 15 个方法路径及 metadata |
| REQ-APP-CONTRACT-KOTLIN/AC2 | unit | 全部 | ContractTest：字符串约束、六组枚举、缺省与 null |
| REQ-APP-CONTRACT-KOTLIN/AC3 | unit | 全部 | ContractTest：13 错误码、说明与逐接口关联 |
| REQ-APP-CONTRACT-KOTLIN/AC4 | unit | 全部 | ContractTest：所有补回字段与文档说明 |
| REQ-APP-CONTRACT-REUSE/AC1 | unit | 全部 | ContractTest：实际请求 builder 编码与失败路径 |
| REQ-APP-CONTRACT-REUSE/AC2 | unit | 全部 | ContractTest：地区接口外壳解包 |
| REQ-APP-CONTRACT-REUSE/AC3 | unit | 全部 | SessionManagerTest：既有会话缺字段与数字区号兼容 |
| REQ-APP-CONTRACT-CI/AC1 | platform | Android | ContractReferenceTest：Gradle 测试生成参考文档，CI 上传；人工检查 artifact |
| REQ-APP-CONTRACT-CI/AC2 | platform | Android | ContractReferenceTest：旧依赖移除、无适配层重复 schema/path、CI 接线 |

## 验证记录

已对七项 P0 验收逐项变异：错路径、验证码长度、错误码、响应字段名、query 键、外壳 data 名称、区号映射。每项均触发对应测试断言失败，变异后恢复源码。两个独立评审视角复核后 0 阻断、0 重要。

最终验证（同步最新 main 后，CI=true）：Android 306 项、Web 299 项、iOS 模拟器 300 项测试通过，0 失败；detekt 规则测试与共享静态检查、Android APK、Web 生产构建通过。PRD/追溯检查 0 错误、0 警告，37 项检查脚本测试通过，全部 OpenSpec strict 校验通过。PRD Mermaid 主流程已用官方 CLI 实际渲染；文档由同一 Kotlin 定义生成，未提交构建产物。

归档前产物复核：补齐原六组枚举的显示名称，保持 wire 值不变，并新增逐项元数据和生成文档回归测试。
