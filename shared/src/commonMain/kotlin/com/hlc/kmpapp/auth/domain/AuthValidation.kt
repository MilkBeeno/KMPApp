package com.hlc.kmpapp.auth.domain

/** 登录注册的输入规则，口径见登录 PRD 的「校验规则」。 */
internal enum class UsernameError { Length, Characters }

internal enum class PasswordError { TooShort, TooLong, Characters }

internal object AuthValidation {
    /** 密码输入框最多能输入的位数。 */
    const val PASSWORD_MAX_LENGTH: Int = 32

    private val EMAIL = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** 首尾有空格也算无效，不替用户去掉。 */
    fun isEmail(value: String): Boolean = EMAIL.matches(value)

    /** 设置密码的长度规则：去掉首尾空格后 8–32 位。 */
    fun isPasswordLengthValid(value: String): Boolean = value.trim().length in PASSWORD_LENGTH

    /**
     * 设置密码的字符规则：只含可见的英文字符（不含空格），且数字、字母、符号里至少有两类。
     * 大小写算同一类，这是 followme 的实际判定，与它的文案不完全一致。
     */
    fun isPasswordCharactersValid(value: String): Boolean {
        if (value.isEmpty() || value.any { it !in VISIBLE_ASCII }) return false
        val kinds = listOf(value.any { it in '0'..'9' }, value.any(::isLetter), value.any { !isLetterOrDigit(it) })
        return kinds.count { it } >= 2
    }

    fun isPasswordValid(value: String): Boolean = isPasswordLengthValid(value) && isPasswordCharactersValid(value)

    /** 设置新密码时哪里不合规；合规时为 null。先看长度，再看字符。 */
    fun passwordError(value: String): PasswordError? {
        val length = value.trim().length
        return when {
            length < PASSWORD_LENGTH.first -> PasswordError.TooShort
            length > PASSWORD_LENGTH.last -> PasswordError.TooLong
            !isPasswordCharactersValid(value) -> PasswordError.Characters
            else -> null
        }
    }

    /** 用户名哪里不合规；合规时为 null。长度和字符都不对时报长度。 */
    fun usernameError(value: String): UsernameError? = when {
        value.length !in USERNAME_LENGTH -> UsernameError.Length
        value.any { !isLetterOrDigit(it) && it != '-' && it != '_' } -> UsernameError.Characters
        else -> null
    }

    const val USERNAME_MAX_LENGTH: Int = 30
    private val USERNAME_LENGTH = 3..USERNAME_MAX_LENGTH
    private val PASSWORD_LENGTH = 8..PASSWORD_MAX_LENGTH
    private val VISIBLE_ASCII = '!'..'~'

    private fun isLetter(char: Char) = char in 'a'..'z' || char in 'A'..'Z'
    private fun isLetterOrDigit(char: Char) = isLetter(char) || char in '0'..'9'
}
