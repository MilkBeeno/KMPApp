package com.hlc.kmpapp.testing

import com.hlc.kmpapp.AppContainer
import com.hlc.kmpapp.auth.data.GoogleAuthorizer
import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.SessionStore
import com.hlc.kmpapp.auth.data.UserProfile
import com.hlc.kmpapp.core.config.AppConfig
import com.hlc.kmpapp.core.network.CaptchaHost
import com.hlc.kmpapp.core.network.PlatformIdentity
import com.hlc.kmpapp.core.network.apiClientDefaults
import com.hlc.kmpapp.core.storage.PlatformStores
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.close
import io.ktor.utils.io.toByteArray
import kotlin.concurrent.Volatile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal const val LOGIN_PATH = "/api/next/c/user/auth/loginByPassword"
internal const val LOGOUT_PATH = "/api/next/c/user/auth/logout"
internal const val EXISTS_PATH = "/api/next/c/user/v2/user/exist"
internal const val SEND_CODE_PATH = "/api/next/c/auth/action/code"
internal const val VERIFY_CODE_PATH = "/api/next/c/auth/action/code/verify"
internal const val REGISTER_PATH = "/api/next/c/user/v2/auth/register/email"
internal const val NICKNAME_PATH = "/api/next/c/user/v2/user/create/nickname"
internal const val UPLOAD_AVATAR_PATH = "/api/next/c/filegateway/uploadAvatar"
internal const val UPDATE_PROFILE_PATH = "/api/next/c/user/user/updateUserAfterRegister"
internal const val RESET_PASSWORD_PATH = "/api/next/c/user/user/passwordNew"
internal const val REGION_PATH = "/api/next/c/aggregate/region/getRegionInfo"
internal const val CHANGE_PASSWORD_PATH = "/api/next/c/user/user/passwordUpdateByOld"
internal const val BIND_CONTACT_PATH = "/api/next/c/user/v2/auth/concat/bind"
internal const val GOOGLE_LOGIN_PATH = "/api/next/c/user/third/appThirdLogin"
internal const val SIGN_IN_STATE_PATH = "/api/next/c/user/auth/signinStatusV1"

/** 正式的 [AppContainer]，只把网络换成假服务端、存储换成内存。密钥都是测试专用值。 */
internal class FakeBackend(
    savedSession: Session? = null,
    configured: Boolean = true,
    captcha: CaptchaHost? = CaptchaHost { null },
    google: GoogleAuthorizer? = null,
    captchaUrl: String = "",
    deleteAccountUrl: String = "",
    devTools: Boolean = false,
    apiHosts: String = "",
    /** 传入同一份存储再建一个，相当于重启应用。 */
    val preferences: InMemoryKeyValueStore = InMemoryKeyValueStore(),
    canSendCookie: Boolean = true,
    private val respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { reply() },
) {
    @Volatile
    var now: Long = 1_700_000_000_000L
    val requests = mutableListOf<HttpRequestData>()
    private val secureStore = InMemoryKeyValueStore().apply { set("deviceId", "device-1") }
    val sessionStore = SessionStore(secureStore).also { store -> savedSession?.let(store::save) }

    val container = AppContainer(
        stores = PlatformStores(preferences = preferences, secure = secureStore),
        config = AppConfig(
            apiBaseUrl = if (configured) "https://api.test" else "",
            apiEnvironment = "beta",
            passwordKey = if (configured) "testkey1" else "",
            passwordIv = if (configured) "testiv01" else "",
            codeRequestKey = "testkey2",
            appVersion = "1.0.0",
            captchaUrl = captchaUrl,
            deleteAccountUrl = deleteAccountUrl,
            devToolsEnabled = devTools,
            apiHosts = apiHosts,
        ),
        platform = PlatformIdentity("3", "android", "3", "androidapp", "Pixel 5;中", "14", canSendCookie),
        http = HttpClient(MockEngine) {
            apiClientDefaults()
            engine {
                // 默认在多线程上处理请求，并发用例里 requests 会丢记录
                dispatcher = Dispatchers.Default.limitedParallelism(1)
                addHandler { request -> requests += request; respond(request) }
            }
        },
        captchaHost = captcha,
        google = google,
        now = { now },
    )
    /** 代替真正的网页控件，测试用它假装网页发来消息。 */
    val webPage = FakeWebPage().also { container.webPage = it }
    val sessions = container.sessions
    val api = container.api
    val repository = container.authRepository

    fun requestsTo(path: String): List<HttpRequestData> = requests.filter { it.url.encodedPath == path }
}

