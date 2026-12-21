package com.hlc.kmpapp.counter

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CounterTest {
    @Test
    @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")
    fun incrementFromZeroGivesOne() {
        assertEquals(1, Counter.increment(0))
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC1")
    fun resetGivesZero() {
        assertEquals(0, Counter.reset())
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC2")
    fun cannotResetAtZero() {
        assertFalse(Counter.canReset(0))
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC3")
    fun canResetAfterOneIncrement() {
        assertTrue(Counter.canReset(Counter.increment(0)))
    }
}
