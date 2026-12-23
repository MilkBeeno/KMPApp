@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.hlc.kmpapp.contract

import kotlinx.serialization.SerialInfo
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

internal enum class WireNulls { FromType, Forbidden }

@SerialInfo
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
internal annotation class WireType(val description: String)

/** 注解随序列化 descriptor 保留：校验和文档从实际客户端模型读取，不另抄字段表。 */
@SerialInfo
@Target(AnnotationTarget.PROPERTY)
internal annotation class WireField(
    val displayName: String = "",
    val description: String = "",
    val pattern: String = "",
    val minLength: Int = -1,
    /** 即使客户端为兼容旧响应提供默认值，严格协议中仍为必需。 */
    val required: Boolean = false,
    val nulls: WireNulls = WireNulls.FromType,
)

/** 严格校验声明的协议；不包含任何字段值，避免错误信息泄漏密码、凭证或账号。 */
internal fun SerialDescriptor.validateWire(value: JsonElement): List<String> = buildList {
    validateValue(value, "$", null, this)
}

private fun SerialDescriptor.validateValue(value: JsonElement, path: String, field: WireField?, errors: MutableList<String>) {
    if (serialName.removeSuffix("?") == "kotlinx.serialization.json.JsonElement") return
    if (serialName == "kotlinx.serialization.json.JsonNull") {
        if (value != JsonNull) errors += "$path: expected null"
        return
    }
    if (value == JsonNull) {
        if (!isNullable || field?.nulls == WireNulls.Forbidden) errors += "$path: null is not allowed"
        return
    }
    when (kind) {
        StructureKind.CLASS, StructureKind.OBJECT -> {
            val obj = value as? JsonObject
            if (obj == null) { errors += "$path: expected object"; return }
            repeat(elementsCount) { index ->
                val name = getElementName(index)
                val metadata = getElementAnnotations(index).filterIsInstance<WireField>().singleOrNull()
                val child = obj[name]
                if (child == null) {
                    if (!isElementOptional(index) || metadata?.required == true) errors += "$path.$name: required"
                } else getElementDescriptor(index).validateValue(child, "$path.$name", metadata, errors)
            }
            // 原 z.object 和客户端均容忍服务端新增字段，不把未知字段当成协议失败。
        }
        PrimitiveKind.STRING -> {
            val primitive = value as? JsonPrimitive
            if (primitive == null || !primitive.isString) { errors += "$path: expected string"; return }
            val text = primitive.content
            if (field != null) {
                if (field.pattern.isNotEmpty() && !Regex(field.pattern).matches(text)) errors += "$path: pattern mismatch"
                if (field.minLength >= 0 && text.length < field.minLength) errors += "$path: too short"
            }
        }
        PrimitiveKind.BOOLEAN -> if ((value as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull == null) {
            errors += "$path: expected boolean"
        }
        PrimitiveKind.INT, PrimitiveKind.LONG -> {
            val number = (value as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull
            // z.int 的 JSON safe integer 范围；不让 JVM Long 扩展原协议值域。
            if (number == null || !number.isFinite() || number % 1.0 != 0.0 || number !in -MAX_SAFE_INTEGER.toDouble()..MAX_SAFE_INTEGER.toDouble()) errors += "$path: expected safe integer"
        }
        SerialKind.ENUM -> {
            val primitive = value as? JsonPrimitive
            val options = (0 until elementsCount).map(::getElementName)
            if (primitive == null || !primitive.isString || primitive.content !in options) errors += "$path: unknown enum value"
        }
        else -> error("Unsupported contract descriptor: $serialName")
    }
}

internal fun SerialDescriptor.fieldDocumentation(): String = buildString {
    annotations.filterIsInstance<WireType>().forEach { appendLine(it.description); appendLine() }
    appendLine("| Field | Type | Required | Nullable | Constraint / explanation |")
    appendLine("| --- | --- | --- | --- | --- |")
    appendFields("", this, mutableSetOf())
}

private fun SerialDescriptor.appendFields(prefix: String, out: StringBuilder, seen: MutableSet<String>) {
    if (!seen.add(serialName)) return
    if (kind != StructureKind.CLASS) return
    repeat(elementsCount) { index ->
        val field = getElementAnnotations(index).filterIsInstance<WireField>().singleOrNull()
        val child = getElementDescriptor(index)
        val name = prefix + getElementName(index)
        val type = if (child.kind == SerialKind.ENUM) (0 until child.elementsCount).joinToString(", ") {
            val name = child.getElementName(it)
            val description = child.getElementAnnotations(it).filterIsInstance<WireType>().singleOrNull()?.description
            if (description == null) name else "$name ($description)"
        }
            else child.serialName.substringAfterLast('.').removeSuffix("?")
        val required = !isElementOptional(index) || field?.required == true
        val nullable = child.isNullable && field?.nulls != WireNulls.Forbidden
        val note = listOfNotNull(field?.displayName?.takeIf { it.isNotEmpty() }, field?.description?.takeIf { it.isNotEmpty() },
            field?.pattern?.takeIf { it.isNotEmpty() }?.let { "pattern: $it" },
            field?.minLength?.takeIf { it >= 0 }?.let { "minLength: $it" }).joinToString("; ")
        out.appendLine("| $name | ${type.replace("|", "\\|")} | $required | $nullable | ${note.replace("|", "\\|")} |")
        child.appendFields("$name.", out, seen)
    }
}

private const val MAX_SAFE_INTEGER: Long = 9_007_199_254_740_991L
