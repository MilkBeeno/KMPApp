@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.hlc.kmpapp.core.config

/**
 * 后端没有放行跨域，本地开发时改为请求页面自己的地址，由 webpack 开发服务器转发
 * （见 webApp/webpack.config.d/api-proxy.js）。
 */
internal actual fun platformApiBaseUrl(configured: String): String = localOrigin() ?: configured

private fun localOrigin(): String? =
    js("(['localhost', '127.0.0.1'].includes(window.location.hostname) ? window.location.origin : null)")
