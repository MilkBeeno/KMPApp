package com.hlc.kmpapp

import com.hlc.kmpapp.auth.data.AuthApi
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.SessionManager
import com.hlc.kmpapp.auth.data.SessionStore
import com.hlc.kmpapp.core.config.AppConfig
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.CaptchaGate
import com.hlc.kmpapp.core.network.CaptchaHost
import com.hlc.kmpapp.core.network.ClientInfo
import com.hlc.kmpapp.core.network.apiClientDefaults
import com.hlc.kmpapp.core.network.platformHttpClient
import com.hlc.kmpapp.core.network.platformIdentity
import com.hlc.kmpapp.core.storage.PlatformStores

/**
 * 手写的依赖组装，整个应用只建一份。
 *
 * @param captcha 滑块验证页还没做，默认当作用户关闭了它。
 */
internal class AppContainer(
    stores: PlatformStores,
    config: AppConfig = AppConfig.fromBuild(),
    captcha: CaptchaHost = CaptchaHost { null },
) {
    val sessions: SessionManager = SessionManager(SessionStore(stores.secure))

    private val client = ClientInfo.create(platformIdentity(), stores.secure, config.appVersion)
    private val api = ApiClient(
        http = platformHttpClient { apiClientDefaults() },
        config = config,
        client = client,
        session = sessions,
        captcha = CaptchaGate(captcha),
    )

    val authRepository: AuthRepository = AuthRepository(AuthApi(api, client, config.passwordCipher()), sessions)
}
