package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpCodeField
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.login_email
import com.hlc.kmpapp.resources.register_code
import com.hlc.kmpapp.resources.reset_continue
import com.hlc.kmpapp.resources.reset_email_description
import com.hlc.kmpapp.resources.reset_phone_description
import com.hlc.kmpapp.resources.reset_title
import com.hlc.kmpapp.resources.reset_via_email
import com.hlc.kmpapp.resources.reset_via_phone
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** 找回密码的第一步：用邮箱或手机号收验证码。 */
@Composable
internal fun ResetPasswordScreen(
    state: ResetPasswordUiState,
    actions: ResetPasswordActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingArea by rememberSaveable { mutableStateOf(false) }
    FormPage(modifier = modifier, onBack = onBack, loading = state.verifying) {
        Text(
            stringResource(Res.string.reset_title),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(
                if (state.viaPhone) Res.string.reset_phone_description else Res.string.reset_email_description,
            ),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        if (state.viaPhone) {
            PhoneField(
                dialCode = state.dialCode,
                phone = state.phone,
                onPhoneChange = actions.onPhoneChange,
                onPickArea = { pickingArea = true },
                dialCodeTestTag = AuthTestTags.RESET_DIAL_CODE,
                fieldTestTag = AuthTestTags.RESET_PHONE,
            )
        } else {
            KmpTextField(
                value = state.email,
                onValueChange = actions.onEmailChange,
                label = stringResource(Res.string.login_email),
                clearable = true,
                keyboardType = KeyboardType.Email,
                contentType = ContentType.Username + ContentType.EmailAddress,
                fieldTestTag = AuthTestTags.RESET_EMAIL,
            )
        }
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        KmpCodeField(
            value = state.code,
            onValueChange = actions.onCodeChange,
            label = stringResource(Res.string.register_code),
            sendState = state.sendState,
            sendEnabled = state.canSend,
            onSend = actions.onSendCode,
            keyboardActions = KeyboardActions(onDone = { actions.onVerify() }),
            fieldTestTag = AuthTestTags.RESET_CODE,
            sendTestTag = AuthTestTags.RESET_SEND,
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        ActionButton(
            label = stringResource(Res.string.reset_continue),
            onClick = actions.onVerify,
            size = ActionButtonSize.Md,
            enabled = state.canVerify,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.RESET_SUBMIT),
        )
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            KmpTextButton(
                // 按钮上写的是「换成另一种」
                stringResource(if (state.viaPhone) Res.string.reset_via_email else Res.string.reset_via_phone),
                onClick = actions.onSwitchMethod,
                enabled = !state.sending && !state.verifying,
                modifier = Modifier.testTag(AuthTestTags.RESET_SWITCH),
            )
        }
    }
    if (pickingArea && state.viaPhone) {
        AreaPickerSheet(
            state.dialCode,
            onSelect = { actions.onDialCodeChange(it.dialCode) },
            onDismiss = { pickingArea = false },
        )
    }
}

internal class ResetPasswordActions(
    val onEmailChange: (String) -> Unit = {},
    val onDialCodeChange: (String) -> Unit = {},
    val onPhoneChange: (String) -> Unit = {},
    val onCodeChange: (String) -> Unit = {},
    val onSendCode: () -> Unit = {},
    val onVerify: () -> Unit = {},
    val onSwitchMethod: () -> Unit = {},
)

@Preview
@Composable
private fun ResetPasswordScreenPreview() {
    AppTheme { ResetPasswordScreen(ResetPasswordUiState(viaPhone = true, dialCode = "65"), ResetPasswordActions(), {}) }
}
