package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.code_countdown
import com.hlc.kmpapp.resources.code_resend
import com.hlc.kmpapp.resources.code_send
import org.jetbrains.compose.resources.stringResource

/** 发送按钮的三种显示。倒计时怎么走由调用方决定，组件只负责显示。 */
@Immutable
internal sealed interface KmpCodeSendState {
    /** 还没发送过，显示「Send Code」。 */
    data object Ready : KmpCodeSendState

    /** 倒计时中，显示剩余秒数且不可点。 */
    data class Counting(val seconds: Int) : KmpCodeSendState

    /** 可以重发，显示「Resend code」。 */
    data object Resend : KmpCodeSendState
}

/**
 * 验证码输入框，右侧带发送按钮。只接受数字，最多 [length] 位。
 *
 * [sendEnabled] 表示邮箱或手机号是否有效；倒计时中无论它是什么都不可点。
 */
@Composable
internal fun KmpCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    sendState: KmpCodeSendState,
    sendEnabled: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    length: Int = KMP_CODE_LENGTH,
    errorText: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    fieldTestTag: String? = null,
    sendTestTag: String? = null,
) {
    KmpTextField(
        value = value,
        // 先滤掉非数字再限长，粘贴「12 34」时四位都能留下
        onValueChange = { input ->
            val next = limitInput(value, input.filter { it in '0'..'9' }, length)
            if (next != value) onValueChange(next)
        },
        label = label,
        modifier = modifier,
        errorText = errorText,
        keyboardType = KeyboardType.Number,
        imeAction = imeAction,
        keyboardActions = keyboardActions,
        contentType = ContentType.SmsOtpCode,
        fieldTestTag = fieldTestTag,
        trailing = {
            ActionButton(
                label = when (sendState) {
                    KmpCodeSendState.Ready -> stringResource(Res.string.code_send)
                    is KmpCodeSendState.Counting -> stringResource(Res.string.code_countdown, sendState.seconds)
                    KmpCodeSendState.Resend -> stringResource(Res.string.code_resend)
                },
                onClick = onSend,
                intent = ActionButtonIntent.Neutral,
                size = ActionButtonSize.Xs,
                enabled = sendEnabled && sendState !is KmpCodeSendState.Counting,
                modifier = if (sendTestTag != null) Modifier.testTag(sendTestTag) else Modifier,
            )
        },
    )
}

/** 后端的验证码固定 4 位。 */
internal const val KMP_CODE_LENGTH: Int = 4
