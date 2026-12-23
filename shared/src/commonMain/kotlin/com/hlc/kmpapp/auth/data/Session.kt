package com.hlc.kmpapp.auth.data

import kotlinx.serialization.Serializable

/** 登录用户的资料。[mobile] 不带区号，空字符串表示未绑定；[email] 同理。 */
@Serializable
internal data class UserProfile(
    val id: Long,
    val nickname: String = "",
    val avatar: String = "",
    val mobile: String = "",
    val dialCode: String = "",
    val email: String = "",
    val serviceArea: String = "",
)

@Serializable
internal data class Session(val token: String, val user: UserProfile) {
    // 避免 token 与个人资料进日志
    override fun toString(): String = "Session(userId=${user.id})"
}

/** 会话为什么变化。去向由它决定，不由「有没有会话」决定。 */
internal enum class SessionChange {
    SignedIn,
    Registered,
    SignedOut,
    PasswordChanged,
    PasswordReset,
    AccountDeleted,
    Expired,
}
