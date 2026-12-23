package com.hlc.kmpapp.core.network

import com.hlc.kmpapp.core.config.ApiEndpoint
import com.hlc.kmpapp.core.config.ApiEndpoints
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

internal expect fun platformHttpClient(configure: HttpClientConfig<*>.() -> Unit): HttpClient

/** [ApiClient] 依赖的客户端设置，测试里的 MockEngine 也用它。 */
internal fun HttpClientConfig<*>.apiClientDefaults() {
    // 状态码由 ApiClient 自己判断
    expectSuccess = false
    // 接口不应该重定向；跟随会把 Authorization 带到别的地址
    followRedirects = false
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        socketTimeoutMillis = CONNECT_TIMEOUT_MS
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
    }
}

internal val ApiJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
    // followme 用 Gson，字符串字段收到数字也能读；这里保持同样宽松
    isLenient = true
}

/**
 * 一次请求的内容。
 *
 * @property body 已序列化的 JSON。
 * @property file 与 [body] 二选一。
 * @property tokenOverride 用指定的 token 而不是当前会话发送：登录后、会话建立前取登录状态，以及退出后通知服务端。
 */
internal class ApiRequest(
    val method: HttpMethod,
    val path: String,
    val query: Map<String, String> = emptyMap(),
    val body: String? = null,
    val file: FilePart? = null,
    val tokenOverride: String? = null,
)

/** 以表单方式上传的一个文件。 */
internal class FilePart(val field: String, val fileName: String, val contentType: String, val bytes: ByteArray)

/** 结果加上响应头下发的 token；浏览器读不到这个响应头，恒为 null。 */
internal class ApiReply<out T>(val result: ApiResult<T>, val issuedToken: String?)

/**
 * 统一发请求：加请求头 → 发送 → 处理新 token → 判断会话失效 → 判断人机验证 → 解外壳。
 *
 * 这里不打印任何请求或响应内容。
 */
