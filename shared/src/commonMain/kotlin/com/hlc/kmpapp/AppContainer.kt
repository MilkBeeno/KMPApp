package com.hlc.kmpapp

import com.hlc.kmpapp.account.ui.ContactChangeFlow
import com.hlc.kmpapp.auth.data.AccountApi
import com.hlc.kmpapp.auth.data.AccountRepository
import com.hlc.kmpapp.auth.data.AuthApi
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.SessionManager
import com.hlc.kmpapp.auth.data.SessionStore
import com.hlc.kmpapp.auth.data.DialCodeStore
import com.hlc.kmpapp.auth.data.GoogleAuthorizer
import com.hlc.kmpapp.auth.data.ProfileRepository
import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.ui.VerifiedContactHolder
import com.hlc.kmpapp.core.config.ApiEndpoints
import com.hlc.kmpapp.core.config.AppConfig
import com.hlc.kmpapp.devtools.DevTools
import com.hlc.kmpapp.core.platform.clearWebPageData
import com.hlc.kmpapp.core.web.WebBridge
import com.hlc.kmpapp.core.web.WebPageIdentity
import com.hlc.kmpapp.ui.CaptchaController
import com.hlc.kmpapp.ui.DefaultWebPageContent
import com.hlc.kmpapp.ui.WebPageContent
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.CaptchaGate
import com.hlc.kmpapp.core.network.CaptchaHost
import com.hlc.kmpapp.core.network.ClientInfo
import com.hlc.kmpapp.core.network.PlatformIdentity
import com.hlc.kmpapp.core.network.apiClientDefaults
import com.hlc.kmpapp.core.network.platformHttpClient
import com.hlc.kmpapp.core.network.platformIdentity
import com.hlc.kmpapp.core.storage.PlatformStores
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.navigation.SessionNavigation
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.auth_session_expired
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import io.ktor.client.HttpClient
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 手写的依赖组装，整个应用只建一份，由各端入口创建后传给 [App]。它活得比界面久，旋转屏幕不会重建。
 *
 * 构造参数都有正式值，测试替换其中几项。
 *
 * @param captchaHost 测试用来代替滑块验证页；正式环境为 null，由 [captcha] 弹出网页。
 * @param google 各端的 Google 授权；为 null 时不显示 Google 按钮。各端的实现还没接入。
 */
public class AppContainer internal constructor(
    stores: PlatformStores,
    config: AppConfig = AppConfig.fromBuild(),
    platform: PlatformIdentity = platformIdentity(),
    http: HttpClient = platformHttpClient { apiClientDefaults() },
    captchaHost: CaptchaHost? = null,
    google: GoogleAuthorizer? = null,
    now: () -> Long = ::getTimeMillis,
) {
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val navigation = SessionNavigation()
    private var started = false

    internal val messages: UiMessages = UiMessages()
    internal val captcha: CaptchaController = CaptchaController(config.captchaUrl)

    /** 网页区域怎么画；测试里换成假的，不真的去加载网页。 */
    internal var webPage: WebPageContent = DefaultWebPageContent
    internal val googleAuthorizer: GoogleAuthorizer? = google
    internal val deleteAccountUrl: String = config.deleteAccountUrl

    /** 注销申请是什么时候提交的，注销完成页用它算日期。只在内存里。 */
    internal var deletionSubmittedAt: Long? = null
        private set

    /**
     * 应用向 [pageUrl] 这个网页表明的身份。和接口不是同一个站点的网页什么都不给，返回 null。
     *
     * @param withSession 要不要带上登录凭证；滑块页不需要知道是谁。
     */
    internal fun webPageIdentity(pageUrl: String, withSession: Boolean): WebPageIdentity? {
        val endpoint = endpoints.current.value
        if (!WebBridge.sharesSessionWith(pageUrl, endpoint.baseUrl)) return null
        val token = sessions.session.value?.token?.takeIf { withSession }
        return WebPageIdentity(token, client.appInfo, client.sdkInfo, endpoint.environment)
    }
    internal val sessions: SessionManager = SessionManager(SessionStore(stores.secure), now)
    private val isSignedIn: Boolean get() = sessions.session.value != null
    internal val navigator: AppNavigator = AppNavigator(navigation.start(isSignedIn))

    private val endpoints = ApiEndpoints(config.defaultEndpoint)

    /** 开发工具；没打开构建开关时为 null，悬浮球和开发工具页都不存在。 */
    internal val devTools: DevTools? = if (!config.devToolsEnabled) null else DevTools(
        preferences = stores.preferences,
        endpoints = endpoints,
        buildDefault = config.defaultEndpoint,
        hostOptions = DevTools.parseHosts(config.apiHosts),
        sessions = sessions,
        messages = messages,
        background = background,
    )

    private val client = ClientInfo.create(platform, stores.secure, config.appVersion)
    internal val api: ApiClient = ApiClient(
        http = http,
        endpoints = endpoints,
        client = client,
        session = sessions,
        captcha = CaptchaGate(captchaHost ?: captcha),
    )

    private val authApi = AuthApi(api, client, config.passwordCipher(), config.codeRequestCipher(), now)
    internal val authRepository: AuthRepository = AuthRepository(
        authApi,
        sessions,
        DialCodeStore(stores.preferences),
        background,
    )
    private val accountApi = AccountApi(api, config.passwordCipher(), now)
    internal val profileRepository: ProfileRepository = ProfileRepository(accountApi, sessions)
    internal val accountRepository: AccountRepository =
        AccountRepository(accountApi, sessions) { token -> authApi.logout(token) }
    internal val contactChange: ContactChangeFlow = ContactChangeFlow()
    internal val verifiedContact: VerifiedContactHolder = VerifiedContactHolder()
    internal val userAgreementUrl: String = config.userAgreementUrl
    internal val privacyPolicyUrl: String = config.privacyPolicyUrl
    internal val clock: () -> Long = now

    /** 界面第一次出现时调用。之后再调用不会重复执行。 */
    internal fun start() {
        if (started) return
        started = true
        background.launch {
            sessions.changes.collect { change ->
                if (change == SessionChange.AccountDeleted) deletionSubmittedAt = clock()
                // 换页会清掉旧页面的 ViewModel，必须和界面在同一个线程上做
                withContext(Dispatchers.Main.immediate) {
                    navigator.resetTo(navigation.after(change))
                    // 换了人或退出了，没做完的换绑不再作数
                    contactChange.finish()
                    clearWebPageData()
                }
                if (change == SessionChange.Expired) {
                    messages.show(UiMessage.Resource(Res.string.auth_session_expired))
                }
            }
        }
        background.launch { authRepository.syncSession() }
    }

    /** 进程被系统回收后恢复返回栈。进程还在时返回栈本来就没丢，不用恢复。 */
    internal fun restoreNavigation(names: List<String>) {
        if (started) return
        navigation.restore(names, isSignedIn)
            // 没有开发工具的包不恢复开发工具页，也不恢复只能从它进去的设计系统预览
            ?.takeIf { devTools != null || (AppRoute.DevTools !in it && AppRoute.DesignSystem !in it) }
            ?.let(navigator::resetTo)
    }
}
