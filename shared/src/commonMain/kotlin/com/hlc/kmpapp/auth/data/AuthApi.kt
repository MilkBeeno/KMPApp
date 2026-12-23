package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.crypto.CodeRequestCipher
import com.hlc.kmpapp.core.crypto.PasswordCipher
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.ApiJson
import com.hlc.kmpapp.core.network.ApiReply
import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.ClientInfo
import com.hlc.kmpapp.core.network.map
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationStrategy
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** 登录与会话接口，字段以 `contract/` 为准。其余接口随各自的里程碑加入。 */
internal class AuthApi(
    private val api: ApiClient,
    private val client: ClientInfo,
    private val passwordCipher: PasswordCipher?,
    private val codeCipher: CodeRequestCipher?,
    private val now: () -> Long,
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

    /** 用 Google 的凭证登录；这个 Google 账号没注册过时由服务端新建。 */
    suspend fun loginByGoogle(idToken: String, displayName: String): ApiReply<LoginResult> = api.requestForReply(
        post(
            "/api/next/c/user/third/appThirdLogin",
            GoogleLoginInput.serializer(),
            GoogleLoginInput(token = idToken, nickName = displayName),
        ),
        LoginResult.serializer(),
    )

    /** @param token 会话建立前用它代替当前会话。 */
    suspend fun signInState(token: String? = null): ApiResult<SignInState> = api.request(
        ApiRequest(HttpMethod.Get, "/api/next/c/user/auth/signinStatusV1", tokenOverride = token),
        SignInState.serializer(),
    )

    /** 邮箱或手机号是否已被某个账号使用。 */
    suspend fun contactExists(contact: Contact): ApiResult<Boolean> {
        val request = when (contact) {
            is Contact.Email -> post(EXISTS_PATH, ExistInput.serializer(), ExistInput(contact.address))
            is Contact.Phone ->
                post(EXISTS_PATH, PhoneExistInput.serializer(), PhoneExistInput(contact.number, contact.dialCode))
        }
        return api.request(request, FlagResult.serializer()).map { it.flag }
    }

    /**
     * 发送验证码。
     *
     * @param target 收码的邮箱，或不带区号的手机号。
     * @param dialCode 手机号的区号；邮箱传空字符串。
     */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun sendCode(target: String, dialCode: String, purpose: VerifyPurpose): ApiResult<Unit> {
        val cipher = codeCipher ?: return ApiResult.NetworkError
        val timestamp = now().toString()
        // 每次请求换一个随机串，它的前 8 个字符是加密的 IV
        val nonce = Uuid.random().toString()
        val body = SendCodeInput(
            z = cipher.encrypt(target, client.appInfo, timestamp, nonce),
            x = dialCode,
            w = client.deviceId,
            u = timestamp,
            a = purpose.action,
            s = client.platform.codeSource,
            v = nonce,
        )
        val request = post("/api/next/c/auth/action/code", SendCodeInput.serializer(), body, mapOf("m" to target))
        return when (val result = api.request(request, SendCodeResult.serializer())) {
            is ApiResult.Success -> if (result.data.isOk) ApiResult.Success(Unit) else unusable()
            is ApiResult.Failure -> result
            ApiResult.NetworkError -> ApiResult.NetworkError
        }
    }

    /** 校验验证码，成功时返回一次性凭证。邮箱和手机号只填用到的那个，另一个传空。 */
    suspend fun verifyCode(contact: Contact, code: String): ApiResult<String> {
        val body = when (contact) {
            is Contact.Email -> VerifyCodeInput(email = contact.address, mobile = "", nation = 0, code = code)
            is Contact.Phone ->
                VerifyCodeInput(email = "", mobile = contact.number, nation = contact.dialCode.toIntOrNull() ?: 0, code = code)
        }
        val request = post(
            "/api/next/c/auth/action/code/verify", VerifyCodeInput.serializer(), body, mapOf("m" to contact.account),
        )
        return when (val result = api.request(request, VerifyCodeResult.serializer())) {
            is ApiResult.Success -> {
                val ticket = result.data.ticket
                if (result.data.flag && !ticket.isNullOrBlank()) ApiResult.Success(ticket) else unusable()
            }
            is ApiResult.Failure -> result
            ApiResult.NetworkError -> ApiResult.NetworkError
        }
    }

    /** 用户名由服务端生成，所以 `nickName` 传空。响应体不读取，资料以登录状态接口为准。 */
    suspend fun registerByEmail(email: String, password: String, ticket: String): ApiReply<Unit> {
        val cipher = passwordCipher ?: return ApiReply(ApiResult.NetworkError, issuedToken = null)
        val body = EmailRegisterInput(
            email = email,
            password = cipher.encrypt(password),
            ticket = ticket,
            platform = client.platform.loginPlatform,
            source = client.platform.registerSource,
        )
        return api.requestIgnoringData(
            post("/api/next/c/user/v2/auth/register/email", EmailRegisterInput.serializer(), body),
        )
    }

    /** 用验证码换来的凭证重设密码。响应里 `flag` 为 true 才算成功。 */
    suspend fun resetPassword(contact: Contact, password: String, ticket: String): ApiResult<Unit> {
        val cipher = passwordCipher ?: return ApiResult.NetworkError
        val body = ResetPasswordInput(
            account = contact.account,
            password = cipher.encrypt(password),
            type = if (contact is Contact.Email) "email" else "mobile",
            ticket = ticket,
            nation = (contact as? Contact.Phone)?.dialCode?.toIntOrNull() ?: 0,
        )
        val request = post("/api/next/c/user/user/passwordNew", ResetPasswordInput.serializer(), body)
        return when (val result = api.request(request, FlagResult.serializer())) {
            is ApiResult.Success -> if (result.data.flag) ApiResult.Success(Unit) else unusable()
            is ApiResult.Failure -> result
            ApiResult.NetworkError -> ApiResult.NetworkError
        }
    }

    /** 按来源 IP 判断的地区，返回它的电话区号；不是纯数字时当作没有。 */
    suspend fun regionDialCode(): ApiResult<String> = api.request(
        ApiRequest(HttpMethod.Get, "/api/next/c/aggregate/region/getRegionInfo"),
        RegionInfo.serializer(),
    ).map { info -> info.nation.orEmpty().takeIf { code -> code.all { it in '0'..'9' } }.orEmpty() }

    private fun <T> post(
        path: String,
        serializer: SerializationStrategy<T>,
        body: T,
        query: Map<String, String> = emptyMap(),
    ) = ApiRequest(HttpMethod.Post, path, query, ApiJson.encodeToString(serializer, body))

    private fun unusable() = ApiResult.Failure(code = null, message = null)

    /** 本地会话已经清掉，所以要用记下的 [token] 通知服务端。 */
    suspend fun logout(token: String): ApiResult<Unit> = api.requestIgnoringData(
        ApiRequest(HttpMethod.Post, "/api/next/c/user/auth/logout", tokenOverride = token),
    ).result

    private companion object {
        const val EXISTS_PATH = "/api/next/c/user/v2/user/exist"
    }
}

