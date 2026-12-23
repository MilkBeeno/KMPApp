package com.hlc.kmpapp.core.crypto

import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** 与 JVM 自带的 DES 对比。密钥都是测试专用的随机值。 */
class DesJvmComparisonTest {
    @Test
    fun matchesJvmForRandomInputsOfEveryLength() {
        val random = Random(20261222)
        repeat(300) { round ->
            val key = random.nextBytes(8)
            val iv = random.nextBytes(8)
            val data = random.nextBytes(round % 40)
            assertContentEquals(jvmEncrypt(data, key, iv), Des.encryptCbc(data, key, iv), "长度 ${data.size}")
        }
    }

    @Test
    fun ciphersMatchTheFollowmeAlgorithm() {
        val password = PasswordCipher("testkey1", "testiv01").encrypt("abc123中")
        assertEquals(jvmBase64("abc123中", "testkey1", "testiv01"), password)

        val request = CodeRequestCipher("testkey2").encrypt("a@b.com", "1.0;3", "1700000000000", "0123456789ab")
        assertEquals(jvmBase64("a@b.com::fmfecode::1.0;3::fmfecode::1700000000000", "testkey2", "01234567"), request)
    }

    private fun jvmBase64(text: String, key: String, iv: String): String =
        Base64.getEncoder().encodeToString(jvmEncrypt(text.toByteArray(), key.toByteArray(), iv.toByteArray()))

    private fun jvmEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray =
        Cipher.getInstance("DES/CBC/PKCS5Padding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "DES"), IvParameterSpec(iv))
            doFinal(data)
        }
}
