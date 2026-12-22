package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.VerifyPurpose
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.designsystem.components.KMP_CODE_LENGTH
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.register_email_used
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class EmailRegisterUiState(
    val email: String = "",
    val code: String = "",
    val sendState: KmpCodeSendState = KmpCodeSendState.Ready,
    /** 正在检查邮箱或请求发码。 */
    val sending: Boolean = false,
    val verifying: Boolean = false,
) {
    private val emailValid: Boolean get() = AuthValidation.isEmail(email)
    val canSend: Boolean get() = emailValid && !sending && sendState !is KmpCodeSendState.Counting
    val canVerify: Boolean get() = emailValid && code.length == KMP_CODE_LENGTH && !verifying

    // 避免邮箱和验证码进日志
    override fun toString(): String = "EmailRegisterUiState(sendState=$sendState)"
}

/** 设置密码页是在注册，还是在重设密码。 */
internal enum class PasswordSetupPurpose { Register, Reset }

/** 通过验证的联系方式和它的一次性凭证，只放内存，设置密码页用完即弃。 */
internal class VerifiedContact(val contact: Contact, val ticket: String, val purpose: PasswordSetupPurpose)

internal class VerifiedContactHolder {
    var value: VerifiedContact? = null
}

internal class EmailRegisterViewModel(
    private val repository: AuthRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
    private val pending: VerifiedContactHolder,
    now: () -> Long,
) : ViewModel() {
    private val sender = CodeSender(viewModelScope, now) { mutableState.update { it.copy(sendState = sendState()) } }

    private val mutableState = MutableStateFlow(EmailRegisterUiState())
    val state: StateFlow<EmailRegisterUiState> = mutableState.asStateFlow()

    fun onEmailChange(value: String) {
        // 改成无效邮箱就停掉倒计时；改成另一个有效邮箱时继续，验证码对不对由服务端判
        if (!AuthValidation.isEmail(value)) sender.stop()
        mutableState.update { it.copy(email = value, sendState = sendState()) }
    }

    fun onCodeChange(value: String) = mutableState.update { it.copy(code = value) }

    /** 先确认邮箱没注册过，再发验证码。 */
    fun sendCode() {
        val email = mutableState.value.takeIf { it.canSend }?.email ?: return
        mutableState.update { it.copy(sending = true) }
        viewModelScope.launch {
            when (val exists = repository.emailExists(email)) {
                is ApiResult.Success -> if (exists.data) {
                    messages.show(UiMessage.Resource(Res.string.register_email_used))
                } else {
                    requestCode(email)
                }
                else -> messages.showFailure(exists)
            }
            mutableState.update { it.copy(sending = false, sendState = sendState()) }
        }
    }

    private suspend fun requestCode(email: String) {
        // 检查期间邮箱被改掉了，就不再往旧邮箱发
        if (mutableState.value.email != email) return
        sender.started()
        val result = repository.sendCode(Contact.Email(email), VerifyPurpose.Register)
        if (result !is ApiResult.Success) {
            // 没发出去就不让用户白等一分钟
            sender.stop()
            messages.showFailure(result)
        }
    }

    fun verify() {
        val input = mutableState.value.takeIf { it.canVerify } ?: return
        mutableState.update { it.copy(verifying = true) }
        viewModelScope.launch {
            val contact = Contact.Email(input.email)
            when (val result = repository.verifyCode(contact, input.code)) {
                is ApiResult.Success -> {
                    pending.value = VerifiedContact(contact, result.data, PasswordSetupPurpose.Register)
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

    private fun sendState(): KmpCodeSendState = sender.state
}
