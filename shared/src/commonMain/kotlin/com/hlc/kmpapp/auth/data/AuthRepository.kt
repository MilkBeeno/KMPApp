package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.contract.LoginResult

import com.hlc.kmpapp.contract.VerifyPurpose

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.network.ApiReply
import com.hlc.kmpapp.core.network.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal sealed interface RegisterOutcome {
    data object SignedIn : RegisterOutcome

    /** 账号已经建好，但这次没登录上（如刚好断网）。凭证已用掉，只能去登录。 */
    data object RegisteredButSignedOut : RegisterOutcome

    class NotRegistered(val failure: ApiResult<*>) : RegisterOutcome
}

/**
 * 登录与退出流程：把接口调用和会话变化串起来。
 *
 * @param background 与页面无关的工作在这里跑，页面关掉也会做完。
 */
internal class AuthRepository(
    private val api: AuthApi,
    private val sessions: SessionManager,
    private val dialCodes: DialCodeStore,
    private val background: CoroutineScope,
) {
    suspend fun signIn(account: String, password: String, dialCode: Int = NO_DIAL_CODE): ApiResult<Unit> =
        when (val token = tokenFrom(api.loginByPassword(account, password, dialCode))) {
            is ApiResult.Success -> establish(token.data, SessionChange.SignedIn)
            is ApiResult.Failure -> token
            ApiResult.NetworkError -> ApiResult.NetworkError
        }

    suspend fun signInWithGoogle(granted: GoogleAuthorization.Granted): ApiResult<Unit> =
        when (val token = tokenFrom(api.loginByGoogle(granted.idToken, granted.displayName))) {
            is ApiResult.Success -> establish(token.data, SessionChange.SignedIn)
            is ApiResult.Failure -> token
            ApiResult.NetworkError -> ApiResult.NetworkError
        }

    /** 用手机号登录，成功后记住这次的区号，下次默认用它。 */
    suspend fun signInWithPhone(phone: Contact.Phone, password: String): ApiResult<Unit> {
        val dialCode = phone.dialCode.toIntOrNull() ?: return unusable()
        val result = signIn(phone.number, password, dialCode)
        if (result is ApiResult.Success) dialCodes.lastUsed = phone.dialCode
        return result
    }

    /** 手机号输入框默认的区号：上次登录成功用的；没有就按所在地区取；都没有为空，由用户自己选。 */
    suspend fun defaultDialCode(): String =
        dialCodes.lastUsed ?: (api.regionDialCode() as? ApiResult.Success)?.data.orEmpty()

    suspend fun emailExists(email: String): ApiResult<Boolean> = contactExists(Contact.Email(email))

    suspend fun contactExists(contact: Contact): ApiResult<Boolean> = api.contactExists(contact)

    suspend fun sendCode(contact: Contact, purpose: VerifyPurpose): ApiResult<Unit> = api.sendCode(
        target = contact.account,
        dialCode = (contact as? Contact.Phone)?.dialCode.orEmpty(),
        purpose = purpose,
    )

    /** 成功时返回注册或重设密码要用的一次性凭证。 */
    suspend fun verifyCode(contact: Contact, code: String): ApiResult<String> = api.verifyCode(contact, code)

    /** 重设密码成功后，本机不论原来登没登录都回到未登录，用新密码重新登录。 */
    suspend fun resetPassword(contact: Contact, password: String, ticket: String): ApiResult<Unit> {
        val result = api.resetPassword(contact, password, ticket)
        if (result is ApiResult.Success) sessions.end(SessionChange.PasswordReset)
        return result
    }

    /**
     * 注册并登录。注册接口不保证把 token 交给客户端（浏览器读不到响应头），
     * 拿不到时用刚设的密码登录一次。
     */
    suspend fun register(email: String, password: String, ticket: String): RegisterOutcome {
        val reply = api.registerByEmail(email, password, ticket)
        if (reply.result !is ApiResult.Success) return RegisterOutcome.NotRegistered(reply.result)
        // 从这里起账号已经建好，后面再失败也不能让用户重新注册
        val token = reply.issuedToken
            ?: (tokenFrom(api.loginByPassword(email, password, NO_DIAL_CODE)) as? ApiResult.Success)?.data
            ?: return RegisterOutcome.RegisteredButSignedOut
        return if (establish(token, SessionChange.Registered) is ApiResult.Success) {
            RegisterOutcome.SignedIn
        } else {
            RegisterOutcome.RegisteredButSignedOut
        }
    }

    /** 冷启动后在后台调用一次。网络失败或服务端出错都保留本地会话。 */
    suspend fun syncSession() {
        refreshSession()
    }

    /** 取最新的登录状态并更新本地会话。失败时本地会话不变；服务端说没登录时结束会话。 */
    suspend fun refreshSession(): ApiResult<Unit> {
        val origin = sessions.snapshot()
        if (origin.token == null) return unusable()
        val state = when (val result = api.signInState()) {
            is ApiResult.Success -> result.data
            is ApiResult.Failure -> return result
            ApiResult.NetworkError -> return ApiResult.NetworkError
        }
        if (!state.isLogin) {
            sessions.onSessionInvalid(origin.version)
            return unusable()
        }
        val profile = state.toProfile() ?: return unusable()
        sessions.refresh(origin.version, state.token?.takeIf { it.isNotBlank() }, profile)
        return ApiResult.Success(Unit)
    }

    /** 先退出本地，再通知服务端；通知失败不影响退出。 */
    fun signOut() {
        background.launch {
            val ended = sessions.end(SessionChange.SignedOut)
            if (ended != null) api.logout(ended.token)
        }
    }

    private fun tokenFrom(reply: ApiReply<LoginResult>): ApiResult<String> = when (val result = reply.result) {
        // 浏览器读不到响应头里的 token，只能用响应体的
        is ApiResult.Success ->
            (reply.issuedToken ?: result.data.user.token?.takeIf { it.isNotBlank() })
                ?.let { ApiResult.Success(it) } ?: unusable()
        is ApiResult.Failure -> result
        ApiResult.NetworkError -> ApiResult.NetworkError
    }

    /** 登录、注册接口成功还不算登录：要再取到登录状态，会话才建立。 */
    private suspend fun establish(token: String, reason: SessionChange): ApiResult<Unit> {
        return when (val result = api.signInState(token)) {
            is ApiResult.Success -> {
                val state = result.data
                val profile = state.toProfile()
                if (!state.isLogin || profile == null) return unusable()
                val session = Session(state.token?.takeIf { it.isNotBlank() } ?: token, profile)
                sessions.establish(session, reason)
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> result
            ApiResult.NetworkError -> ApiResult.NetworkError
        }
    }

    private fun unusable() = ApiResult.Failure(code = null, message = null)

    private companion object {
        const val NO_DIAL_CODE = 0
    }
}
