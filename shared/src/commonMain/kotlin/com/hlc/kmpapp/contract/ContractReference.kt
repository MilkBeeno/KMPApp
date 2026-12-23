@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.hlc.kmpapp.contract

/** 从客户端实际使用的定义生成参考文档，不复制请求、响应字段或错误码。 */
internal object ContractReference {
    fun render(): String = buildString {
        appendLine("# KMPApp Kotlin API contract")
        appendLine()
        appendLine("Generated from commonMain/contract; do not edit this output.")
        appendLine("Wire declarations are based on the existing Android client and remain subject to backend confirmation.")
        appendLine("Strict validation follows WireField annotations; tolerant client decoding remains explicit and tested.")
        appendLine("Protocol integers use finite JSON safe-integer values within ±9007199254740991; integral exponent/decimal notation is accepted.")
        appendLine()
        appendLine("## Envelope")
        appendLine(WireEnvelope.serializer().descriptor.fieldDocumentation())
        ContractEndpoints.all.forEach { endpoint ->
            appendLine("## ${endpoint.name}: ${endpoint.summary}")
            appendLine("`${endpoint.method.value} ${endpoint.path}`")
            appendLine("Requirements: ${endpoint.requirements.joinToString()}")
            appendLine("requiresAuth=${endpoint.requiresAuth}; readOnly=${endpoint.readOnly}")
            endpoint.toolTitle?.let { appendLine("Read-only guest tool: $it (${endpoint.name})") }
            endpoint.query?.let { appendLine("### Query"); appendLine(it.descriptor.fieldDocumentation()) }
            endpoint.body?.let { appendLine("### Request"); appendLine(it.descriptor.fieldDocumentation()) }
            endpoint.multipart?.let { part ->
                appendLine("### Multipart")
                appendLine("${part.field}: binary file; filename ${part.fileName}; ${part.description}")
            }
            appendLine("### Response data: ${endpoint.data.descriptor.serialName}")
            appendLine(endpoint.data.descriptor.fieldDocumentation())
            appendLine("### Errors (failure data: null; display server message)")
            endpoint.codes.forEach { appendLine("- ${it.value} ${it.name}: ${it.message}") }
            appendLine()
        }
        appendLine("## All business codes")
        BusinessCode.entries.forEach { appendLine("- ${it.value} ${it.name}: ${it.message}") }
    }
}
