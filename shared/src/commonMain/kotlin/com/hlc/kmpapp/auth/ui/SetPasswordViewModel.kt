package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.RegisterOutcome
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.register_done_sign_in
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SetPasswordUiState(val password: String = "", val loading: Boolean = false) {
    val lengthValid: Boolean get() = AuthValidation.isPasswordLengthValid(password)
    val charactersValid: Boolean get() = AuthValidation.isPasswordCharactersValid(password)
    val canSubmit: Boolean get() = lengthValid && charactersValid && !loading

    // 避免密码进日志
    override fun toString(): String = "SetPasswordUiState(loading=$loading)"
}

/** 注册和找回密码的最后一步，做哪一样由 [VerifiedContact.purpose] 决定。 */
internal class SetPasswordViewModel(
    private val repository: AuthRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
    private val pending: VerifiedContactHolder,
    private val verified: VerifiedContact,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SetPasswordUiState())
    val state: StateFlow<SetPasswordUiState> = mutableState.asStateFlow()

    fun onPasswordChange(value: String) = mutableState.update { it.copy(password = value) }

    /** 成功后由会话变化带去下一页，这里保持加载状态直到页面离开。 */
    fun submit() {
        val input = mutableState.value.takeIf { it.canSubmit } ?: return
        mutableState.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (verified.purpose) {
                PasswordSetupPurpose.Register -> register(input.password)
                PasswordSetupPurpose.Reset -> reset(input.password)
            }
        }
    }

    private suspend fun register(password: String) {
        when (val outcome = repository.register(verified.contact.account, password, verified.ticket)) {
            RegisterOutcome.SignedIn -> pending.value = null
            RegisterOutcome.RegisteredButSignedOut -> {
                pending.value = null
                messages.show(UiMessage.Resource(Res.string.register_done_sign_in))
                navigator.resetTo(listOf(AppRoute.Welcome, AppRoute.EmailLogin))
            }
            is RegisterOutcome.NotRegistered -> failed(outcome.failure)
        }
    }

    /** 成功后由会话变化带回欢迎页，用新密码重新登录。 */
    private suspend fun reset(password: String) {
        val result = repository.resetPassword(verified.contact, password, verified.ticket)
        if (result is ApiResult.Success) pending.value = null else failed(result)
    }

    private fun failed(result: ApiResult<*>) {
        mutableState.update { it.copy(loading = false) }
        messages.showFailure(result)
    }

    /** 离开这一页（含返回）凭证就作废，不留在内存里。 */
    override fun onCleared() {
        if (pending.value === verified) pending.value = null
    }
}