@Serializable
private class PasswordLoginInput(
    val account: String,
    val password: String,
    val platform: String,
    val nation: Int,
    val remember: Boolean = true,
)

/** 验证码用途，值是接口的 `a` 字段。 */
internal enum class VerifyPurpose(val action: String) {
    Register("register"),
    ResetPassword("reset"),
    VerifyIdentity("verify"),
    BindContact("tobind"),
    ChangeContact("update"),
}

@Serializable
private class GoogleLoginInput(val token: String, val nickName: String, val platform: String = "google")

@Serializable
private class ExistInput(val email: String)

@Serializable
private class PhoneExistInput(val mobile: String, val nation: String)

/** 多个接口共用的结果：检查是否存在时 true 表示已存在，其余接口 true 表示成功。 */
@Serializable
internal class FlagResult(val flag: Boolean = false)

/** 字段名是接口规定的单个字母，含义见 `contract/` 的 SendCodeInput。 */
@Serializable
private class SendCodeInput(
    val z: String,
    val x: String,
    val w: String,
    val u: String,
    val a: String,
    val s: String,
    val v: String,
    val t: String = "text",
)

@Serializable
private class SendCodeResult(val isOk: Boolean = false)

@Serializable
private class VerifyCodeInput(val email: String, val mobile: String, val nation: Int, val code: String)

@Serializable
private class ResetPasswordInput(
    val account: String,
    val password: String,
    val type: String,
    val ticket: String,
    val nation: Int,
)

@Serializable
private class RegionInfo(val nation: String? = null)

@Serializable
private class VerifyCodeResult(val flag: Boolean = false, val ticket: String? = null)

@Serializable
private class EmailRegisterInput(
    val email: String,
    val password: String,
    val ticket: String,
    val platform: String,
    val source: String,
    val nickName: String = "",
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
