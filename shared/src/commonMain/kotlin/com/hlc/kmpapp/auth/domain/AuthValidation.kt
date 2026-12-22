package com.hlc.kmpapp.auth.domain

/** 登录注册的输入规则，口径见登录 PRD 的「校验规则」。 */
internal object AuthValidation {
    /** 密码输入框最多能输入的位数。 */
    const val PASSWORD_MAX_LENGTH: Int = 32

    private val EMAIL = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** 首尾有空格也算无效，不替用户去掉。 */
    fun isEmail(value: String): Boolean = EMAIL.matches(value)
}
