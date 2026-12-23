package com.hlc.kmpapp.account.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** [phone] 与 [email] 为 null 表示未绑定。 */
internal data class AccountUiState(
    val nickname: String = "",
    val phone: String? = null,
    val email: String? = null,
    val confirmingSignOut: Boolean = false,
)

internal class AccountViewModel(
    session: StateFlow<Session?>,
    private val repository: AuthRepository,
) : ViewModel() {
    private val confirming = MutableStateFlow(false)

    val state: StateFlow<AccountUiState> = combine(session, confirming, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(session.value, confirming = false))

    fun askSignOut() {
        confirming.value = true
    }

    fun cancelSignOut() {
        confirming.value = false
    }

    fun confirmSignOut() {
        // 连点两次只退出一次
        if (confirming.compareAndSet(expect = true, update = false)) repository.signOut()
    }
}

private fun toUiState(session: Session?, confirming: Boolean): AccountUiState {
    val user = session?.user ?: return AccountUiState()
    return AccountUiState(
        nickname = user.nickname,
        phone = user.displayPhone(),
        email = user.email.ifBlank { null },
        confirmingSignOut = confirming,
    )
}

/** 显示为「+65 81234567」；后端的区号可能带也可能不带加号。 */
private fun UserProfile.displayPhone(): String? = when {
    mobile.isBlank() -> null
    dialCode.isBlank() -> mobile
    else -> "+${dialCode.removePrefix("+")} $mobile"
}
