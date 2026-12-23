package com.hlc.kmpapp.auth.domain

/** 用来登录、收验证码的联系方式。 */
internal sealed interface Contact {
    /** 接口里的账号：邮箱，或不带区号的手机号。 */
    val account: String
    val isValid: Boolean

    data class Email(val address: String) : Contact {
        override val account: String get() = address
        override val isValid: Boolean get() = AuthValidation.isEmail(address)

        // 避免邮箱进日志
        override fun toString(): String = "Email"
    }

    /** 号码格式由服务端判定，这里只要求区号和号码都不为空。 */
    data class Phone(val dialCode: String, val number: String) : Contact {
        override val account: String get() = number
        override val isValid: Boolean get() = dialCode.isNotBlank() && number.isNotBlank()

        // 避免手机号进日志
        override fun toString(): String = "Phone"

        companion object {
            /** 手机号只收数字，粘贴或自动填充带进来的加号、空格、横线都去掉。 */
            fun digitsOf(input: String): String = input.filter { it in '0'..'9' }
        }
    }
}
