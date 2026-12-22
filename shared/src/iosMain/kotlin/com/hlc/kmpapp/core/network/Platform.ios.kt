package com.hlc.kmpapp.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSHTTPCookieAcceptPolicy
import platform.UIKit.UIDevice

internal actual fun platformIdentity(): PlatformIdentity = PlatformIdentity(
    terminal = "1",
    loginPlatform = "ios",
    // 注册来源不是终端号：followme 里 3 表示移动端，iOS 是否也用 3 待后端确认
    registerSource = "3",
    codeSource = "iosapp",
    model = UIDevice.currentDevice.model,
    osVersion = UIDevice.currentDevice.systemVersion,
    canSendCookie = true,
)

internal actual fun platformHttpClient(configure: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(Darwin) {
        configure()
        engine {
            configureSession {
                // 系统默认会自己保存 USER_TOKEN 并覆盖我们设置的 Cookie，退出后仍会带上旧会话
                HTTPShouldSetCookies = false
                HTTPCookieAcceptPolicy = NSHTTPCookieAcceptPolicy.NSHTTPCookieAcceptPolicyNever
                HTTPCookieStorage = null
                // 响应里有会话和个人资料，不写进磁盘缓存
                URLCache = null
            }
        }
    }
