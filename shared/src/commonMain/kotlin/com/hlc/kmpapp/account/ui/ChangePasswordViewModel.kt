package com.hlc.kmpapp.account.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AccountRepository
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.auth.domain.PasswordError
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.change_password_failed
import com.hlc.kmpapp.resources.change_password_updated
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @property newPasswordChecked 新密码输入框失去过焦点之后才显示它的错误，重新输入时先收起。
 */
internal data class ChangePasswordUiState(
    val current: String = "",
    val new: String = "",
    val confirm: String = "",
    val newPasswordChecked: Boolean = false,
    val loading: Boolean = false,
) {
    val newPasswordError: PasswordError?
        get() = if (newPasswordChecked && new.isNotEmpty()) AuthValidation.passwordError(new) else null

    /** 一输入就比对，不等失去焦点。 */
    val confirmMismatch: Boolean get() = confirm.isNotEmpty() && confirm != new

    val canSave: Boolean
        get() = !loading && current.isNotEmpty() && AuthValidation.isPasswordValid(new) && confirm == new

    // 避免密码进日志
    override fun toString(): String = "ChangePasswordUiState(loading=$loading)"
}

internal class ChangePasswordViewModel(
    private val repository: AccountRepository,
    private val messages: UiMessages,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ChangePasswordUiState())
    val state: StateFlow<ChangePasswordUiState> = mutableState.asStateFlow()

    fun onCurrentChange(value: String) = mutableState.update { it.copy(current = value) }

    fun onNewChange(value: String) = mutableState.update { it.copy(new = value, newPasswordChecked = false) }

    fun onConfirmChange(value: String) = mutableState.update { it.copy(confirm = value) }

    fun onNewFocusLost() = mutableState.update { it.copy(newPasswordChecked = true) }

    /** 成功后本机退出登录，由会话变化带回欢迎页。 */
    fun save() {
        val input = mutableState.value.takeIf { it.canSave } ?: return
        mutableState.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (val result = repository.changePassword(input.current, input.new)) {
                is ApiResult.Success -> messages.show(UiMessage.Resource(Res.string.change_password_updated))
                else -> {
                    mutableState.update { it.copy(loading = false) }
                    // 这一页没有原因时的提示是专门的一句，不用通用的
                    val reason = (result as? ApiResult.Failure)?.message
                    messages.show(
                        if (reason != null) UiMessage.Text(reason) else UiMessage.Resource(Res.string.change_password_failed),
                    )
                }
            }
        }
    }
}
