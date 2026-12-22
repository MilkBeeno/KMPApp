package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpLineWidth
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.login_continue_with_phone
import com.hlc.kmpapp.resources.login_email
import com.hlc.kmpapp.resources.login_forgot_password
import com.hlc.kmpapp.resources.login_no_account
import com.hlc.kmpapp.resources.login_or
import com.hlc.kmpapp.resources.login_password
import com.hlc.kmpapp.resources.login_sign_in
import com.hlc.kmpapp.resources.login_sign_up
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** 去别的页面的入口，对应功能做好之前为 null，不显示。 */
internal class EmailLoginLinks(
    val onPhone: (() -> Unit)? = null,
    val onSignUp: (() -> Unit)? = null,
    val onForgotPassword: (() -> Unit)? = null,
)

@Composable
internal fun EmailLoginScreen(
    state: EmailLoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    links: EmailLoginLinks = EmailLoginLinks(),
) {
    val emailFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { emailFocus.requestFocus() }
    FormPage(modifier = modifier, onBack = onBack, loading = state.loading) {
        Text(
            stringResource(Res.string.login_sign_in),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        KmpTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(Res.string.login_email),
            clearable = true,
            keyboardType = KeyboardType.Email,
            contentType = ContentType.Username + ContentType.EmailAddress,
            fieldTestTag = AuthTestTags.EMAIL_LOGIN_EMAIL,
            modifier = Modifier.focusRequester(emailFocus),
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        KmpTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(Res.string.login_password),
            password = true,
            maxLength = AuthValidation.PASSWORD_MAX_LENGTH,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            contentType = ContentType.Password,
            fieldTestTag = AuthTestTags.EMAIL_LOGIN_PASSWORD,
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        ActionButton(
            label = stringResource(Res.string.login_sign_in),
            onClick = onSubmit,
            size = ActionButtonSize.Md,
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.EMAIL_LOGIN_SUBMIT),
        )
        OtherEntries(links)
    }
}

@Composable
private fun OtherEntries(links: EmailLoginLinks) {
    if (links.onPhone != null) {
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        OrDivider()
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        ActionButton(
            label = stringResource(Res.string.login_continue_with_phone),
            onClick = links.onPhone,
            intent = ActionButtonIntent.Neutral,
            size = ActionButtonSize.Md,
            leadingIcon = KmpIcons.Phone,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.EMAIL_LOGIN_PHONE),
        )
    }
    if (links.onSignUp != null) {
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(Res.string.login_no_account),
                style = KmpTheme.typography.body.md,
                color = KmpTheme.colors.text.secondary,
            )
            KmpTextButton(
                stringResource(Res.string.login_sign_up),
                onClick = links.onSignUp,
                modifier = Modifier.testTag(AuthTestTags.EMAIL_LOGIN_SIGN_UP),
            )
        }
    }
    if (links.onForgotPassword != null) {
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            KmpTextButton(
                stringResource(Res.string.login_forgot_password),
                onClick = links.onForgotPassword,
                color = KmpTheme.colors.text.secondary,
                modifier = Modifier.testTag(AuthTestTags.EMAIL_LOGIN_FORGOT),
            )
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val line = Modifier.weight(1f)
        HorizontalDivider(line, KmpLineWidth.border, KmpTheme.colors.border.default)
        Text(
            stringResource(Res.string.login_or),
            style = KmpTheme.typography.body.md,
            color = KmpTheme.colors.text.secondary,
        )
        HorizontalDivider(line, KmpLineWidth.border, KmpTheme.colors.border.default)
    }
}

@Preview
@Composable
private fun EmailLoginScreenPreview() {
    AppTheme {
        EmailLoginScreen(
            state = EmailLoginUiState(email = "name@example.com"),
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onBack = {},
            links = EmailLoginLinks(onPhone = {}, onSignUp = {}, onForgotPassword = {}),
        )
    }
}
