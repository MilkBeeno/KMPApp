package com.hlc.kmpapp.auth.domain

/**
 * 重发验证码的倒计时。按真实时间算，不靠计数器：应用退到后台再回来，剩余秒数仍然是对的。
 *
 * @param now 当前时间的毫秒数。
 */
internal class CodeCountdown(private val now: () -> Long) {
    private var endsAt: Long? = null

    val isRunning: Boolean get() = remainingSeconds() > 0

    fun start() {
        endsAt = now() + SECONDS * MILLIS_PER_SECOND
    }

    fun stop() {
        endsAt = null
    }

    /** 还要等多少秒，向上取整；没在倒计时为 0。 */
    fun remainingSeconds(): Int {
        var remaining = (endsAt ?: return 0) - now()
        if (remaining > SECONDS * MILLIS_PER_SECOND) {
            // 系统时间被调回去了：从现在起重新数一轮，不让用户等到时钟追上
            start()
            remaining = SECONDS * MILLIS_PER_SECOND
        }
        return ((remaining + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).coerceAtLeast(0).toInt()
    }

    companion object {
        const val SECONDS: Int = 60
        private const val MILLIS_PER_SECOND = 1_000L
    }
}