internal class ApiClient(
    private val http: HttpClient,
    private val endpoints: ApiEndpoints,
    private val client: ClientInfo,
    private val session: SessionGateway,
    private val captcha: CaptchaGate,
) {
    suspend fun <T> request(request: ApiRequest, data: DeserializationStrategy<T>): ApiResult<T> =
        requestForReply(request, data).result

    suspend fun <T> requestForReply(request: ApiRequest, data: DeserializationStrategy<T>): ApiReply<T> =
        execute(request) { element ->
            if (element == null || element is JsonNull) unreadable()
            else ApiResult.Success(ApiJson.decodeFromJsonElement(data, element))
        }

    /** 只关心成功与否，不读取 `data`。 */
    suspend fun requestIgnoringData(request: ApiRequest): ApiReply<Unit> = execute(request) { ApiResult.Success(Unit) }

    private suspend fun <T> execute(request: ApiRequest, decode: (JsonElement?) -> ApiResult<T>): ApiReply<T> {
        if (!endpoints.current.value.isConfigured) return ApiReply(ApiResult.NetworkError, null)
        val origin = session.snapshot()
        val first = send(request, origin, ticket = null) ?: return ApiReply(ApiResult.NetworkError, null)
        if (first.envelope?.code != CODE_NEED_CAPTCHA) return first.toReply(decode)

        val ticket = captcha.requestTicket()
        // 滑块打开期间会话变了，就不能再用新会话重发旧操作；比较和重发必须用同一次读取
        val latest = session.snapshot()
        if (ticket == null || latest.version != origin.version) return ApiReply(captchaFailed(), null)
        val second = send(request, latest, ticket) ?: return ApiReply(ApiResult.NetworkError, null)
        // 只重发一次；仍要求验证就按失败处理
        return if (second.envelope?.code == CODE_NEED_CAPTCHA) ApiReply(captchaFailed(), null) else second.toReply(decode)
    }

    /** 返回 null 表示没有拿到响应。 */
    private suspend fun send(request: ApiRequest, origin: SessionSnapshot, ticket: String?): RawReply? {
        val token = request.tokenOverride ?: origin.token
        val raw = try {
            // 每次发送都取当前的地址：开发工具切换后，下一个请求就发往新地址
            val endpoint = endpoints.current.value
            val response = http.request(endpoint.baseUrl + request.path) {
                method = request.method
                request.query.forEach { (name, value) -> parameter(name, value) }
                commonHeaders(endpoint, origin, token, ticket).forEach { (name, value) -> header(name, value) }
                request.body?.let { setBody(TextContent(it, ContentType.Application.Json)) }
                request.file?.let { setBody(it.toFormContent()) }
            }
            val reply = RawReply(response.status, response.issuedToken(), parseEnvelope(response.bodyAsText()))
            // 等响应的时候换了后端：这个结果属于旧环境，不能再用来登录或改动会话
            if (endpoints.current.value != endpoint) return null
            reply
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") _: Throwable) {
            // 各端引擎抛出的类型不同（Web 上甚至不是 Exception），都等同于没连上
            return null
        }
        // 用指定 token 发的请求与当前会话无关，它的结果不能改动会话
        if (request.tokenOverride == null && origin.token != null) {
            if (raw.isSessionInvalid) session.onSessionInvalid(origin.version)
            else raw.issuedToken?.let { session.onTokenRenewed(it, origin.version) }
        }
        return raw
    }

    private fun commonHeaders(
        endpoint: ApiEndpoint,
        origin: SessionSnapshot,
        token: String?,
        ticket: String?,
    ): Map<String, String> = buildMap {
        put("x-app-info", client.appInfo)
        put("x-sdk-info", client.sdkInfo)
        put("lang", "en-US")
        origin.serviceArea?.takeIf { it.isNotBlank() }?.let { put("serviceArea", it) }
        if (endpoint.environment.isNotEmpty()) put("env", endpoint.environment)
        if (token != null) {
            put(HttpHeaders.Authorization, "Bearer $token")
            if (client.platform.canSendCookie) put(HttpHeaders.Cookie, "$TOKEN_COOKIE=$token")
        }
        if (ticket != null) put("x-tianyu-ticket", ticket)
    }

    private fun <T> RawReply.toReply(decode: (JsonElement?) -> ApiResult<T>): ApiReply<T> {
        val envelope = envelope
        val result = when {
            envelope == null -> unreadable()
            envelope.code != CODE_SUCCESS || !status.isSuccess2xx() ->
                ApiResult.Failure(envelope.code, envelope.message?.takeIf { it.isNotBlank() })
            else -> try {
                decode(envelope.data)
            } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
                // 类型不符时序列化库不只抛 SerializationException，顶层是基本类型时会抛越界异常
                unreadable()
            }
        }
        return ApiReply(result, issuedToken)
    }

    private class RawReply(val status: HttpStatusCode, val issuedToken: String?, val envelope: Envelope?) {
        val isSessionInvalid: Boolean
            get() = status == HttpStatusCode.Unauthorized || envelope?.code == CODE_SESSION_INVALID
    }

    @Serializable
    private class Envelope(val code: Int, val message: String? = null, val data: JsonElement? = null)

    private companion object {
        const val CODE_SUCCESS = 0
        const val CODE_NEED_CAPTCHA = 2_000_024
        const val CODE_SESSION_INVALID = 2_010_013

        fun unreadable() = ApiResult.Failure(code = null, message = null)
        fun captchaFailed() = ApiResult.Failure(CODE_NEED_CAPTCHA, message = null)

        fun parseEnvelope(text: String): Envelope? = try {
            ApiJson.decodeFromString(Envelope.serializer(), text)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        fun HttpStatusCode.isSuccess2xx(): Boolean = value in 200..299

        /** iOS 会把多个 Set-Cookie 用逗号拼成一行，所以按分隔符查找，不逐个解析 Cookie。 */
        fun HttpResponse.issuedToken(): String? = headers.getAll(HttpHeaders.SetCookie).orEmpty()
            .firstNotNullOfOrNull { ISSUED_TOKEN.find(it)?.groupValues?.get(1) }
            ?.takeIf { it.isNotBlank() }

        const val TOKEN_COOKIE = "USER_TOKEN"
        val ISSUED_TOKEN = Regex("(?:^|[;,]\\s*)$TOKEN_COOKIE=\"?([^;,\"\\s]*)")
    }
}

/** 每次发送都新建，人机验证后重发时内容可以再读一遍。 */
private fun FilePart.toFormContent() = MultiPartFormDataContent(
    formData {
        append(
            field,
            bytes,
            Headers.build {
                append(HttpHeaders.ContentType, contentType)
                append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
            },
        )
    },
)

private const val CONNECT_TIMEOUT_MS = 20_000L
private const val REQUEST_TIMEOUT_MS = 30_000L
