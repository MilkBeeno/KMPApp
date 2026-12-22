package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.RegisterOutcome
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

/** 注册的最后一步。找回密码也用这一页，随找回功能加入。 */
internal class SetPasswordViewModel(
    private val repository: AuthRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
    private val pending: PendingRegistrationHolder,
    private val registration: PendingRegistration,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SetPasswordUiState())
    val state: StateFlow<SetPasswordUiState> = mutableState.asStateFlow()

    fun onPasswordChange(value: String) = mutableState.update { it.copy(password = value) }

    /** 注册成功后由会话变化带去完善资料页，这里保持加载状态直到页面离开。 */
    fun submit() {
        val input = mutableState.value.takeIf { it.canSubmit } ?: return
        mutableState.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (val outcome = repository.register(registration.email, input.password, registration.ticket)) {
                RegisterOutcome.SignedIn -> pending.value = null
                RegisterOutcome.RegisteredButSignedOut -> {
                    pending.value = null
                    messages.show(UiMessage.Resource(Res.string.register_done_sign_in))
                    navigator.resetTo(listOf(AppRoute.Welcome, AppRoute.EmailLogin))
                }
                is RegisterOutcome.NotRegistered -> {
                    mutableState.update { it.copy(loading = false) }
                    messages.showFailure(outcome.failure)
                }
            }
        }
    }

    /** 离开这一页（含返回）凭证就作废，不留在内存里。 */
    override fun onCleared() {
        if (pending.value === registration) pending.value = null
    }
}
