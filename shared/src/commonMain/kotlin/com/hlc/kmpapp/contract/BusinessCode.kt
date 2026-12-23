package com.hlc.kmpapp.contract

import kotlinx.serialization.json.JsonNull

/** 失败 data 按原契约登记为 null；给用户展示的原因以服务端 message 为准。 */
internal enum class BusinessCode(val value: Int, val message: String) {
    NEED_CAPTCHA_TICKET(2_000_024, "Captcha ticket required."),
    SMS_CODE_INCORRECT(2_010_009, "Incorrect text message code."),
    SMS_CODE_EXPIRED(2_010_010, "Text message code expired."),
    TOO_FREQUENT(2_010_011, "Too frequent, try again in one minute."),
    TOKEN_INVALID(2_010_013, "Token is invalid."),
    EMAIL_CODE_INCORRECT(2_010_021, "Incorrect email code."),
    EMAIL_CODE_EXPIRED(2_010_022, "Email code expired."),
    CODE_DAILY_LIMIT(2_010_025, "Daily code limit reached."),
    CODE_IP_LIMIT(2_010_026, "Code limit for this IP reached."),
    CREDENTIALS_INCORRECT(2_010_028, "Incorrect account or password."),
    ACCOUNT_DISABLED(2_010_029, "Account is disabled."),
    EMAIL_EXISTS(23_003, "Email already exists."),
    PHONE_EXISTS(2_010_031, "Phone number already exists.");

    /** 原契约为每个已登记业务错误声明 null data。客户端仍允许服务端异常附加数据。 */
    val failureData get() = JsonNull.serializer()
}
