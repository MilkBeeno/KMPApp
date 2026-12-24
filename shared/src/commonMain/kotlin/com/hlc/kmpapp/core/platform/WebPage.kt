package com.hlc.kmpapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 在应用里显示一个网页。
 *
 * @param headers 打开这个网页的第一个请求带的请求头，见 [com.hlc.kmpapp.core.web.WebPageIdentity.headers]；
 *   followme 的应用就是这样带的。浏览器里做不到，见任务 8.3。
 * @param onMessage 网页通过 [com.hlc.kmpapp.core.web.WebBridge] 约定的对象发来的原始消息，在主线程回调。
 *   返回值不为 null 时是回给网页的脚本，在同一个网页里执行。
 * @param onClose 网页要求关掉自己。
 */
@Composable
internal expect fun PlatformWebPage(
    url: String,
    headers: Map<String, String>,
    onMessage: (String) -> String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
)

/** 清掉应用内网页留下的 Cookie 和本地存储。换账号、退出登录时调用，在主线程。 */
internal expect fun clearWebPageData()

/** 设备所在时区在 [atMillis] 这一刻比 UTC 快多少毫秒。 */
internal expect fun utcOffsetMillis(atMillis: Long): Long
