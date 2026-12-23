package com.hlc.kmpapp.ui

import com.hlc.kmpapp.core.network.CaptchaHost
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 滑块验证页的开关。接口层要凭证时在这里挂起，界面看到 [active] 就弹出滑块页，用户完成或关闭后继续。
 *
 * @param url 滑块页的地址；为空表示没配置，直接当作用户关闭了它。
 */
internal class CaptchaController(val url: String) : CaptchaHost {
    private val pending = MutableStateFlow<CompletableDeferred<String?>?>(null)

    /** 有请求在等凭证，界面据此显示滑块页。 */
    val active: StateFlow<Any?> = pending.asStateFlow()

    /** 同一时间只会有一个请求进来，由 CaptchaGate 保证。 */
    override suspend fun requestTicket(): String? {
        if (url.isBlank()) return null
        val request = CompletableDeferred<String?>()
        pending.value = request
        try {
            return request.await()
        } finally {
            // 发请求的页面被关掉时这里也会走到，滑块页随之收起
            pending.compareAndSet(request, null)
        }
    }

    fun complete(ticket: String) {
        pending.value?.complete(ticket)
    }

    /** 用户关掉了滑块页。 */
    fun dismiss() {
        pending.value?.complete(null)
    }
}
