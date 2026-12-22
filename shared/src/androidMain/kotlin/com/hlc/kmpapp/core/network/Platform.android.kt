package com.hlc.kmpapp.core.network

import android.os.Build
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp

internal actual fun platformIdentity(): PlatformIdentity = PlatformIdentity(
    terminal = "3",
    loginPlatform = "android",
    registerSource = "3",
    codeSource = "androidapp",
    model = Build.MODEL.orEmpty(),
    osVersion = Build.VERSION.RELEASE.orEmpty(),
    canSendCookie = true,
)

internal actual fun platformHttpClient(configure: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(OkHttp) { configure() }
