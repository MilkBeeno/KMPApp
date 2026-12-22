package com.hlc.kmpapp.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.js.Js

internal actual fun platformIdentity(): PlatformIdentity = PlatformIdentity(
    terminal = "web",
    loginPlatform = "web",
    model = "browser",
    osVersion = "",
    canSendCookie = false,
)

internal actual fun platformHttpClient(configure: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(Js) { configure() }
