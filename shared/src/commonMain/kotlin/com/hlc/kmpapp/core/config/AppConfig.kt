package com.hlc.kmpapp.core.config

import com.hlc.kmpapp.core.crypto.PasswordCipher

/** 各端实际请求的地址。只有 Web 本地开发时与 [configured] 不同。 */
internal expect fun platformApiBaseUrl(configured: String): String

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
            apiBaseUrl = GeneratedAppConfig.API_BASE_URL.trimEnd('/')
                .let { if (it.isEmpty()) it else platformApiBaseUrl(it) },
            apiEnvironment = GeneratedAppConfig.API_ENVIRONMENT,
            passwordKey = GeneratedAppConfig.PASSWORD_KEY,
            passwordIv = GeneratedAppConfig.PASSWORD_IV,
            codeRequestKey = GeneratedAppConfig.CODE_REQUEST_KEY,
            appVersion = GeneratedAppConfig.APP_VERSION,
        )
    }
}
