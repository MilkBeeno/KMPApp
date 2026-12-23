package com.hlc.kmpapp.auth.data

/** 用户在 Google 授权界面上的结果。 */
internal sealed interface GoogleAuthorization {
    /** @property displayName Google 账号的显示名，服务端新建账号时用作昵称，可以为空。 */
    class Granted(val idToken: String, val displayName: String) : GoogleAuthorization

    data object Cancelled : GoogleAuthorization

    /** 授权没完成，也不是用户取消的（如设备上没有 Google 服务）。 */
    data object Failed : GoogleAuthorization
}

/** 打开 Google 的授权界面。各端的实现等拿到客户端 ID 后接入，见登录 PRD 的 Q-GOOGLE-CLIENT。 */
internal fun interface GoogleAuthorizer {
    suspend fun authorize(): GoogleAuthorization
}
