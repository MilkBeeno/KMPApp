package com.hlc.kmpapp.core.config

import com.hlc.kmpapp.core.crypto.PasswordCipher

/**
 * 构建时注入的配置，来源见 README 的「接口配置」。
 *
 * 故意不用 data class：默认的 toString 会把密钥打进日志。
 */
internal class AppConfig(
    val apiBaseUrl: String,
    /** 测试环境填 `beta`，会作为 `env` 请求头发送；生产环境留空。 */
    val apiEnvironment: String,
    val passwordKey: String,
    val passwordIv: String,
    val codeRequestKey: String,
    val appVersion: String,
) {
    val isApiConfigured: Boolean get() = apiBaseUrl.isNotEmpty()

    /** 没有配置密钥时为 null，调用方按网络失败处理。 */
    fun passwordCipher(): PasswordCipher? =
        if (passwordKey.isEmpty() || passwordIv.isEmpty()) null else PasswordCipher(passwordKey, passwordIv)

    companion object {
        fun fromBuild(): AppConfig = AppConfig(
            apiBaseUrl = GeneratedAppConfig.API_BASE_URL.trimEnd('/'),
            apiEnvironment = GeneratedAppConfig.API_ENVIRONMENT,
            passwordKey = GeneratedAppConfig.PASSWORD_KEY,
            passwordIv = GeneratedAppConfig.PASSWORD_IV,
            codeRequestKey = GeneratedAppConfig.CODE_REQUEST_KEY,
            appVersion = GeneratedAppConfig.APP_VERSION,
        )
    }
}
