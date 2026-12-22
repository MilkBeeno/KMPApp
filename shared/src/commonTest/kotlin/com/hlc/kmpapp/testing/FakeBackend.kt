package com.hlc.kmpapp.testing

import com.hlc.kmpapp.auth.data.AuthApi
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.SessionManager
import com.hlc.kmpapp.auth.data.SessionStore
import com.hlc.kmpapp.auth.data.UserProfile
import com.hlc.kmpapp.core.config.AppConfig
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.CaptchaGate
import com.hlc.kmpapp.core.network.CaptchaHost
import com.hlc.kmpapp.core.network.ClientInfo
import com.hlc.kmpapp.core.network.PlatformIdentity
import com.hlc.kmpapp.core.network.apiClientDefaults
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers

internal const val LOGIN_PATH = "/api/next/c/user/auth/loginByPassword"
internal const val SIGN_IN_STATE_PATH = "/api/next/c/user/auth/signinStatusV1"

/** 用假服务端把网络层与会话层按正式的方式接起来。密钥都是测试专用值。 */
internal class FakeBackend(
    savedSession: Session? = null,
    configured: Boolean = true,
    captcha: CaptchaHost = CaptchaHost { null },
    canSendCookie: Boolean = true,
    private val respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
) {
    var now: Long = 1_000_000_000L
    val requests = mutableListOf<HttpRequestData>()
    val secureStore = InMemoryKeyValueStore()
    val sessionStore = SessionStore(secureStore).also { store -> savedSession?.let(store::save) }
    val sessions = SessionManager(sessionStore, now = { now })

    private val config = AppConfig(
        apiBaseUrl = if (configured) "https://api.test" else "",
        apiEnvironment = "beta",
        passwordKey = if (configured) "testkey1" else "",
        passwordIv = if (configured) "testiv01" else "",
        codeRequestKey = "testkey2",
        appVersion = "1.0.0",
    )
    val client = ClientInfo(
        PlatformIdentity("3", "android", "Pixel 5;中", "14", canSendCookie), "device-1", config.appVersion,
    )
    val api = ApiClient(
        http = HttpClient(MockEngine) {
            apiClientDefaults()
            engine {
                // 默认在多线程上处理请求，并发用例里 requests 会丢记录
                dispatcher = Dispatchers.Default.limitedParallelism(1)
                addHandler { request -> requests += request; respond(request) }
            }
        },
        config = config,
        client = client,
        session = sessions,
        captcha = CaptchaGate(captcha),
    )
    val authApi = AuthApi(api, client, config.passwordCipher())
    val repository = AuthRepository(authApi, sessions)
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

internal fun signInStateJson(token: String? = null, nickname: String = "new", isLogin: Boolean = true): String =
    """{"id":7,"isLogin":$isLogin,"token":${token?.let { "\"$it\"" }},"nickname":"$nickname","avatar":"https://img.test/a.png",""" +
        """"mobile":"81234567","nation":"65","email":"a@b.com","userServiceArea":"SG","unknownField":1}"""
