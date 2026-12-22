package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.crypto.PasswordCipher
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.ApiJson
import com.hlc.kmpapp.core.network.ApiReply
import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.ClientInfo
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable

/** 登录与会话接口，字段以 `contract/` 为准。其余接口随各自的里程碑加入。 */
internal class AuthApi(
    private val api: ApiClient,
    private val client: ClientInfo,
    private val passwordCipher: PasswordCipher?,
) {
    /** @param dialCode 数字区号；邮箱登录传 0。 */
    suspend fun loginByPassword(account: String, password: String, dialCode: Int): ApiReply<LoginResult> {
        val cipher = passwordCipher ?: return ApiReply(ApiResult.NetworkError, issuedToken = null)
        val body = PasswordLoginInput(
            account = account,
            password = cipher.encrypt(password),
            platform = client.platform.loginPlatform,
            nation = dialCode,
        )
        return api.requestForReply(
            ApiRequest(
                HttpMethod.Post,
                "/api/next/c/user/auth/loginByPassword",
                body = ApiJson.encodeToString(PasswordLoginInput.serializer(), body),
            ),
            LoginResult.serializer(),
        )
    }

    /** @param token 会话建立前用它代替当前会话。 */
    suspend fun signInState(token: String? = null): ApiResult<SignInState> = api.request(
        ApiRequest(HttpMethod.Get, "/api/next/c/user/auth/signinStatusV1", tokenOverride = token),
        SignInState.serializer(),
    )

    /** 本地会话已经清掉，所以要用记下的 [token] 通知服务端。 */
    suspend fun logout(token: String): ApiResult<Unit> = api.requestIgnoringData(
        ApiRequest(HttpMethod.Post, "/api/next/c/user/auth/logout", tokenOverride = token),
    ).result
}

@Serializable
private class PasswordLoginInput(
    val account: String,
    val password: String,
    val platform: String,
    val nation: Int,
    val remember: Boolean = true,
)

@Serializable
internal class LoginResult(val user: LoginUser)

@Serializable
internal class LoginUser(val id: Long, val token: String? = null)

@Serializable
internal class SignInState(
    // 没有默认值：响应缺了它就按无法识别处理，不能当成已失效而清掉会话
    val isLogin: Boolean,
    val id: Long? = null,
    val token: String? = null,
    val nickname: String? = null,
    val avatar: String? = null,
    val mobile: String? = null,
    val nation: String? = null,
    val email: String? = null,
    val userServiceArea: String? = null,
) {
    /** 已登录却没有用户 ID 时返回 null。 */
    fun toProfile(): UserProfile? = if (id == null) null else UserProfile(
        id = id,
        nickname = nickname.orEmpty(),
        avatar = avatar.orEmpty(),
        mobile = mobile.orEmpty(),
        dialCode = nation.orEmpty(),
        email = email.orEmpty(),
        serviceArea = userServiceArea.orEmpty(),
    )
}
