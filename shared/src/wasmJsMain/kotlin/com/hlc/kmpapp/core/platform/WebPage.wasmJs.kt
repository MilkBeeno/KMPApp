@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.hlc.kmpapp.core.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity

/**
 * 浏览器里用一个 iframe 盖在画布上对应的位置。
 *
 * 浏览器不让页面给 iframe 的请求加请求头，所以 [headers] 在这里用不上，回给网页的话也还送不过去；
 * 网页怎样通知应用也还没和后端约定，先按「向父页面发同样格式的消息」接收。两件事都记在任务 8.3。
 */
@Composable
internal actual fun PlatformWebPage(
    url: String,
    headers: Map<String, String>,
    onMessage: (String) -> String?,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val currentOnMessage by rememberUpdatedState(onMessage)
    val id = remember(url) { "kmp-web-page-" + nextFrameId++ }
    val density = LocalDensity.current.density
    DisposableEffect(id) {
        attachFrame(id, url) { currentOnMessage(it) }
        onDispose { detachFrame(id) }
    }
    Box(
        modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            // 布局用的是物理像素，页面元素用的是 CSS 像素
            placeFrame(
                id,
                (bounds.left / density).toDouble(),
                (bounds.top / density).toDouble(),
                (bounds.width / density).toDouble(),
                (bounds.height / density).toDouble(),
            )
        },
    )
}

private var nextFrameId = 0

private fun attachFrame(id: String, url: String, onMessage: (String) -> Unit): Unit = js(
    """{
        const frame = document.createElement('iframe');
        frame.id = id;
        frame.src = url;
        frame.style.cssText = 'position:fixed;border:0;left:0;top:0;width:0;height:0;background:#fff';
        const origin = new URL(url, location.href).origin;
        frame.listener = (event) => {
            // 只收这个 iframe、这个站点发来的文字消息
            if (event.source !== frame.contentWindow || event.origin !== origin) return;
            if (typeof event.data === 'string') onMessage(event.data);
        };
        window.addEventListener('message', frame.listener);
        document.body.appendChild(frame);
    }""",
)

private fun placeFrame(id: String, left: Double, top: Double, width: Double, height: Double): Unit = js(
    """{
        const frame = document.getElementById(id);
        if (!frame) return;
        frame.style.left = left + 'px';
        frame.style.top = top + 'px';
        frame.style.width = width + 'px';
        frame.style.height = height + 'px';
    }""",
)

private fun detachFrame(id: String): Unit = js(
    """{
        const frame = document.getElementById(id);
        if (!frame) return;
        window.removeEventListener('message', frame.listener);
        frame.remove();
    }""",
)

/** iframe 里的数据归浏览器管，应用清不了。 */
internal actual fun clearWebPageData() = Unit

internal actual fun utcOffsetMillis(atMillis: Long): Long = timezoneOffsetMinutes(atMillis.toDouble()).toLong() * MILLIS_PER_MINUTE

/** 浏览器给的是「UTC 减本地」的分钟数，所以取反。 */
private fun timezoneOffsetMinutes(atMillis: Double): Int = js("-new Date(atMillis).getTimezoneOffset()")

private const val MILLIS_PER_MINUTE = 60_000L
