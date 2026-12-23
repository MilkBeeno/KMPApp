package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpCodeField
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.login_email
import com.hlc.kmpapp.resources.register_code
import com.hlc.kmpapp.resources.register_email_description
import com.hlc.kmpapp.resources.register_email_title
import com.hlc.kmpapp.resources.register_verify_email
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** 证明邮箱属于自己：发验证码、填验证码。 */
@Composable
internal fun EmailRegisterScreen(
    state: EmailRegisterUiState,
    onEmailChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onVerify: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emailFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { emailFocus.requestFocus() }
    FormPage(modifier = modifier, onBack = onBack, loading = state.verifying) {
        Text(
            stringResource(Res.string.register_email_title),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(Res.string.register_email_description),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        KmpTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(Res.string.login_email),
            clearable = true,
            keyboardType = KeyboardType.Email,
            contentType = ContentType.NewUsername + ContentType.EmailAddress,
            fieldTestTag = AuthTestTags.EMAIL_REGISTER_EMAIL,
            modifier = Modifier.focusRequester(emailFocus),
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        KmpCodeField(
            value = state.code,
            onValueChange = onCodeChange,
            label = stringResource(Res.string.register_code),
            sendState = state.sendState,
            sendEnabled = state.canSend,
            onSend = onSendCode,
            keyboardActions = KeyboardActions(onDone = { onVerify() }),
            fieldTestTag = AuthTestTags.EMAIL_REGISTER_CODE,
            sendTestTag = AuthTestTags.EMAIL_REGISTER_SEND,
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        ActionButton(
            label = stringResource(Res.string.register_verify_email),
            onClick = onVerify,
            size = ActionButtonSize.Md,
            enabled = state.canVerify,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.EMAIL_REGISTER_SUBMIT),
        )
    }
}

@Preview
@Composable
private fun EmailRegisterScreenPreview() {
    AppTheme { EmailRegisterScreen(EmailRegisterUiState(email = "name@example.com"), {}, {}, {}, {}, {}) }
}
