package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class EmailLoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
) {
    val canSubmit: Boolean get() = !loading && AuthValidation.isEmail(email) && password.isNotEmpty()

    // 避免密码进日志
    override fun toString(): String = "EmailLoginUiState(loading=$loading)"
}

/** 输入只留在内存里，不写进系统保存的状态。 */
internal class EmailLoginViewModel(
    private val repository: AuthRepository,
    private val messages: UiMessages,
) : ViewModel() {
    private val mutableState = MutableStateFlow(EmailLoginUiState())
    val state: StateFlow<EmailLoginUiState> = mutableState.asStateFlow()

    fun onEmailChange(value: String) = mutableState.update { it.copy(email = value) }

    fun onPasswordChange(value: String) = mutableState.update { it.copy(password = value) }

    /** 登录成功后由会话变化触发跳转，这里保持加载状态直到页面离开。 */
    fun submit() {
        val input = mutableState.value
        if (!input.canSubmit) return
        mutableState.update { it.copy(loading = true) }
        viewModelScope.launch {
            val result = repository.signIn(input.email, input.password)
            if (result is ApiResult.Success) return@launch
            mutableState.update { it.copy(loading = false) }
            messages.showFailure(result)
        }
    }
}