internal fun testSession(token: String = "token-1", nickname: String = "old"): Session =
    Session(token, UserProfile(id = 7, nickname = nickname, serviceArea = "SG"))

/** [signInStateJson] 对应的资料。 */
internal val signedInProfile = UserProfile(
    id = 7, nickname = "new", avatar = "https://img.test/a.png", mobile = "81234567",
    dialCode = "65", email = "a@b.com", serviceArea = "SG",
)

internal fun MockRequestHandleScope.reply(
    data: String = "null",
    code: Int = 0,
    message: String = "",
    status: HttpStatusCode = HttpStatusCode.OK,
    cookie: String? = null,
): HttpResponseData = respond(
    content = """{"code":$code,"message":"$message","data":$data}""",
    status = status,
    headers = if (cookie == null) headersOf() else headersOf("Set-Cookie", cookie),
)

internal fun signInStateJson(
    token: String? = null,
    nickname: String = "new",
    isLogin: Boolean = true,
    avatar: String = "https://img.test/a.png",
): String =
    """{"id":7,"isLogin":$isLogin,"token":${token?.let { "\"$it\"" }},"nickname":"$nickname","avatar":"$avatar",""" +
        """"mobile":"81234567","nation":"65","email":"a@b.com","userServiceArea":"SG","unknownField":1}"""

/** 登录和登录状态都成功的假服务端。 */
internal fun MockRequestHandleScope.replySignedIn(request: HttpRequestData): HttpResponseData =
    if (request.url.encodedPath == LOGIN_PATH) reply("""{"user":{"id":7}}""", cookie = "USER_TOKEN=fresh")
    else reply(if (request.url.encodedPath == SIGN_IN_STATE_PATH) signInStateJson() else "null")

/** 请求体里的 JSON。 */
internal fun HttpRequestData.json(): JsonObject = Json.parseToJsonElement((body as TextContent).text).jsonObject

internal fun JsonObject.string(name: String): String? = this[name]?.jsonPrimitive?.content

/**
 * 整个注册流程都成功的假服务端：邮箱没注册过，验证码能发、能通过，注册后是已登录状态。
 * 头像地址为空，页面不会去加载图片。
 */
internal fun MockRequestHandleScope.replyRegistration(request: HttpRequestData): HttpResponseData =
    when (request.url.encodedPath) {
        EXISTS_PATH -> reply("""{"flag":false}""")
        SEND_CODE_PATH -> reply("""{"isOk":true}""")
        VERIFY_CODE_PATH -> reply("""{"flag":true,"ticket":"ticket-1"}""")
        REGISTER_PATH -> reply(cookie = "USER_TOKEN=fresh")
        BIND_CONTACT_PATH, CHANGE_PASSWORD_PATH -> reply("""{"flag":true}""")
        SIGN_IN_STATE_PATH -> reply(signInStateJson(avatar = ""))
        NICKNAME_PATH -> reply("\"generated_1\"")
        else -> reply()
    }

/** 表单请求体的原始内容，用来核对字段名、文件名和类型。 */
internal suspend fun HttpRequestData.formText(): String = coroutineScope {
    val content = body as OutgoingContent.WriteChannelContent
    val channel = ByteChannel()
    launch {
        content.writeTo(channel)
        channel.close()
    }
    channel.toByteArray().decodeToString()
}
