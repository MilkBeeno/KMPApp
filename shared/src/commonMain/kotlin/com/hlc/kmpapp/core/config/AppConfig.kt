package com.hlc.kmpapp.core.config

import com.hlc.kmpapp.core.crypto.CodeRequestCipher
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
    /** 两个协议页的地址；为空时注册方式页的协议名称不可点。 */
    val userAgreementUrl: String = "",
    val privacyPolicyUrl: String = "",
    /** 滑块验证页的地址；为空时被要求人机验证的请求按失败处理。 */
    val captchaUrl: String = "",
    /** 注销网页的地址；为空时账号信息页不显示「Delete account」。 */
    val deleteAccountUrl: String = "",
    /** 开发工具（悬浮球、切换域名与主题）的开关，默认关闭。 */
    val devToolsEnabled: Boolean = false,
    /** 开发工具里可切换的域名，格式见 README 的「开发工具」。 */
    val apiHosts: String = "",
) {
    /** 构建时配置的接口地址与环境标记。 */
    val defaultEndpoint: ApiEndpoint get() = ApiEndpoint(apiBaseUrl, apiEnvironment)


    /** 没有配置密钥时为 null，调用方按网络失败处理。 */
    fun passwordCipher(): PasswordCipher? =
        if (passwordKey.isEmpty() || passwordIv.isEmpty()) null else PasswordCipher(passwordKey, passwordIv)

    /** 没有配置密钥时为 null，调用方按网络失败处理。 */
    fun codeRequestCipher(): CodeRequestCipher? =
        if (codeRequestKey.isEmpty()) null else CodeRequestCipher(codeRequestKey)

    companion object {
        fun fromBuild(): AppConfig = AppConfig(
            apiBaseUrl = GeneratedAppConfig.API_BASE_URL.trimEnd('/')
                .let { if (it.isEmpty()) it else platformApiBaseUrl(it) },
            apiEnvironment = GeneratedAppConfig.API_ENVIRONMENT,
            passwordKey = GeneratedAppConfig.PASSWORD_KEY,
            passwordIv = GeneratedAppConfig.PASSWORD_IV,
            codeRequestKey = GeneratedAppConfig.CODE_REQUEST_KEY,
            appVersion = GeneratedAppConfig.APP_VERSION,
            userAgreementUrl = GeneratedAppConfig.USER_AGREEMENT_URL,
            privacyPolicyUrl = GeneratedAppConfig.PRIVACY_POLICY_URL,
            captchaUrl = GeneratedAppConfig.CAPTCHA_URL,
            deleteAccountUrl = GeneratedAppConfig.DELETE_ACCOUNT_URL,
            devToolsEnabled = GeneratedAppConfig.DEV_TOOLS == "true",
            apiHosts = GeneratedAppConfig.API_HOSTS,
        )
    }
}
