package com.hlc.kmpapp.core.network

import com.hlc.kmpapp.core.storage.KeyValueStore
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** 各端不同的标识。iOS 与 Web 的取值待后端确认（登录 PRD 的 Q-CLIENT-ID-VALUES）。 */
internal class PlatformIdentity(
    /** `x-app-info` 的终端段：iOS 为 1，Android 为 3。 */
    val terminal: String,
    /** 密码登录和注册的 `platform` 字段。 */
    val loginPlatform: String,
    /** 注册的 `source` 字段，Android 为 3。 */
    val registerSource: String,
    /** 发送验证码的 `s` 字段。 */
    val codeSource: String,
    val model: String,
    val osVersion: String,
    /** 浏览器不允许脚本设置 `Cookie`。 */
    val canSendCookie: Boolean,
)

internal expect fun platformIdentity(): PlatformIdentity

internal class ClientInfo(
    val platform: PlatformIdentity,
    val deviceId: String,
    appVersion: String,
) {
    /** 同一个值既做请求头，也参与发送验证码的加密，两处必须一致。 */
    val appInfo: String = listOf(
        appVersion, platform.terminal, deviceId, platform.model, platform.osVersion, CHANNEL,
    ).joinToString(";") { it.toHeaderSegment() }

    /** followme 在这里带统计与推送标识；本应用没有这些 SDK，都填设备标识。 */
    val sdkInfo: String = listOf(deviceId, deviceId, deviceId).joinToString(";")

    companion object {
        fun create(platform: PlatformIdentity, secure: KeyValueStore, appVersion: String): ClientInfo =
            ClientInfo(platform, deviceId(secure), appVersion)

        /** 首次启动生成的随机值，与账号无关，退出登录后保留。放在不进备份的存储里，换机恢复后不会两台设备同号。 */
        @OptIn(ExperimentalUuidApi::class)
        private fun deviceId(store: KeyValueStore): String =
            store.get(DEVICE_ID_KEY) ?: Uuid.random().toString().also { store.set(DEVICE_ID_KEY, it) }

        private const val DEVICE_ID_KEY = "deviceId"
        private const val CHANNEL = "official"
    }
}

/** 机型名可能含中文或分号：前者不能放进请求头，后者会打乱分段。 */
private fun String.toHeaderSegment(): String = filter { it in ' '..'~' && it != ';' }
