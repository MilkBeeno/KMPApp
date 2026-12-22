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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.login_forgot_password
import com.hlc.kmpapp.resources.login_password
import com.hlc.kmpapp.resources.login_sign_in
import com.hlc.kmpapp.resources.phone_login_title
import com.hlc.kmpapp.resources.phone_number
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
internal fun PhoneLoginScreen(
    state: PhoneLoginUiState,
    onDialCodeChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingArea by rememberSaveable { mutableStateOf(false) }
    FormPage(modifier = modifier, onBack = onBack, loading = state.loading) {
        Text(
            stringResource(Res.string.phone_login_title),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        PhoneField(
            dialCode = state.dialCode,
            phone = state.phone,
            onPhoneChange = onPhoneChange,
            onPickArea = { pickingArea = true },
            dialCodeTestTag = AuthTestTags.PHONE_LOGIN_DIAL_CODE,
            fieldTestTag = AuthTestTags.PHONE_LOGIN_PHONE,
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
            fieldTestTag = AuthTestTags.PHONE_LOGIN_PASSWORD,
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        ActionButton(
            label = stringResource(Res.string.login_sign_in),
            onClick = onSubmit,
            size = ActionButtonSize.Md,
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.PHONE_LOGIN_SUBMIT),
        )
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            KmpTextButton(
                stringResource(Res.string.login_forgot_password),
                onClick = onForgotPassword,
                color = KmpTheme.colors.text.secondary,
                modifier = Modifier.testTag(AuthTestTags.PHONE_LOGIN_FORGOT),
            )
        }
    }
    if (pickingArea) {
        AreaPickerSheet(state.dialCode, onSelect = { onDialCodeChange(it.dialCode) }, onDismiss = { pickingArea = false })
    }
}

/** 区号加手机号。登录和找回密码共用。 */
@Composable
internal fun PhoneField(
    dialCode: String,
    phone: String,
    onPhoneChange: (String) -> Unit,
    onPickArea: () -> Unit,
    dialCodeTestTag: String,
    fieldTestTag: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
) {
    KmpTextField(
        value = phone,
        errorText = errorText,
        onValueChange = onPhoneChange,
        label = stringResource(Res.string.phone_number),
        clearable = true,
        keyboardType = KeyboardType.Number,
        contentType = ContentType.PhoneNumberNational,
        fieldTestTag = fieldTestTag,
        leading = { DialCodeButton(dialCode, onPickArea, Modifier.testTag(dialCodeTestTag)) },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun PhoneLoginScreenPreview() {
    AppTheme { PhoneLoginScreen(PhoneLoginUiState(dialCode = "65"), {}, {}, {}, {}, {}, {}) }
}
