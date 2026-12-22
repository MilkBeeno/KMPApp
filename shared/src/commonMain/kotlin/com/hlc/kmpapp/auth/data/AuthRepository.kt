package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.ApiReply
import com.hlc.kmpapp.core.network.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 登录与退出流程：把接口调用和会话变化串起来。
 *
 * @param background 与页面无关的工作在这里跑，页面关掉也会做完。
 */
internal class AuthRepository(
    private val api: AuthApi,
    private val sessions: SessionManager,
    private val background: CoroutineScope,
) {
    suspend fun signIn(account: String, password: String, dialCode: Int = NO_DIAL_CODE): ApiResult<Unit> =
        establishFrom(api.loginByPassword(account, password, dialCode))

    /** 冷启动后在后台调用一次。网络失败或服务端出错都保留本地会话。 */
    suspend fun syncSession() {
        val origin = sessions.snapshot()
        if (origin.token == null) return
        val state = (api.signInState() as? ApiResult.Success)?.data ?: return
        if (!state.isLogin) return sessions.onSessionInvalid(origin.version)
        val profile = state.toProfile() ?: return
        sessions.refresh(origin.version, state.token?.takeIf { it.isNotBlank() }, profile)
    }

    /** 先退出本地，再通知服务端；通知失败不影响退出。 */
    fun signOut() {
        background.launch {
            val ended = sessions.end(SessionChange.SignedOut)
            if (ended != null) api.logout(ended.token)
        }
    }

    /** 登录接口成功还不算登录：要再取到登录状态，会话才建立。 */
    private suspend fun establishFrom(reply: ApiReply<LoginResult>): ApiResult<Unit> {
        val login = when (val result = reply.result) {
            is ApiResult.Success -> result.data
            is ApiResult.Failure -> return result
            ApiResult.NetworkError -> return ApiResult.NetworkError
        }
        // 浏览器读不到响应头里的 token，只能用响应体的
        val token = reply.issuedToken ?: login.user.token?.takeIf { it.isNotBlank() } ?: return unusable()
        return when (val result = api.signInState(token)) {
            is ApiResult.Success -> {
                val state = result.data
                val profile = state.toProfile()
                if (!state.isLogin || profile == null) return unusable()
                val session = Session(state.token?.takeIf { it.isNotBlank() } ?: token, profile)
                sessions.establish(session, SessionChange.SignedIn)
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
