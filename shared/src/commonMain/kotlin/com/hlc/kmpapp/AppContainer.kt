package com.hlc.kmpapp

import com.hlc.kmpapp.account.ui.ContactChangeFlow
import com.hlc.kmpapp.auth.data.AccountApi
import com.hlc.kmpapp.auth.data.AccountRepository
import com.hlc.kmpapp.auth.data.AuthApi
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.SessionManager
import com.hlc.kmpapp.auth.data.SessionStore
import com.hlc.kmpapp.auth.data.DialCodeStore
import com.hlc.kmpapp.auth.data.ProfileRepository
import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.ui.VerifiedContactHolder
import com.hlc.kmpapp.core.config.AppConfig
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
 * 构造参数都有正式值，测试替换其中几项。滑块验证页还没做，[captcha] 默认当作用户关闭了它。
 */
public class AppContainer internal constructor(
    stores: PlatformStores,
    config: AppConfig = AppConfig.fromBuild(),
    platform: PlatformIdentity = platformIdentity(),
    http: HttpClient = platformHttpClient { apiClientDefaults() },
    captcha: CaptchaHost = CaptchaHost { null },
    now: () -> Long = ::getTimeMillis,
) {
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val navigation = SessionNavigation()
    private var started = false

    internal val messages: UiMessages = UiMessages()
    internal val sessions: SessionManager = SessionManager(SessionStore(stores.secure), now)
    private val isSignedIn: Boolean get() = sessions.session.value != null
    internal val navigator: AppNavigator = AppNavigator(navigation.start(isSignedIn))

    private val client = ClientInfo.create(platform, stores.secure, config.appVersion)
    internal val api: ApiClient = ApiClient(
        http = http,
        config = config,
        client = client,
        session = sessions,
        captcha = CaptchaGate(captcha),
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
                // 换页会清掉旧页面的 ViewModel，必须和界面在同一个线程上做
                withContext(Dispatchers.Main.immediate) {
                    navigator.resetTo(navigation.after(change))
                    // 换了人或退出了，没做完的换绑不再作数
                    contactChange.finish()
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
        navigation.restore(names, isSignedIn)?.let(navigator::resetTo)
    }
}
