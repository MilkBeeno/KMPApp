package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.contract.AccountEndpoints
import com.hlc.kmpapp.contract.BindContactInput
import com.hlc.kmpapp.contract.ChangePasswordInput
import com.hlc.kmpapp.contract.ContactType
import com.hlc.kmpapp.contract.FlagResult
import com.hlc.kmpapp.contract.UpdateProfileInput
import com.hlc.kmpapp.core.crypto.PasswordCipher
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.map
import com.hlc.kmpapp.core.network.request
import com.hlc.kmpapp.core.network.upload

/** 已登录后管理资料的接口，字段与路由直接复用 commonMain 的 Kotlin 契约。 */
internal class AccountApi(
    private val api: ApiClient,
    private val passwordCipher: PasswordCipher?,
    private val now: () -> Long,
) {
    /**
     * 用旧密码换新密码。
     *
     * 两个字段是故意反着填的：followme 把旧密码放在 `NewPassword`、新密码放在 `OldPassword`，
     * 服务端按这个顺序读。是否如此待后端确认（账号 PRD 的 Q-OLD-PASSWORD-FIELD）。
     */
    suspend fun changePassword(current: String, new: String): ApiResult<Unit> {
        val cipher = passwordCipher ?: return ApiResult.NetworkError
        val body = ChangePasswordInput(NewPassword = cipher.encrypt(current), OldPassword = cipher.encrypt(new))
        return flag(AccountEndpoints.changePassword.request(body))
    }

    /** 把通过验证的新联系方式绑到当前账号上。[ticket] 来自新联系方式的验证码。 */
    suspend fun bindContact(contact: Contact, ticket: String): ApiResult<Unit> {
        val body = when (contact) {
            is Contact.Email -> BindContactInput(contact.address, ContactType.Email, nation = "0", ticket)
            is Contact.Phone -> BindContactInput(contact.number, ContactType.Phone, contact.dialCode, ticket)
        }
        return flag(AccountEndpoints.bindContact.request(body))
    }

    /** 这两个接口的响应里 `flag` 为 true 才算成功。 */
    private suspend fun flag(request: ApiRequest): ApiResult<Unit> =
        when (val result = api.request(request, FlagResult.serializer())) {
            is ApiResult.Success ->
                if (result.data.flag) ApiResult.Success(Unit) else ApiResult.Failure(code = null, message = null)
            is ApiResult.Failure -> result
            ApiResult.NetworkError -> ApiResult.NetworkError
        }

    /** 让服务端生成一个没被占用的用户名。 */
    suspend fun generateNickname(): ApiResult<String> = api.request(
        AccountEndpoints.generateNickname.request(),
        AccountEndpoints.generateNickname.data,
    )

    /** 上传 JPEG 头像，返回它的地址。 */
    suspend fun uploadAvatar(jpeg: ByteArray): ApiResult<String> = api.request(
        AccountEndpoints.uploadAvatar.upload(jpeg, "avatarImg-${now()}.jpg", "image/jpeg"),
        AccountEndpoints.uploadAvatar.data,
    ).map { it.url }

    /** @param avatarUrl 不改头像时传当前地址，接口不接受空值。 */
    suspend fun updateProfile(nickname: String, avatarUrl: String): ApiResult<Unit> = api.requestIgnoringData(
        AccountEndpoints.updateProfile.request(UpdateProfileInput(avatarUrl, nickname)),
    ).result
}
