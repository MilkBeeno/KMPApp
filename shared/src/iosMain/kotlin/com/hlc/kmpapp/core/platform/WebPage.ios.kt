package com.hlc.kmpapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.hlc.kmpapp.core.web.WebBridge
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSDate
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.setValue
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun PlatformWebPage(
    url: String,
    sessionToken: String?,
    onMessage: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val currentOnMessage by rememberUpdatedState(onMessage)
    val currentOnClose by rememberUpdatedState(onClose)
    val target = remember(url) { NSURL.URLWithString(url) }
    val handler = remember(url) { MessageHandler(target?.host, target?.scheme, { currentOnMessage(it) }, { currentOnClose() }) }
    UIKitView(
        modifier = modifier,
        factory = {
            val controller = WKUserContentController()
            controller.addScriptMessageHandler(handler, name = HANDLER_NAME)
            controller.addUserScript(
                WKUserScript(
                    source = BRIDGE_SCRIPT,
                    injectionTime = WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentStart,
                    forMainFrameOnly = true,
                ),
            )
            val configuration = WKWebViewConfiguration().apply {
                userContentController = controller
                // 不落盘：页面关掉后它留下的数据随之消失，不留给下一个登录的人
                websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
            }
            WKWebView(frame = CGRectZero.readValue(), configuration = configuration).also { view ->
                val request = NSMutableURLRequest.requestWithURL(target ?: return@also)
                if (sessionToken != null) request.setValue("Bearer $sessionToken", forHTTPHeaderField = "Authorization")
                view.loadRequest(request)
            }
        },
        onRelease = { it.configuration.userContentController.removeScriptMessageHandlerForName(HANDLER_NAME) },
    )
}

/** 只认原来那个站点的页面发来的消息：页面跳去别处后，那里的脚本叫不动应用。 */
private class MessageHandler(
    private val host: String?,
    private val scheme: String?,
    private val onMessage: (String) -> Unit,
    private val onClose: () -> Unit,
) : NSObject(), WKScriptMessageHandlerProtocol {
    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage,
    ) {
        val origin = didReceiveScriptMessage.frameInfo.securityOrigin
        if (!didReceiveScriptMessage.frameInfo.mainFrame || origin.host != host || origin.protocol != scheme) return
        val body = didReceiveScriptMessage.body as? Map<*, *> ?: return
        when (body["method"]) {
            "call" -> (body["payload"] as? String)?.let(onMessage)
            "close" -> onClose()
        }
    }
}

private const val HANDLER_NAME = "kmpNative"

/** followme 的网页按 Android 的写法调用应用，这里给它一个同名的对象，转成 WebKit 的消息。 */
private val BRIDGE_SCRIPT = """
    window.${WebBridge.OBJECT_NAME} = {
        ${WebBridge.NOTIFY_METHOD}: function (json) {
            window.webkit.messageHandlers.$HANDLER_NAME.postMessage({ method: 'call', payload: String(json) });
        },
        getApiDataFromNative: function () {},
        ${WebBridge.CLOSE_METHOD}: function () {
            window.webkit.messageHandlers.$HANDLER_NAME.postMessage({ method: 'close' });
        }
    };
""".trimIndent()

/** 这里用的是不落盘的数据存储，没有要清的东西。 */
internal actual fun clearWebPageData() = Unit

internal actual fun utcOffsetMillis(atMillis: Long): Long {
    val date = NSDate.dateWithTimeIntervalSince1970(atMillis / MILLIS_PER_SECOND)
    return NSTimeZone.localTimeZone.secondsFromGMTForDate(date) * MILLIS_PER_SECOND.toLong()
}

private const val MILLIS_PER_SECOND = 1_000.0
