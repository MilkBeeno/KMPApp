package com.hlc.kmpapp.testing

/**
 * 标记一个测试验证了哪些 PRD 验收标准。
 *
 * 每个引用写成 `<REQ-ID>/AC<n>`，如 `REQ-APP-COUNTER-INCREMENT/AC1`，与 PRD 里
 * `- **验收 AC1**：` 那一条对应。`tools/spec-check/trace_check.py` 会核对：
 * 引用的验收在 PRD 里存在，测试计划里标为自动化的验收至少被一个测试引用。
 *
 * 只在源码层面起作用，不进编译产物。
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
internal annotation class Verifies(vararg val acceptance: String)
