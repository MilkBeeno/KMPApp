package com.hlc.kmpapp

import kotlin.test.Test
import kotlin.test.assertTrue

class PlatformTest {
    @Test
    fun platformIdentifiesCurrentRuntime() {
        assertTrue(platformName().isNotBlank())
    }
}
