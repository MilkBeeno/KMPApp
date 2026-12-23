package com.hlc.kmpapp.devtools

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.data.SessionManager
import com.hlc.kmpapp.core.config.ApiEndpoint
import com.hlc.kmpapp.core.config.ApiEndpoints
import com.hlc.kmpapp.core.storage.KeyValueStore
import com.hlc.kmpapp.designsystem.theme.KmpThemeMode
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.dev_tools_switched
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 开发工具里可以选的一套后端。 */
internal data class ApiHostOption(val name: String, val endpoint: ApiEndpoint)

/**
 * 开发工具的状态：连哪一套后端、用什么主题。选择存在本机，重启后仍然有效。
 *
 * 只在打开了构建开关的包里创建；没有这个对象时，应用始终用构建默认的后端并跟随系统主题，
 * 之前存下的选择也不读。
 *
 * @param buildDefault 构建时配置的后端。
 * @param hostOptions 构建时配置的可选后端，见 [parseHosts]。
 * @param background 切换后端要结束会话，放在不随页面结束的作用域里做完。
 */
internal class DevTools(
    private val preferences: KeyValueStore,
    private val endpoints: ApiEndpoints,
    private val buildDefault: ApiEndpoint,
    val hostOptions: List<ApiHostOption>,
    private val sessions: SessionManager,
    private val messages: UiMessages,
    private val background: CoroutineScope,
) {
    private val mutableThemeMode = MutableStateFlow(
        KmpThemeMode.entries.find { it.name == preferences.get(KEY_THEME) } ?: KmpThemeMode.System,
    )
    val themeMode: StateFlow<KmpThemeMode> = mutableThemeMode.asStateFlow()

    val endpoint: StateFlow<ApiEndpoint> get() = endpoints.current

    /** 构建时配置的后端。 */
    val defaultEndpoint: ApiEndpoint get() = buildDefault

    private val switching = Mutex()

    init {
        // 存下的地址每次都重新校验：规则变严之后，旧的不合规地址不再生效
        normalizeAddress(preferences.get(KEY_BASE_URL).orEmpty())?.let { saved ->
            endpoints.set(ApiEndpoint(saved, preferences.get(KEY_ENVIRONMENT).orEmpty()))
        }
    }

    fun setThemeMode(mode: KmpThemeMode) {
        mutableThemeMode.value = mode
        preferences.set(KEY_THEME, mode.name)
    }

    /** 换到 [option]。已经是它时返回 false，什么都不做。切换在后台完成，完成后 [endpoint] 才变。 */
    fun select(option: ApiHostOption): Boolean = switchTo(option.endpoint, option.name)

    /** 回到构建时配置的后端，并忘掉存下的选择。 */
    fun useBuildDefault(): Boolean = switchTo(buildDefault, DEFAULT_NAME)

    private fun switchTo(target: ApiEndpoint, name: String): Boolean {
        if (target == endpoints.current.value) return false
        background.launch {
            switching.withLock {
                // 顺序不能换：先结束会话，再换地址。登录凭证是原来那个环境发的，
                // 反过来的话，这中间发出的请求会把旧凭证带到新地址。不通知原环境的服务端，凭证自己会过期
                sessions.end(SessionChange.SignedOut)
                if (target == buildDefault) {
                    preferences.remove(KEY_BASE_URL)
                    preferences.remove(KEY_ENVIRONMENT)
                } else {
                    preferences.set(KEY_BASE_URL, target.baseUrl)
                    preferences.set(KEY_ENVIRONMENT, target.environment)
                }
                endpoints.set(target)
                messages.show(UiMessage.Resource(Res.string.dev_tools_switched, name))
            }
        }
        return true
    }

    companion object {
        private const val KEY_BASE_URL = "devTools.apiBaseUrl"
        private const val KEY_ENVIRONMENT = "devTools.apiEnvironment"
        private const val KEY_THEME = "devTools.themeMode"
        private const val DEFAULT_NAME = "build default"
        private const val FORBIDDEN = "@?#\\"

        /**
         * 解析构建配置里的域名列表：`名称=地址|环境标记;名称=地址`，环境标记可省略。
         * 认不出或地址不合规的项丢弃。
         */
        fun parseHosts(config: String): List<ApiHostOption> = config.split(';').mapNotNull { entry ->
            val name = entry.substringBefore('=', "").trim()
            val value = entry.substringAfter('=', "")
            val baseUrl = normalizeAddress(value.substringBefore('|')) ?: return@mapNotNull null
            val environment = value.substringAfter('|', "").trim()
            if (name.isEmpty()) null else ApiHostOption(name, ApiEndpoint(baseUrl, environment))
        }

        /**
         * 把配置或存下的地址整理成可用的接口地址：去掉首尾空格和末尾的斜杠。
         * 必须是 `https://` 加主机名（本机调试允许 `http://localhost`），否则返回 null。
         */
        fun normalizeAddress(input: String): String? {
            val address = input.trim().trimEnd('/')
            // 用户名、查询和片段都不该出现在接口地址里；`http://localhost:80@别的主机` 还会绕过下面的主机判断
            if (address.any { it.isWhitespace() || it in FORBIDDEN }) return null
            val host = address.substringAfter("://", "").substringBefore('/').substringBefore(':')
            val allowed = when {
                address.startsWith("https://") -> host.isNotEmpty()
                address.startsWith("http://") -> host == "localhost"
                else -> false
            }
            return address.takeIf { allowed }
        }
    }
}
