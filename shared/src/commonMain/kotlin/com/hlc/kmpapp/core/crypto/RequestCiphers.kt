package com.hlc.kmpapp.core.crypto

import kotlin.io.encoding.Base64

/** 密码离开设备前的加密，密钥和 IV 都固定。 */
internal class PasswordCipher(key: String, iv: String) {
    private val keyBytes = key.encodeToByteArray()
    private val ivBytes = iv.encodeToByteArray()

    fun encrypt(password: String): String =
        Base64.encode(Des.encryptCbc(password.encodeToByteArray(), keyBytes, ivBytes))
}

/** 发送验证码请求里 `z` 字段的加密。IV 取随机串 [encrypt] 参数 `nonce` 的前 8 个字符，随请求一起发给服务端。 */
internal class CodeRequestCipher(key: String) {
    private val keyBytes = key.encodeToByteArray()

    fun encrypt(target: String, appInfo: String, timestamp: String, nonce: String): String {
        val plain = listOf(target, appInfo, timestamp).joinToString(SEPARATOR)
        return Base64.encode(
            Des.encryptCbc(plain.encodeToByteArray(), keyBytes, nonce.take(Des.BLOCK_SIZE).encodeToByteArray()),
        )
    }

    private companion object {
        const val SEPARATOR = "::fmfecode::"
    }
}
