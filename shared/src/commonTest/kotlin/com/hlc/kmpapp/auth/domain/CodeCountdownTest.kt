package com.hlc.kmpapp.auth.domain

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CodeCountdownTest {
    private var now = 1_000_000L
    private val countdown = CodeCountdown { now }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC1")
    fun countsDownFromSixtyOneSecondAtATime() {
        assertFalse(countdown.isRunning)

        countdown.start()

        assertEquals(60, countdown.remainingSeconds())
        for (elapsed in 1..59) {
            now += 1_000
            assertEquals(60 - elapsed, countdown.remainingSeconds())
            assertTrue(countdown.isRunning)
        }
    }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC2")
    fun finishesAfterSixtySeconds() {
        countdown.start()

        now += 59_999
        assertTrue(countdown.isRunning)
        now += 1

        assertEquals(0, countdown.remainingSeconds())
        assertFalse(countdown.isRunning)
    }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC6")
    fun followsTheClockWhenTimeJumps() {
        countdown.start()
        now += 20_000
        assertEquals(40, countdown.remainingSeconds())

        now += 15_000

        assertEquals(25, countdown.remainingSeconds())
    }

    @Test
    fun stopEndsItAndAClockSetBackStartsAFreshRound() {
        countdown.start()
        now -= 3_600_000
        assertEquals(60, countdown.remainingSeconds())
        now += 60_000
        assertFalse(countdown.isRunning, "不用等时钟追上原来的时间")
        countdown.start()

        countdown.stop()

        assertEquals(0, countdown.remainingSeconds())
    }
}
