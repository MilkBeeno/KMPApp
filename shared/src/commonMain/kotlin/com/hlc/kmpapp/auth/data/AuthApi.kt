package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.contract.AccountEndpoints
import com.hlc.kmpapp.contract.AuthEndpoints
import com.hlc.kmpapp.contract.CodeSource
import com.hlc.kmpapp.contract.EmailRegisterInput
import com.hlc.kmpapp.contract.ExistInput
import com.hlc.kmpapp.contract.GoogleLoginInput
import com.hlc.kmpapp.contract.LoginResult
import com.hlc.kmpapp.contract.PasswordAccountType
import com.hlc.kmpapp.contract.PasswordLoginInput
import com.hlc.kmpapp.contract.ResetPasswordInput
import com.hlc.kmpapp.contract.SendCodeInput
import com.hlc.kmpapp.contract.SignInState
import com.hlc.kmpapp.contract.VerifyCodeInput
import com.hlc.kmpapp.contract.VerifyPurpose
import com.hlc.kmpapp.core.crypto.CodeRequestCipher
import com.hlc.kmpapp.core.crypto.PasswordCipher
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.ApiReply
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.ClientInfo
import com.hlc.kmpapp.core.network.map
import com.hlc.kmpapp.core.network.request
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** 登录与会话接口，字段与路由直接复用 commonMain 的 Kotlin 契约。其余接口随各自的里程碑加入。 */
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
            nation = dialCode.toLong(),
        )
        return api.requestForReply(
            AuthEndpoints.loginByPassword.request(body),
            AuthEndpoints.loginByPassword.data,
        )
    }

    /** 用 Google 的凭证登录；这个 Google 账号没注册过时由服务端新建。 */
    suspend fun loginByGoogle(idToken: String, displayName: String): ApiReply<LoginResult> {
        val reply = api.requestForReply(
            AuthEndpoints.loginByGoogle.request(GoogleLoginInput(token = idToken, nickName = displayName)),
            AuthEndpoints.loginByGoogle.data,
        )
        return ApiReply(reply.result.map { LoginResult(it.user) }, reply.issuedToken)
    }

    /** @param token 会话建立前用它代替当前会话。 */
    suspend fun signInState(token: String? = null): ApiResult<SignInState> = api.request(
        AccountEndpoints.signInState.request(tokenOverride = token),
        AccountEndpoints.signInState.data,
    )

    /** 邮箱或手机号是否已被某个账号使用。 */
    suspend fun contactExists(contact: Contact): ApiResult<Boolean> {
        val request = when (contact) {
            is Contact.Email -> AuthEndpoints.exists.request(ExistInput(email = contact.address))
            is Contact.Phone ->
                AuthEndpoints.exists.request(ExistInput(mobile = contact.number, nation = contact.dialCode))
        }
        return api.request(request, AuthEndpoints.exists.data).map { it.flag }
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
            a = purpose,
            s = CodeSource.fromWire(client.platform.codeSource),
            v = nonce,
        )
        val request = AuthEndpoints.sendCode.request(body, com.hlc.kmpapp.contract.CodeQuery(target))
        return when (val result = api.request(request, AuthEndpoints.sendCode.data)) {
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
                VerifyCodeInput(email = "", mobile = contact.number, nation = contact.dialCode.toLongOrNull() ?: 0L, code = code)
        }
        val request = AuthEndpoints.verifyCode.request(body, com.hlc.kmpapp.contract.CodeQuery(contact.account))
        return when (val result = api.request(request, AuthEndpoints.verifyCode.data)) {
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
            AuthEndpoints.registerByEmail.request(body),
        )
    }

    /** 用验证码换来的凭证重设密码。响应里 `flag` 为 true 才算成功。 */
    suspend fun resetPassword(contact: Contact, password: String, ticket: String): ApiResult<Unit> {
        val cipher = passwordCipher ?: return ApiResult.NetworkError
        val body = ResetPasswordInput(
            account = contact.account,
            password = cipher.encrypt(password),
            type = if (contact is Contact.Email) PasswordAccountType.Email else PasswordAccountType.Mobile,
            ticket = ticket,
            nation = (contact as? Contact.Phone)?.dialCode?.toLongOrNull() ?: 0L,
        )
        val request = AuthEndpoints.resetPassword.request(body)
        return when (val result = api.request(request, AuthEndpoints.resetPassword.data)) {
            is ApiResult.Success -> if (result.data.flag) ApiResult.Success(Unit) else unusable()
            is ApiResult.Failure -> result
            ApiResult.NetworkError -> ApiResult.NetworkError
        }
    }

    /** 按来源 IP 判断的地区，返回它的电话区号；不是纯数字时当作没有。 */
    suspend fun regionDialCode(): ApiResult<String> = api.request(
        AuthEndpoints.regionInfo.request(),
        AuthEndpoints.regionInfo.data,
    ).map { info -> info.nation.orEmpty().takeIf { code -> code.all { it in '0'..'9' } }.orEmpty() }

    private fun unusable() = ApiResult.Failure(code = null, message = null)

    /** 本地会话已经清掉，所以要用记下的 [token] 通知服务端。 */
    suspend fun logout(token: String): ApiResult<Unit> = api.requestIgnoringData(
        AccountEndpoints.logout.request(tokenOverride = token),
    ).result

}
