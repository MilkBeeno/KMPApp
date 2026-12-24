package com.hlc.kmpapp.core.web

import com.hlc.kmpapp.core.network.ApiJson
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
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
 * 应用向 followme 网页表明身份用的几项，只给和接口同一个站点的网页。
 *
 * @property sessionToken 为 null 表示这个网页不需要知道是谁（比如滑块页），或者当前没有登录。
 */
internal class WebPageIdentity(
    val sessionToken: String?,
    private val appInfo: String,
    private val sdkInfo: String,
    private val environment: String,
) {
    private val authorization: String get() = sessionToken?.let { "Bearer $it" }.orEmpty()

    /**
     * 打开网页的请求带的请求头，和 followme 的应用一致。
     * 少了它们，网页当自己是在普通浏览器里：不找应用要登录信息，随后跳去网站的登录页。
     */
    val headers: Map<String, String> = buildMap {
        if (sessionToken != null) put("Authorization", authorization)
        put("x-app-info", appInfo)
        put("x-sdk-info", sdkInfo)
        put("lang", LANGUAGE)
        if (environment.isNotEmpty()) put("env", environment)
    }

    /** 网页来要登录信息时回给它的内容，字段名是 followme 网页约定的。 */
    internal fun offlineInfo(): String = buildJsonObject {
        put("USER_TOKEN", JsonPrimitive(authorization))
        put("clientType", JsonPrimitive("fmApp"))
        put("lang", JsonPrimitive(LANGUAGE))
        put("xAppInfo", JsonPrimitive(appInfo))
        put("xSDKInfo", JsonPrimitive(sdkInfo))
        put("systemLanguage", JsonPrimitive(LANGUAGE))
    }.toString()

    // 避免凭证进日志
    override fun toString(): String = "WebPageIdentity"

    private companion object {
        /** 与接口请求的 `lang` 请求头相同，本应用目前只有英文。 */
        const val LANGUAGE = "en-US"
    }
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

    /** 应用回话时调用的网页对象，同样是 followme 网页约定的。 */
    const val CALLBACK_OBJECT_NAME: String = "__fm_native_callback__"

    private const val CODE_CAPTCHA_TICKET = 1_153_001_001
    private const val CODE_ACCOUNT_DELETION_SUBMITTED = 1_159_001_005
    private const val CODE_OFFLINE_INFO = 401_004

    /** 网页自己起的回调名，形如 `resolve_3`。要拼进脚本里执行，所以只认这一种写法。 */
    private val RESOLVE_NAME = Regex("resolve_[0-9]{1,9}")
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
     * 网页的消息需要应用回话时，返回要在网页里执行的脚本；不需要或不该回时返回 null。
     *
     * 目前只回一种：followme 的网页一打开就来要登录信息（`401004`），拿到后才去调自己的接口；
     * 不回的话它一直停在加载中。回话的方式也是 followme 约定的：调用网页挂在 `__fm_native_callback__` 上的函数。
     *
     * @param identity 为 null 表示这个网页和接口不是同一个站点，什么都不给。
     */
    fun reply(message: String, identity: WebPageIdentity?): String? {
        if (identity == null) return null
        val json = parseObject(message) ?: return null
        if ((json["code"] as? JsonPrimitive)?.intOrNull != CODE_OFFLINE_INFO) return null
        val resolve = json["resolveName"].text()?.takeIf(RESOLVE_NAME::matches) ?: return null
        // JSON 文本里这两个字符在旧的脚本引擎里算换行，转掉才能当脚本用
        val info = identity.offlineInfo().replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
        return "window.$CALLBACK_OBJECT_NAME&&window.$CALLBACK_OBJECT_NAME.$resolve&&window.$CALLBACK_OBJECT_NAME.$resolve($info);"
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
