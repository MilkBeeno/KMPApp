package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class PhoneLoginUiState(
    val dialCode: String = "",
    val phone: String = "",
    val password: String = "",
    val loading: Boolean = false,
) {
    val contact: Contact.Phone get() = Contact.Phone(dialCode, phone)
    val canSubmit: Boolean get() = !loading && contact.isValid && password.isNotEmpty()

    // 避免手机号和密码进日志
    override fun toString(): String = "PhoneLoginUiState(loading=$loading)"
}

internal class PhoneLoginViewModel(
    private val repository: AuthRepository,
    private val messages: UiMessages,
) : ViewModel() {
    private val mutableState = MutableStateFlow(PhoneLoginUiState())
    val state: StateFlow<PhoneLoginUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val dialCode = repository.defaultDialCode()
            // 取回来之前用户已经自己选了，就不覆盖
            mutableState.update { if (it.dialCode.isEmpty()) it.copy(dialCode = dialCode) else it }
        }
    }

    fun onDialCodeChange(value: String) = mutableState.update { it.copy(dialCode = value) }

    fun onPhoneChange(value: String) = mutableState.update { it.copy(phone = Contact.Phone.digitsOf(value)) }

    fun onPasswordChange(value: String) = mutableState.update { it.copy(password = value) }

    /** 登录成功后由会话变化触发跳转，这里保持加载状态直到页面离开。 */
    fun submit() {
        val input = mutableState.value.takeIf { it.canSubmit } ?: return
        mutableState.update { it.copy(loading = true) }
        viewModelScope.launch {
            val result = repository.signInWithPhone(input.contact, input.password)
            if (result is ApiResult.Success) return@launch
            mutableState.update { it.copy(loading = false) }
            messages.showFailure(result)
        }
    }
}
