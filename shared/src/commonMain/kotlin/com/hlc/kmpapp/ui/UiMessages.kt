package com.hlc.kmpapp.ui

import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_request_failed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.compose.resources.StringResource

/** 一条全局提示。故意不是 data class：文案相同的两条也要分别显示。 */
internal sealed interface UiMessage {
    class Text(val value: String) : UiMessage
    /** @property argument 文案里有一个占位时填进去的内容。 */
    class Resource(val value: StringResource, val argument: String? = null) : UiMessage
}

/** 待显示的提示，由应用根部取走显示。跨页面、跨旋转都不丢；没来得及显示时以最新一条为准。 */
internal class UiMessages {
    private val pendingMessage = MutableStateFlow<UiMessage?>(null)
    val pending: StateFlow<UiMessage?> = pendingMessage.asStateFlow()

    fun show(message: UiMessage) {
        pendingMessage.value = message
    }

    /** 服务端给了原因就显示原因，否则显示通用失败提示。 */
    fun showFailure(result: ApiResult<*>) {
        val reason = (result as? ApiResult.Failure)?.message
        show(if (reason != null) UiMessage.Text(reason) else UiMessage.Resource(Res.string.common_request_failed))
    }

    fun consumed(message: UiMessage) {
        pendingMessage.compareAndSet(message, null)
    }
}
