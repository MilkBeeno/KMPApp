package com.hlc.kmpapp.designsystem.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.KmpBottomSheet
import com.hlc.kmpapp.designsystem.components.KmpCodeField
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.designsystem.components.KmpDialog
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.gallery_button_disabled
import com.hlc.kmpapp.resources.gallery_code
import com.hlc.kmpapp.resources.gallery_phone
import com.hlc.kmpapp.resources.gallery_dialog_confirm
import com.hlc.kmpapp.resources.gallery_dialog_dismiss
import com.hlc.kmpapp.resources.gallery_dialog_message
import com.hlc.kmpapp.resources.gallery_disabled_field
import com.hlc.kmpapp.resources.gallery_email
import com.hlc.kmpapp.resources.gallery_error_field
import com.hlc.kmpapp.resources.gallery_error_text
import com.hlc.kmpapp.resources.gallery_google
import com.hlc.kmpapp.resources.gallery_open_dialog
import com.hlc.kmpapp.resources.gallery_open_loading
import com.hlc.kmpapp.resources.gallery_open_sheet
import com.hlc.kmpapp.resources.gallery_open_toast
import com.hlc.kmpapp.resources.gallery_password
import com.hlc.kmpapp.resources.gallery_section_icons
import com.hlc.kmpapp.resources.gallery_sheet_body
import com.hlc.kmpapp.resources.gallery_sheet_title
import com.hlc.kmpapp.resources.gallery_toast_message
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** 输入框各状态：空、密码、出错、禁用，以及可真实走完倒计时的验证码。 */
@Composable
internal fun FieldSection() {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var sent by remember { mutableStateOf(false) }
    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(ONE_SECOND_MS)
            secondsLeft--
        }
    }

    SectionTitle("KmpTextField / KmpCodeField")
    KmpTextField(email, { email = it }, label = stringResource(Res.string.gallery_email), clearable = true)
    KmpTextField(password, { password = it }, label = stringResource(Res.string.gallery_password), password = true)
    KmpTextField(
        value = "ab",
        onValueChange = {},
        label = stringResource(Res.string.gallery_error_field),
        errorText = stringResource(Res.string.gallery_error_text),
    )
    KmpTextField("", {}, label = stringResource(Res.string.gallery_disabled_field), enabled = false)
    KmpTextField(
        value = phone,
        onValueChange = { phone = it },
        label = stringResource(Res.string.gallery_phone),
        keyboardType = KeyboardType.Phone,
        leading = { Text("+65", style = KmpTheme.typography.body.lg, color = KmpTheme.colors.text.primary) },
    )
    KmpCodeField(
        value = code,
        onValueChange = { code = it },
        label = stringResource(Res.string.gallery_code),
        sendState = when {
            secondsLeft > 0 -> KmpCodeSendState.Counting(secondsLeft)
            sent -> KmpCodeSendState.Resend
            else -> KmpCodeSendState.Ready
        },
        sendEnabled = true,
        onSend = {
            sent = true
            secondsLeft = DEMO_COUNTDOWN_SECONDS
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IconSection() {
    SectionTitle(stringResource(Res.string.gallery_section_icons))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.lg)) {
        listOf(
            KmpIcons.Back, KmpIcons.Close, KmpIcons.Email, KmpIcons.Phone, KmpIcons.Refresh,
            KmpIcons.Visibility, KmpIcons.VisibilityOff, KmpIcons.Camera,
        ).forEach { icon ->
            Icon(icon, contentDescription = null, tint = KmpTheme.colors.icon.primary, modifier = Modifier.size(KmpSize.Icon.md))
        }
    }
    ActionButton(
        label = stringResource(Res.string.gallery_google),
        onClick = {},
        intent = ActionButtonIntent.Neutral,
        leadingIcon = KmpIcons.Google,
        leadingIconTint = Color.Unspecified,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** 提示和加载要盖住整个页面，所以由页面持有，这里只触发。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FeedbackSection(onShowToast: (String) -> Unit, onShowLoading: () -> Unit) {
    var sheetOpen by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    val toastMessage = stringResource(Res.string.gallery_toast_message)

    SectionTitle("KmpBottomSheet / KmpDialog / KmpToast")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm)) {
        KmpTextButton(stringResource(Res.string.gallery_open_sheet), onClick = { sheetOpen = true })
        KmpTextButton(stringResource(Res.string.gallery_open_dialog), onClick = { dialogOpen = true })
        KmpTextButton(stringResource(Res.string.gallery_open_toast), onClick = { onShowToast(toastMessage) })
        KmpTextButton(stringResource(Res.string.gallery_open_loading), onClick = onShowLoading)
        KmpTextButton(stringResource(Res.string.gallery_button_disabled), onClick = {}, enabled = false)
    }
    if (sheetOpen) {
        KmpBottomSheet(title = stringResource(Res.string.gallery_sheet_title), onDismiss = { sheetOpen = false }) {
            Text(
                stringResource(Res.string.gallery_sheet_body),
                style = KmpTheme.typography.body.lg,
                color = KmpTheme.colors.text.secondary,
                modifier = Modifier.padding(KmpSpace.Page.Padding.X.md),
            )
        }
    }
    if (dialogOpen) {
        KmpDialog(
            title = stringResource(Res.string.gallery_open_dialog),
            message = stringResource(Res.string.gallery_dialog_message),
            dismissible = false,
            confirmLabel = stringResource(Res.string.gallery_dialog_confirm),
            dismissLabel = stringResource(Res.string.gallery_dialog_dismiss),
            onConfirm = { dialogOpen = false },
            onDismiss = { dialogOpen = false },
        )
    }
}

private const val ONE_SECOND_MS = 1_000L
private const val DEMO_COUNTDOWN_SECONDS = 5
