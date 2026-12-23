package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.crypto.PasswordCipher
import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.ApiJson
import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.FilePart
import com.hlc.kmpapp.core.network.map
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.builtins.serializer

/** 已登录后管理资料的接口，字段以 `contract/` 为准。 */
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
        return flag(post("/api/next/c/user/user/passwordUpdateByOld", ChangePasswordInput.serializer(), body))
    }

    /** 把通过验证的新联系方式绑到当前账号上。[ticket] 来自新联系方式的验证码。 */
    suspend fun bindContact(contact: Contact, ticket: String): ApiResult<Unit> {
        val body = when (contact) {
            is Contact.Email -> BindContactInput(contact.address, "Email", nation = "0", ticket)
            is Contact.Phone -> BindContactInput(contact.number, "Mobile", contact.dialCode, ticket)
        }
        return flag(post("/api/next/c/user/v2/auth/concat/bind", BindContactInput.serializer(), body))
    }

    private fun <T> post(path: String, serializer: SerializationStrategy<T>, body: T) =
        ApiRequest(HttpMethod.Post, path, body = ApiJson.encodeToString(serializer, body))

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
        ApiRequest(HttpMethod.Get, "/api/next/c/user/v2/user/create/nickname"),
        String.serializer(),
    )

    /** 上传 JPEG 头像，返回它的地址。 */
    suspend fun uploadAvatar(jpeg: ByteArray): ApiResult<String> = api.request(
        ApiRequest(
            HttpMethod.Post,
            "/api/next/c/filegateway/uploadAvatar",
            file = FilePart("file", "avatarImg-${now()}.jpg", "image/jpeg", jpeg),
        ),
        UploadAvatarResult.serializer(),
    ).map { it.url }

    /** @param avatarUrl 不改头像时传当前地址，接口不接受空值。 */
    suspend fun updateProfile(nickname: String, avatarUrl: String): ApiResult<Unit> = api.requestIgnoringData(
        ApiRequest(
            HttpMethod.Post,
            "/api/next/c/user/user/updateUserAfterRegister",
            body = ApiJson.encodeToString(UpdateProfileInput.serializer(), UpdateProfileInput(avatarUrl, nickname)),
        ),
    ).result
}

@Suppress("ConstructorParameterNaming")
@Serializable
private class ChangePasswordInput(val NewPassword: String, val OldPassword: String)

@Serializable
private class BindContactInput(val account: String, val type: String, val nation: String, val ticket: String)

@Serializable
private class UploadAvatarResult(val url: String = "")

@Serializable
private class UpdateProfileInput(
    val avatarUrl: String,
    val nickName: String,
    val introduction: String = "",
    val coverUrl: String = "",
)
