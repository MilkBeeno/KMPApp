package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.ApiResult

/** 注册后完善资料：用户名与头像。 */
internal class ProfileRepository(private val api: AccountApi, private val sessions: SessionManager) {
    suspend fun generateNickname(): ApiResult<String> = api.generateNickname()

    /**
     * 保存用户名和头像，成功后更新本地会话。
     *
     * @param avatarJpeg 新头像；为 null 表示不改头像。
     */
    suspend fun save(nickname: String, avatarJpeg: ByteArray?): ApiResult<Unit> {
        val origin = sessions.snapshot()
        val user = sessions.session.value?.user ?: return ApiResult.Failure(code = null, message = null)
        val avatarUrl = if (avatarJpeg == null) {
            user.avatar
        } else {
            when (val upload = api.uploadAvatar(avatarJpeg)) {
                is ApiResult.Success -> upload.data.ifBlank { return ApiResult.Failure(code = null, message = null) }
                is ApiResult.Failure -> return upload
                ApiResult.NetworkError -> return ApiResult.NetworkError
            }
        }
        val result = api.updateProfile(nickname, avatarUrl)
        if (result is ApiResult.Success) {
            sessions.refresh(origin.version, token = null, user.copy(nickname = nickname, avatar = avatarUrl))
        }
        return result
    }
}
