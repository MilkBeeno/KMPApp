package com.hlc.kmpapp.account.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AccountRepository
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.VerifyPurpose
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.auth.domain.ContactType
import com.hlc.kmpapp.auth.ui.CodeSender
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

/** @property options 能用来核实的联系方式；[selected] 是当前选的那个的下标。 */
internal data class VerifyIdentityUiState(val options: List<Contact>, val selected: Int = 0) {
    val contact: Contact get() = options[selected]
    val canSwitch: Boolean get() = options.size > 1
}

/** 核实本人的第一步：确认用哪一个已绑定的联系方式收验证码。 */
internal class VerifyIdentityViewModel(
    options: List<Contact>,
    private val flow: ContactChangeFlow,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val mutableState = MutableStateFlow(VerifyIdentityUiState(options))
    val state: StateFlow<VerifyIdentityUiState> = mutableState.asStateFlow()

    fun switchContact() = mutableState.update {
        if (it.canSwitch) it.copy(selected = (it.selected + 1) % it.options.size) else it
    }

    fun next() {
        flow.codeStep = CodeStep(mutableState.value.contact, VerifyPurpose.VerifyIdentity)
        navigator.push(AppRoute.ContactCode)
    }
}

internal data class ContactCodeUiState(
    val contact: Contact,
    val code: String = "",
    val sendState: KmpCodeSendState = KmpCodeSendState.Ready,
    val sending: Boolean = false,
    val verifying: Boolean = false,
) {
    val canResend: Boolean get() = !sending && !verifying && sendState !is KmpCodeSendState.Counting

    // 避免联系方式和验证码进日志
    override fun toString(): String = "ContactCodeUiState(sendState=$sendState)"
}

/**
 * 验证码页，核实本人和验证新联系方式都用它。进入时自动发一次验证码，填满就自动提交。
 */
internal class ContactCodeViewModel(
    private val step: CodeStep,
    private val auth: AuthRepository,
    private val account: AccountRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
    private val flow: ContactChangeFlow,
    now: () -> Long,
) : ViewModel() {
    private val sender = CodeSender(viewModelScope, now) { mutableState.update { it.copy(sendState = sendState()) } }
    private val mutableState = MutableStateFlow(ContactCodeUiState(step.contact))
    val state: StateFlow<ContactCodeUiState> = mutableState.asStateFlow()

    init {
        sendCode()
    }

    fun sendCode() {
        if (!mutableState.value.canResend) return
        mutableState.update { it.copy(sending = true) }
        viewModelScope.launch {
            sender.started()
            val result = auth.sendCode(step.contact, step.purpose)
            if (result !is ApiResult.Success) {
                sender.stop()
                messages.showFailure(result)
            }
            mutableState.update { it.copy(sending = false, sendState = sendState()) }
        }
    }

    /** 验证码已通过、但绑定时没连上：留着凭证，重试时不用再验一次。 */
    private var verifiedTicket: String? = null

    /** 输到第 4 位就提交，不用再点按钮。 */
    fun onCodeChange(value: String) {
        val before = mutableState.value
        if (value != before.code) verifiedTicket = null
        mutableState.update { it.copy(code = value) }
        if (value.length == KMP_CODE_LENGTH && before.code != value) submit()
    }

    /** 提交当前的验证码。没连上时验证码还留着，按键盘上的完成键可以再提交一次。 */
    fun submit() {
        val current = mutableState.value
        if (current.code.length != KMP_CODE_LENGTH || current.verifying) return
        mutableState.update { it.copy(verifying = true) }
        viewModelScope.launch {
            // 不能写成 `?.let { bind(it) } ?: …`：bind 成功时返回 null，会被当成「没有凭证」再验一次
            val ticket = verifiedTicket
            val failure = if (ticket != null) bind(ticket) else verifyAndContinue(current.code)
            if (failure != null) {
                // 服务端说不对才清空；没连上时留着，免得重填
                val rejected = failure is ApiResult.Failure
                mutableState.update { it.copy(verifying = false, code = if (rejected) "" else it.code) }
                messages.showFailure(failure)
            }
        }
    }

    /** 返回 null 表示已经进入下一页，否则是失败的结果。 */
    private suspend fun verifyAndContinue(code: String): ApiResult<*>? =
        when (val verified = auth.verifyCode(step.contact, code)) {
            is ApiResult.Success -> if (step.isIdentityCheck) identityConfirmed() else bind(verified.data)
            else -> verified
        }

    /** 本人核实通过：验证码页和它前面的核实页都不再需要，返回时直接回账号信息页。 */
    private fun identityConfirmed(): ApiResult<*>? {
        navigator.resetTo(listOf(AppRoute.Account, AppRoute.ContactInput))
        return null
    }

    /** 返回 null 表示成功并已回到账号信息页，否则是失败的结果。 */
    private suspend fun bind(ticket: String): ApiResult<*>? {
        val result = account.bindContact(step.contact, ticket)
        // 没连上时凭证还能用；服务端拒绝了就作废
        verifiedTicket = ticket.takeIf { result is ApiResult.NetworkError }
        if (result !is ApiResult.Success) return result
        flow.finish()
        navigator.resetTo(listOf(AppRoute.Account))
        return null
    }

    private fun sendState(): KmpCodeSendState = sender.state
}

