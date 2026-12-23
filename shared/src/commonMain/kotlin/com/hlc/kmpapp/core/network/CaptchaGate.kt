package com.hlc.kmpapp.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 弹出滑块验证页。返回凭证；用户关闭时返回 null。 */
internal fun interface CaptchaHost {
    suspend fun requestTicket(): String?
}

/**
 * 保证同一时间只弹一个滑块。凭证是一次性的，所以多个请求同时被要求验证时逐个弹出；
 * 用户关掉其中一个，正在排队的请求也按关闭处理，不会接连再弹。
 */
internal class CaptchaGate(private val host: CaptchaHost) {
    private val mutex = Mutex()
    private val dismissals = MutableStateFlow(0)

    suspend fun requestTicket(): String? {
        val dismissalsBefore = dismissals.value
        return mutex.withLock {
            if (dismissals.value != dismissalsBefore) return@withLock null
            host.requestTicket().also { if (it == null) dismissals.value++ }
        }
    }
}
