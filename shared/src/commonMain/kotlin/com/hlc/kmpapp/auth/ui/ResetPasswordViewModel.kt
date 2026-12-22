package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.VerifyPurpose
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.designsystem.components.KMP_CODE_LENGTH
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class ResetPasswordUiState(
    val viaPhone: Boolean = false,
    val email: String = "",
    val dialCode: String = "",
    val phone: String = "",
    val code: String = "",
    val sendState: KmpCodeSendState = KmpCodeSendState.Ready,
    val sending: Boolean = false,
    val verifying: Boolean = false,
) {
    val contact: Contact get() = if (viaPhone) Contact.Phone(dialCode, phone) else Contact.Email(email)
    val canSend: Boolean get() = contact.isValid && !sending && sendState !is KmpCodeSendState.Counting
    val canVerify: Boolean get() = contact.isValid && code.length == KMP_CODE_LENGTH && !verifying

    // 避免账号和验证码进日志
    override fun toString(): String = "ResetPasswordUiState(viaPhone=$viaPhone, sendState=$sendState)"
}

/** 找回密码的第一步：用邮箱或手机号收验证码，证明账号是自己的。 */
internal class ResetPasswordViewModel(
    private val repository: AuthRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
    private val pending: VerifiedContactHolder,
    now: () -> Long,
) : ViewModel() {
    private val sender = CodeSender(viewModelScope, now) { mutableState.update { it.copy(sendState = sendState()) } }
    private val mutableState = MutableStateFlow(ResetPasswordUiState())
    val state: StateFlow<ResetPasswordUiState> = mutableState.asStateFlow()

    /** 默认区号，和手机登录页的取法一样；只在第一次切到手机验证时取。 */
    private var defaultDialCode: String? = null

    fun onEmailChange(value: String) = edit { it.copy(email = value) }

    fun onDialCodeChange(value: String) = edit { it.copy(dialCode = value) }

    fun onPhoneChange(value: String) = edit { it.copy(phone = Contact.Phone.digitsOf(value)) }

    fun onCodeChange(value: String) = mutableState.update { it.copy(code = value) }

    /** 在邮箱和手机之间切换。已填的内容、验证码和倒计时都清空。请求进行中不切换，免得结果落到另一种方式上。 */
    fun switchMethod() {
        val current = mutableState.value
        if (current.sending || current.verifying) return
        sender.reset()
        val viaPhone = !current.viaPhone
        mutableState.value = ResetPasswordUiState(viaPhone = viaPhone, dialCode = defaultDialCode.orEmpty())
        if (viaPhone && defaultDialCode == null) loadDefaultDialCode()
    }

    private fun loadDefaultDialCode() {
        viewModelScope.launch {
            val dialCode = repository.defaultDialCode()
            defaultDialCode = dialCode
            // 取回来之前用户已经自己选了，就不覆盖
            mutableState.update { if (it.viaPhone && it.dialCode.isEmpty()) it.copy(dialCode = dialCode) else it }
        }
    }

    /** 不检查账号是否存在：对没注册的账号也一样回应，不泄露谁注册过。 */
    fun sendCode() {
        val contact = mutableState.value.takeIf { it.canSend }?.contact ?: return
        mutableState.update { it.copy(sending = true) }
        viewModelScope.launch {
            sender.started()
            val result = repository.sendCode(contact, VerifyPurpose.ResetPassword)
            if (result !is ApiResult.Success) {
                sender.stop()
                messages.showFailure(result)
            }
            mutableState.update { it.copy(sending = false, sendState = sendState()) }
        }
    }

    fun verify() {
        val input = mutableState.value.takeIf { it.canVerify } ?: return
        val contact = input.contact
        mutableState.update { it.copy(verifying = true) }
        viewModelScope.launch {
            when (val result = repository.verifyCode(contact, input.code)) {
                is ApiResult.Success -> {
                    pending.value = VerifiedContact(contact, result.data, PasswordSetupPurpose.Reset)
                    navigator.push(AppRoute.SetPassword)
                    mutableState.update { it.copy(verifying = false) }
                }
                else -> {
                    // 服务端说验证码不对才清空；没连上时留着，免得重填
                    val rejected = result is ApiResult.Failure
                    mutableState.update { it.copy(verifying = false, code = if (rejected) "" else it.code) }
                    messages.showFailure(result)
                }
            }
        }
    }

    /** 改了收码的邮箱或手机号：变成无效值就停掉倒计时。 */
    private fun edit(change: (ResetPasswordUiState) -> ResetPasswordUiState) {
        mutableState.update { current ->
            val next = change(current)
            if (!next.contact.isValid) sender.stop()
            next.copy(sendState = sendState())
        }
    }

    private fun sendState(): KmpCodeSendState = sender.state
}
