package com.hlc.kmpapp.core.config

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 一套后端。
 *
 * @property baseUrl 接口地址，不带末尾的斜杠；为空表示没配置，请求直接按没连上处理。
 * @property environment 测试环境的标记（如 `beta`），会作为 `env` 请求头发送；生产环境为空。
 */
internal data class ApiEndpoint(val baseUrl: String, val environment: String = "") {
    val isConfigured: Boolean get() = baseUrl.isNotEmpty()
}

/** 当前连的是哪一套后端。平时就是构建时配置的那一套，开发工具可以在运行时换。 */
internal class ApiEndpoints(initial: ApiEndpoint) {
    private val state = MutableStateFlow(initial)
    val current: StateFlow<ApiEndpoint> = state.asStateFlow()

    fun set(endpoint: ApiEndpoint) {
        state.value = endpoint
    }
}
