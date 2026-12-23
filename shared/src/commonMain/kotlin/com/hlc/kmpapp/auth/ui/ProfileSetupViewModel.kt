package com.hlc.kmpapp.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.auth.data.AuthRepository
import com.hlc.kmpapp.auth.data.ProfileRepository
import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.auth.domain.UsernameError
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @property initialNickname 进入页面时的用户名，用来判断有没有改过。
 * @property pickedAvatar 新选并裁好的头像（JPEG）；为 null 表示没换。
 */
internal class ProfileSetupUiState(
    val nickname: String = "",
    val initialNickname: String = "",
    val avatarUrl: String = "",
    val pickedAvatar: ByteArray? = null,
    val refreshing: Boolean = false,
    val saving: Boolean = false,
) {
    /** 没改过的用户名不报错：它是服务端给的。 */
    val nicknameError: UsernameError?
        get() = if (nickname == initialNickname) null else AuthValidation.usernameError(nickname)

    val canContinue: Boolean
        get() = !saving && nicknameError == null && (nickname != initialNickname || pickedAvatar != null)

    fun copy(
        nickname: String = this.nickname,
        initialNickname: String = this.initialNickname,
        avatarUrl: String = this.avatarUrl,
        pickedAvatar: ByteArray? = this.pickedAvatar,
        refreshing: Boolean = this.refreshing,
        saving: Boolean = this.saving,
    ) = ProfileSetupUiState(nickname, initialNickname, avatarUrl, pickedAvatar, refreshing, saving)
}

internal class ProfileSetupViewModel(
    session: StateFlow<Session?>,
    private val auth: AuthRepository,
    private val profile: ProfileRepository,
    private val messages: UiMessages,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        session.value?.user.let { user ->
            ProfileSetupUiState(
                nickname = user?.nickname.orEmpty(),
                initialNickname = user?.nickname.orEmpty(),
                avatarUrl = user?.avatar.orEmpty(),
            )
        },
    )
    val state: StateFlow<ProfileSetupUiState> = mutableState.asStateFlow()

    // 注册时已经取过一次登录状态；这里再取一次，失败只提示，不影响填写
    private val initialRefresh: Job = viewModelScope.launch {
        val result = auth.refreshSession()
        if (result !is ApiResult.Success) return@launch messages.showFailure(result)
        val user = session.value?.user ?: return@launch
        mutableState.update { current ->
            // 用户已经动过的内容不覆盖
            val untouched = current.nickname == current.initialNickname
            current.copy(
                nickname = if (untouched) user.nickname else current.nickname,
                initialNickname = user.nickname,
                avatarUrl = user.avatar,
            )
        }
    }

    fun onNicknameChange(value: String) = mutableState.update { it.copy(nickname = value) }

    fun onAvatarPicked(jpeg: ByteArray) = mutableState.update { it.copy(pickedAvatar = jpeg) }

    /** 让服务端换一个用户名。 */
    fun refreshNickname() {
        if (mutableState.value.refreshing) return
        mutableState.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val result = profile.generateNickname()
            mutableState.update {
                it.copy(refreshing = false, nickname = (result as? ApiResult.Success)?.data ?: it.nickname)
            }
            if (result !is ApiResult.Success) messages.showFailure(result)
        }
    }

    fun submit() {
        val input = mutableState.value.takeIf { it.canContinue } ?: return
        mutableState.update { it.copy(saving = true) }
        viewModelScope.launch {
            // 进入页面时的那次刷新如果还没回来，等它结束再保存，免得迟到的旧资料盖掉刚存的
            initialRefresh.join()
            val result = profile.save(input.nickname, input.pickedAvatar)
            if (result is ApiResult.Success) {
                navigator.back()
            } else {
                mutableState.update { it.copy(saving = false) }
                messages.showFailure(result)
            }
        }
    }

    /** 跳过或返回：什么都不提交。 */
    fun skip() = navigator.back()
}