/**
 * @property exists 这个联系方式已经被别的账号用了；改动输入后收起。
 */
internal data class ContactInputUiState(
    val type: ContactType,
    val email: String = "",
    val dialCode: String = "",
    val phone: String = "",
    val exists: Boolean = false,
    val checking: Boolean = false,
) {
    val contact: Contact get() = if (type == ContactType.Phone) Contact.Phone(dialCode, phone) else Contact.Email(email)
    val canContinue: Boolean get() = contact.isValid && !checking

    // 避免联系方式进日志
    override fun toString(): String = "ContactInputUiState(type=$type, checking=$checking)"
}

/** 输入新的手机号或邮箱。没被别的账号用过才往下走。 */
internal class ContactInputViewModel(
    type: ContactType,
    currentDialCode: String?,
    private val auth: AuthRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
    private val flow: ContactChangeFlow,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ContactInputUiState(type, dialCode = currentDialCode.orEmpty()))
    val state: StateFlow<ContactInputUiState> = mutableState.asStateFlow()

    init {
        // 账号绑着手机时沿用它的区号；没有就按手机登录的规则取默认值
        if (type == ContactType.Phone && currentDialCode.isNullOrBlank()) {
            viewModelScope.launch {
                val dialCode = auth.defaultDialCode()
                mutableState.update { if (it.dialCode.isEmpty()) it.copy(dialCode = dialCode) else it }
            }
        }
    }

    fun onEmailChange(value: String) = mutableState.update { it.copy(email = value, exists = false) }

    fun onDialCodeChange(value: String) = mutableState.update { it.copy(dialCode = value, exists = false) }

    fun onPhoneChange(value: String) =
        mutableState.update { it.copy(phone = Contact.Phone.digitsOf(value), exists = false) }

    fun next() {
        val contact = mutableState.value.takeIf { it.canContinue }?.contact ?: return
        mutableState.update { it.copy(checking = true) }
        viewModelScope.launch {
            when (val result = auth.contactExists(contact)) {
                is ApiResult.Success -> if (result.data) {
                    mutableState.update { it.copy(checking = false, exists = true) }
                } else {
                    flow.codeStep = CodeStep(contact, flow.newContactPurpose())
                    navigator.push(AppRoute.ContactCode)
                    mutableState.update { it.copy(checking = false) }
                }
                else -> {
                    mutableState.update { it.copy(checking = false) }
                    messages.showFailure(result)
                }
            }
        }
    }
}
