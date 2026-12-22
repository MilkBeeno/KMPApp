package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.domain.CodeCountdown
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 「发送验证码」按钮的状态：没发过、倒计时中、可以重发。注册和找回密码共用。
 *
 * @param onChange 状态可能变了，让页面重新读一次 [state]。
 */
internal class CodeSender(
    private val scope: CoroutineScope,
    now: () -> Long,
    private val onChange: () -> Unit,
) {
    private val countdown = CodeCountdown(now)
    private var hasSent = false
    private var ticker: Job? = null

    val state: KmpCodeSendState
        get() {
            val seconds = countdown.remainingSeconds()
            return when {
                seconds > 0 -> KmpCodeSendState.Counting(seconds)
                hasSent -> KmpCodeSendState.Resend
                else -> KmpCodeSendState.Ready
            }
        }

    /** 请求发出去就开始倒计时。 */
    fun started() {
        hasSent = true
        countdown.start()
        if (ticker?.isActive != true) {
            ticker = scope.launch {
                while (countdown.isRunning) {
                    onChange()
                    delay(TICK_MS)
                }
                onChange()
            }
        }
    }

    /** 没发出去，或收码的邮箱、手机号变得无效：停下，可以马上重发。 */
    fun stop() {
        countdown.stop()
    }

    /** 回到没发过的状态，换一种验证方式时用。 */
    fun reset() {
        countdown.stop()
        hasSent = false
    }

    private companion object {
        /** 比一秒短，秒数才不会跳着走。 */
        const val TICK_MS = 250L
    }
}
