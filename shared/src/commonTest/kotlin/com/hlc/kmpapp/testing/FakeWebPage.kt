package com.hlc.kmpapp.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import com.hlc.kmpapp.ui.WebPageContent

/** 不加载任何东西的网页控件：记下应用交给它的地址和凭证，并能假装网页通知应用。 */
internal class FakeWebPage : WebPageContent {
    var url: String? = null
        private set
    var sessionToken: String? = null
        private set
    private var onMessage: (String) -> Unit = {}
    private var onClose: () -> Unit = {}

    @Composable
    override fun Content(
        url: String,
        sessionToken: String?,
        onMessage: (String) -> Unit,
        onClose: () -> Unit,
        modifier: Modifier,
    ) {
        SideEffect {
            this.url = url
            this.sessionToken = sessionToken
            this.onMessage = onMessage
            this.onClose = onClose
        }
        Box(modifier)
    }

    /** 网页按 followme 的格式通知应用。 */
    fun notify(code: Int, params: String = "{}") =
        onMessage("""{"code":$code,"params":$params,"resolveName":"resolve_1","rejectName":"reject_1"}""")

    fun askToClose() = onClose()

    companion object {
        const val CAPTCHA_TICKET = 1_153_001_001
        const val DELETION_SUBMITTED = 1_159_001_005
    }
}
