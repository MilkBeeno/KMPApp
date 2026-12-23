package com.hlc.kmpapp.core.network

import com.hlc.kmpapp.contract.CodeQuery
import com.hlc.kmpapp.contract.ContractEndpoint
import com.hlc.kmpapp.contract.validateWire
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 路径、方法、请求序列化器和约束都取自 Kotlin 契约。 */
internal fun <B, R> ContractEndpoint<B, R>.request(body: B, query: CodeQuery? = null): ApiRequest {
    val serializer = requireNotNull(this.body) { "Endpoint has no JSON body" }
    val json = ApiJson.encodeToJsonElement(serializer, body)
    require(serializer.descriptor.validateWire(json).isEmpty()) { "Request does not match contract: $name" }
    require((this.query != null) == (query != null)) { "Query does not match contract: $name" }
    val parameters = if (query != null) {
        val querySerializer = requireNotNull(this.query)
        val encoded = ApiJson.encodeToJsonElement(querySerializer, query)
        require(querySerializer.descriptor.validateWire(encoded).isEmpty()) { "Query does not match contract: $name" }
        encoded.jsonObject.mapValues { (_, value) -> value.jsonPrimitive.content }
    } else emptyMap()
    return ApiRequest(method, path, parameters, ApiJson.encodeToString(serializer, body))
}

internal fun <R> ContractEndpoint<Unit, R>.request(tokenOverride: String? = null): ApiRequest {
    require(body == null && multipart == null && query == null)
    return ApiRequest(method, path, tokenOverride = tokenOverride)
}

internal fun <R> ContractEndpoint<Unit, R>.upload(bytes: ByteArray, fileName: String, contentType: String): ApiRequest {
    val part = requireNotNull(multipart)
    return ApiRequest(method, path, file = FilePart(part.field, fileName, contentType, bytes))
}
