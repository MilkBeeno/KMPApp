package com.hlc.kmpapp.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.hlc.kmpapp.SystemBackHandler
import com.hlc.kmpapp.core.platform.PlatformWebPage
import com.hlc.kmpapp.core.web.WebBridge
import com.hlc.kmpapp.core.web.WebBridgeEvent
import com.hlc.kmpapp.core.web.WebPageIdentity
import com.hlc.kmpapp.designsystem.components.KmpNavBar
import com.hlc.kmpapp.designsystem.theme.KmpTheme

/**
 * 整页显示一个 followme 网页，顶上留一条带返回的栏。系统返回等于点返回。
 *
 * @param identity 应用向这个网页表明的身份；为 null 表示和接口不是同一个站点，什么都不给。
 * @param onEvent 网页发来、且认得出的通知。网页要求关掉自己时走 [onClose]。
 * @param page 默认用各端的网页控件，测试里换成假的。
 */
@Composable
internal fun WebPageScreen(
    url: String,
    identity: WebPageIdentity?,
    onEvent: (WebBridgeEvent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    page: WebPageContent = DefaultWebPageContent,
) {
    SystemBackHandler(enabled = true, onBack = onClose)
    Surface(modifier = modifier.fillMaxSize(), color = KmpTheme.colors.surface.canvas) {
        Column(Modifier.safeDrawingPadding()) {
            KmpNavBar(title = title, onBack = onClose)
            page.Content(
                url = url,
                identity = identity,
                onMessage = { message ->
                    WebBridge.parse(message)?.let(onEvent)
                    WebBridge.reply(message, identity)
                },
                onClose = onClose,
                modifier = Modifier.fillMaxWidth().weight(1f).testTag(WEB_PAGE_TAG),
            )
        }
    }
}

/** 网页区域怎么画。 */
internal fun interface WebPageContent {
    @Composable
    fun Content(
        url: String,
        identity: WebPageIdentity?,
        onMessage: (String) -> String?,
        onClose: () -> Unit,
        modifier: Modifier,
    )
}

internal val DefaultWebPageContent: WebPageContent = WebPageContent { url, identity, onMessage, onClose, modifier ->
    PlatformWebPage(url, identity?.headers.orEmpty(), onMessage, onClose, modifier)
}

internal const val WEB_PAGE_TAG: String = "app.webPage.content"
