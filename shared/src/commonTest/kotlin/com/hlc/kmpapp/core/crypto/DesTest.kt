package com.hlc.kmpapp.core.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** 期望值是公开的标准向量，或由 JVM 的 javax.crypto 算出（见 DesJvmComparisonTest）。 */
@OptIn(ExperimentalStdlibApi::class)
class DesTest {
    @Test
    fun matchesPublishedSingleBlockVectors() {
        assertFirstBlock(key = "133457799bbcdff1", plain = "0123456789abcdef", expected = "85e813540f0ab405")
        assertFirstBlock(key = "0e329232ea6d0d73", plain = "8787878787878787", expected = "0000000000000000")
    }

    @Test
    fun fullBlockInputGetsAWholePaddingBlock() {
        val encrypted = Des.encryptCbc(ByteArray(8), ByteArray(8) { 1 }, ByteArray(8))
        assertEquals(16, encrypted.size)
    }

    private fun assertFirstBlock(key: String, plain: String, expected: String) {
        // IV 全零时，CBC 的第一块等于单块加密
        val encrypted = Des.encryptCbc(plain.hexToByteArray(), key.hexToByteArray(), ByteArray(8))
        assertContentEquals(expected.hexToByteArray(), encrypted.copyOf(8))
    }
}
