package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.ApiClient
import com.hlc.kmpapp.core.network.ApiJson
import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.FilePart
import com.hlc.kmpapp.core.network.map
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer

/** 已登录后管理资料的接口，字段以 `contract/` 为准。 */
internal class AccountApi(private val api: ApiClient, private val now: () -> Long) {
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

@Serializable
private class UploadAvatarResult(val url: String = "")

@Serializable
private class UpdateProfileInput(
    val avatarUrl: String,
    val nickName: String,
    val introduction: String = "",
    val coverUrl: String = "",
)
