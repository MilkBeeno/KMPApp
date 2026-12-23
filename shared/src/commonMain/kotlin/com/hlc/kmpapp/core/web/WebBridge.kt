package com.hlc.kmpapp.core.web

import com.hlc.kmpapp.core.network.ApiJson
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** 应用里打开的 followme 网页通知应用的事情。 */
internal sealed interface WebBridgeEvent {
    /** 滑块验证通过，[ticket] 是放进重发请求头的凭证。 */
    data class CaptchaTicket(val ticket: String) : WebBridgeEvent {
        // 避免凭证进日志
        override fun toString(): String = "CaptchaTicket"
    }

    /** 注销申请已提交。 */
    data object AccountDeletionSubmitted : WebBridgeEvent
}

/**
 * 解析网页发来的消息。格式沿用 followme：`{"code":<数字>,"params":{…},"resolveName":"…","rejectName":"…"}`，
 * `params` 也可能是一段 JSON 文本。内容来自网页，不可信：认不出的一律忽略，不抛异常。
 */
internal object WebBridge {
    /**
     * 网页里调用应用的对象名和方法名，都是 followme 网页约定的：
     * 带 `code` 的通知走 [NOTIFY_METHOD]，要求关掉页面走 [CLOSE_METHOD]。
     */
    const val OBJECT_NAME: String = "__fm_native__"
    const val NOTIFY_METHOD: String = "syncAppState"
    const val CLOSE_METHOD: String = "closeWebView"

    private const val CODE_CAPTCHA_TICKET = 1_153_001_001
    private const val CODE_ACCOUNT_DELETION_SUBMITTED = 1_159_001_005
    private const val MAX_TICKET_LENGTH = 4_096

    fun parse(message: String): WebBridgeEvent? {
        val json = parseObject(message) ?: return null
        return when ((json["code"] as? JsonPrimitive)?.intOrNull) {
            CODE_CAPTCHA_TICKET -> params(json)?.get("ticket").text()
                ?.takeIf { it.isNotBlank() && it.length <= MAX_TICKET_LENGTH && it.none(Char::isISOControl) }
                ?.let(WebBridgeEvent::CaptchaTicket)
            CODE_ACCOUNT_DELETION_SUBMITTED -> WebBridgeEvent.AccountDeletionSubmitted
            else -> null
        }
    }

    /**
     * 要不要把登录凭证带给 [pageUrl] 这一页：只给和接口同一个站点的 https 页面（本机调试的 localhost 例外）。
     * 地址是构建时配置的，这里再核一次，配错了也不会把凭证交给别的站点。
     *
     * 「同一个站点」指主机名相同，或都在接口主机名去掉第一段之后的那个域名下面
     * （接口在 `api.followme.com`，页面在 `h5.followme.com`）。认不准的写法一律不给。
     */
    fun sharesSessionWith(pageUrl: String, apiBaseUrl: String): Boolean {
        val page = hostOf(pageUrl) ?: return false
        val api = hostOf(apiBaseUrl) ?: return false
        if (page == "localhost" && api == "localhost") return true
        if (!pageUrl.startsWith("https://")) return false
        if (page == api) return true
        val parent = api.substringAfter('.', "")
        return parent.count { it == '.' } >= 1 && page.endsWith(".$parent")
    }

    /** 只认普通的域名（每一段只有字母、数字、横线）：带账号、反斜杠、方括号、空格、末尾的点，或是一串数字的地址，都认不出。 */
    private fun hostOf(url: String): String? {
        val host = url.substringAfter("://", "").substringBefore('/').substringBefore('?').substringBefore('#')
            .substringBefore(':').lowercase()
        val labels = host.split('.')
        val isName = labels.all { label -> label.isNotEmpty() && label.all { it.isLetterOrDigit() || it == '-' } }
        return host.takeIf { isName && labels.last().any(Char::isLetter) }
    }

    private fun parseObject(text: String): JsonObject? = try {
        ApiJson.parseToJsonElement(text) as? JsonObject
    } catch (_: SerializationException) {
        null
    }

    private fun params(json: JsonObject): JsonObject? = when (val params = json["params"]) {
        is JsonObject -> params
        is JsonPrimitive -> if (params.isString) parseObject(params.content) else null
        else -> null
    }

    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
}
