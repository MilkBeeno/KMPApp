package com.hlc.kmpapp.core.platform

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.hlc.kmpapp.core.web.WebBridge
import java.util.TimeZone

// 页面要靠脚本通知应用，所以必须开脚本；只加载构建时配置的地址，并且不让它跳到别的站点
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal actual fun PlatformWebPage(
    url: String,
    headers: Map<String, String>,
    onMessage: (String) -> String?,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val currentOnMessage by rememberUpdatedState(onMessage)
    val currentOnClose by rememberUpdatedState(onClose)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            val main = Handler(Looper.getMainLooper())
            val origin = Uri.parse(url)
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    // 留在原来的站点里（协议、主机、端口都相同）：别的站点的页面拿不到通知应用的入口
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                        request.url.scheme != origin.scheme || request.url.host != origin.host ||
                            request.url.port != origin.port
                }
                // 网页的调用来自它自己的线程，转到主线程再交出去
                val view = this
                val bridge = Bridge(
                    onMessage = { message ->
                        main.post {
                            val reply = currentOnMessage(message) ?: return@post
                            // 回话里可能有登录凭证：只在还停在原来站点的页面里执行
                            val current = view.url?.let(Uri::parse) ?: return@post
                            val sameSite = current.scheme == origin.scheme && current.host == origin.host &&
                                current.port == origin.port
                            if (sameSite) view.evaluateJavascript(reply, null)
                        }
                    },
                    onClose = { main.post { currentOnClose() } },
                )
                addJavascriptInterface(bridge, WebBridge.OBJECT_NAME)
                loadUrl(url, headers)
            }
        },
        onRelease = { view ->
            view.removeJavascriptInterface(WebBridge.OBJECT_NAME)
            view.destroy()
        },
    )
}

/** 方法名是 followme 网页约定的，见 [WebBridge]。 */
@Suppress("unused")
private class Bridge(private val onMessage: (String) -> Unit, private val onClose: () -> Unit) {
    @JavascriptInterface
    fun syncAppState(json: String?) {
        if (json != null) onMessage(json)
    }

    /** followme 的网页可能用它取预先备好的数据；这里没有这种数据，留一个空的，免得网页调用时报错。 */
    @JavascriptInterface
    fun getApiDataFromNative(json: String?) = Unit

    @JavascriptInterface
    fun closeWebView(json: String?) {
        onClose()
    }
}

/** 网页留下的 Cookie 和本地存储是整个应用共用的，换账号时清掉，不留给下一个登录的人。 */
internal actual fun clearWebPageData() {
    // 测试环境里没有真正的 WebView，清不了就算了
    runCatching {
        CookieManager.getInstance().apply {
            removeAllCookies(null)
            flush()
        }
        WebStorage.getInstance().deleteAllData()
    }
}

internal actual fun utcOffsetMillis(atMillis: Long): Long = TimeZone.getDefault().getOffset(atMillis).toLong()
