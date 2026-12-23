package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.GoogleAuthorization
import com.hlc.kmpapp.auth.data.GoogleAuthorizer
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Google 登录：先授权，再用拿到的凭证登录。邮箱登录页和注册方式页共用。 */
internal class GoogleLoginViewModel(
    private val authorizer: GoogleAuthorizer,
    private val repository: AuthRepository,
    private val messages: UiMessages,
) : ViewModel() {
    private val mutableLoading = MutableStateFlow(false)

    /** 从点下按钮到有结果为止；登录成功后保持，直到页面离开。 */
    val loading: StateFlow<Boolean> = mutableLoading.asStateFlow()

    fun start() {
        if (!mutableLoading.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            val result: ApiResult<Unit>? = when (val authorization = authorize()) {
                is GoogleAuthorization.Granted -> repository.signInWithGoogle(authorization)
                // 用户自己取消的，不提示
                GoogleAuthorization.Cancelled -> null
                GoogleAuthorization.Failed -> ApiResult.NetworkError
            }
            if (result is ApiResult.Success) return@launch
            mutableLoading.value = false
            if (result != null) messages.showFailure(result)
        }
    }

    /** 各端的授权界面出了意外也只算没授权成，不能让应用崩掉。 */
    private suspend fun authorize(): GoogleAuthorization = try {
        authorizer.authorize()
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
        GoogleAuthorization.Failed
    }
}
