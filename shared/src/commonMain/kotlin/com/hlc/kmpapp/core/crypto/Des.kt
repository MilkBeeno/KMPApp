@file:Suppress("MagicNumber")

package com.hlc.kmpapp.core.crypto

/**
 * DES/CBC/PKCS5Padding 加密。
 *
 * DES 早已不安全，这里只为兼容后端现有协议，不要用在别处。三端没有共同的系统实现
 * （浏览器的 Web Crypto 不提供 DES），所以按 FIPS 46-3 写成纯 Kotlin。
 */
internal object Des {
    const val BLOCK_SIZE: Int = 8

    fun encryptCbc(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        require(key.size == BLOCK_SIZE) { "DES 密钥必须是 $BLOCK_SIZE 字节" }
        require(iv.size == BLOCK_SIZE) { "DES IV 必须是 $BLOCK_SIZE 字节" }
        val roundKeys = roundKeys(key.toBits())
        val padding = BLOCK_SIZE - data.size % BLOCK_SIZE
        val padded = data.copyOf(data.size + padding).also { it.fill(padding.toByte(), data.size) }
        val output = ByteArray(padded.size)
        var previous = iv.toBits()
        for (offset in padded.indices step BLOCK_SIZE) {
            previous = encryptBlock(padded.toBits(offset) xor previous, roundKeys)
            previous.writeTo(output, offset)
        }
        return output
    }

    private fun encryptBlock(block: Long, roundKeys: LongArray): Long {
        val permuted = permute(block, 64, INITIAL_PERMUTATION)
        var left = permuted ushr 32
        var right = permuted and MASK_32
        for (roundKey in roundKeys) {
            val next = left xor feistel(right, roundKey)
            left = right
            right = next
        }
        // 最后一轮不交换左右两半，所以这里右半在前
        return permute((right shl 32) or left, 64, FINAL_PERMUTATION)
    }

    private fun feistel(half: Long, roundKey: Long): Long {
        val mixed = permute(half, 32, EXPANSION) xor roundKey
        var substituted = 0L
        for (box in 0 until 8) {
            val six = ((mixed ushr (42 - box * 6)) and 0x3F).toInt()
            val row = ((six ushr 4) and 2) or (six and 1)
            val column = (six ushr 1) and 0xF
            substituted = (substituted shl 4) or S_BOXES[box][row * 16 + column].toLong()
        }
        return permute(substituted, 32, ROUND_PERMUTATION)
    }

    private fun roundKeys(key: Long): LongArray {
        val selected = permute(key, 64, KEY_CHOICE_1)
        var c = selected ushr 28
        var d = selected and MASK_28
        return LongArray(KEY_SHIFTS.size) { round ->
            c = rotateLeft28(c, KEY_SHIFTS[round])
            d = rotateLeft28(d, KEY_SHIFTS[round])
            permute((c shl 28) or d, 56, KEY_CHOICE_2)
        }
    }

    private fun rotateLeft28(value: Long, count: Int): Long =
        ((value shl count) or (value ushr (28 - count))) and MASK_28

    /** 表里的位置从 1 开始、从最高位数起，与标准文档一致。 */
    private fun permute(input: Long, inputBits: Int, table: IntArray): Long =
        table.fold(0L) { output, position -> (output shl 1) or ((input ushr (inputBits - position)) and 1L) }

    private fun ByteArray.toBits(offset: Int = 0): Long =
        (0 until BLOCK_SIZE).fold(0L) { bits, index -> (bits shl 8) or (this[offset + index].toLong() and 0xFF) }

    private fun Long.writeTo(target: ByteArray, offset: Int) {
        for (index in 0 until BLOCK_SIZE) target[offset + index] = (this ushr (56 - index * 8)).toByte()
    }

    private const val MASK_32 = 0xFFFFFFFFL
    private const val MASK_28 = 0xFFFFFFFL

    private val INITIAL_PERMUTATION = intArrayOf(
        58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4,
        62, 54, 46, 38, 30, 22, 14, 6, 64, 56, 48, 40, 32, 24, 16, 8,
        57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3,
        61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7,
    )
    private val FINAL_PERMUTATION = intArrayOf(
        40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31,
        38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29,
        36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
        34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25,
    )
    private val EXPANSION = intArrayOf(
        32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 9, 8, 9, 10, 11, 12, 13, 12, 13, 14, 15, 16, 17,
        16, 17, 18, 19, 20, 21, 20, 21, 22, 23, 24, 25, 24, 25, 26, 27, 28, 29, 28, 29, 30, 31, 32, 1,
    )
    private val ROUND_PERMUTATION = intArrayOf(
        16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
        2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25,
    )
    private val KEY_CHOICE_1 = intArrayOf(
        57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18, 10, 2, 59, 51, 43, 35, 27, 19, 11, 3, 60, 52, 44, 36,
        63, 55, 47, 39, 31, 23, 15, 7, 62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37, 29, 21, 13, 5, 28, 20, 12, 4,
    )
    private val KEY_CHOICE_2 = intArrayOf(
        14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10, 23, 19, 12, 4, 26, 8, 16, 7, 27, 20, 13, 2,
        41, 52, 31, 37, 47, 55, 30, 40, 51, 45, 33, 48, 44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32,
    )
    private val KEY_SHIFTS = intArrayOf(1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
    private val S_BOXES = arrayOf(
        intArrayOf(
            14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7, 0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
            4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0, 15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13,
        ),
        intArrayOf(
            15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10, 3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
            0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15, 13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9,
        ),
        intArrayOf(
            10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8, 13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
            13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7, 1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12,
        ),
        intArrayOf(
            7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15, 13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
            10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4, 3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14,
        ),
        intArrayOf(
            2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9, 14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
            4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14, 11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3,
        ),
        intArrayOf(
            12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11, 10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
            9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6, 4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13,
        ),
        intArrayOf(
            4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1, 13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
            1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2, 6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12,
        ),
        intArrayOf(
            13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7, 1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
            7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8, 2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11,
        ),
    )
}
