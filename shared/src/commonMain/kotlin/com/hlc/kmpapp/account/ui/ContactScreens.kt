package com.hlc.kmpapp.account.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.auth.domain.ContactType
import com.hlc.kmpapp.auth.ui.AreaPickerSheet
import com.hlc.kmpapp.auth.ui.PhoneField
import com.hlc.kmpapp.designsystem.components.KMP_CODE_LENGTH
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.resources.contact_add_email
import com.hlc.kmpapp.resources.contact_add_phone
import com.hlc.kmpapp.resources.contact_code_resend
import com.hlc.kmpapp.resources.contact_code_resend_in
import com.hlc.kmpapp.resources.contact_code_sent_email
import com.hlc.kmpapp.resources.contact_code_sent_phone
import com.hlc.kmpapp.resources.contact_code_title
import com.hlc.kmpapp.resources.contact_exists
import com.hlc.kmpapp.resources.contact_next
import com.hlc.kmpapp.resources.contact_phone_value
import com.hlc.kmpapp.resources.identity_email_title
import com.hlc.kmpapp.resources.identity_phone_title
import com.hlc.kmpapp.resources.identity_use_email
import com.hlc.kmpapp.resources.identity_use_phone
import com.hlc.kmpapp.resources.login_email
import com.hlc.kmpapp.resources.register_code

/** 手机显示为「+65 81234567」，邮箱原样显示。 */
@Composable
internal fun Contact.displayText(): String = when (this) {
    is Contact.Email -> address
    // 账号有手机号却没有区号时只显示号码，不留一个孤零零的加号
    is Contact.Phone ->
        if (dialCode.isBlank()) number else stringResource(Res.string.contact_phone_value, dialCode, number)
}

@Composable
private fun PageTitle(text: String) {
    Text(
        text,
        style = KmpTheme.typography.display.sm,
        color = KmpTheme.colors.text.primary,
        modifier = Modifier.semantics { heading() },
    )
}

/** 核实本人：确认用哪个已绑定的联系方式收验证码。两种都绑了才有切换按钮。 */
@Composable
internal fun VerifyIdentityScreen(
    state: VerifyIdentityUiState,
    onNext: () -> Unit,
    onSwitch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val byPhone = state.contact is Contact.Phone
    FormPage(modifier = modifier, onBack = onBack) {
        PageTitle(stringResource(if (byPhone) Res.string.identity_phone_title else Res.string.identity_email_title))
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        Text(
            state.contact.displayText(),
            style = KmpTheme.typography.title.lg,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.testTag(AccountTestTags.IDENTITY_CONTACT),
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        ActionButton(
            label = stringResource(Res.string.contact_next),
            onClick = onNext,
            size = ActionButtonSize.Md,
            modifier = Modifier.fillMaxWidth().testTag(AccountTestTags.IDENTITY_NEXT),
        )
        if (state.canSwitch) {
            Spacer(Modifier.height(KmpSpace.Stack.sm))
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                KmpTextButton(
                    // 按钮上写的是「换成另一种」
                    stringResource(if (byPhone) Res.string.identity_use_email else Res.string.identity_use_phone),
                    onClick = onSwitch,
                    modifier = Modifier.testTag(AccountTestTags.IDENTITY_SWITCH),
                )
            }
        }
    }
}

/** 验证码页：说明发到了哪里，填满 4 位自动提交。 */
@Composable
internal fun ContactCodeScreen(
    state: ContactCodeUiState,
    onCodeChange: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSubmit: () -> Unit = {},
) {
    // 这一页只有一件事可做，进来就把光标放进验证码输入框
    val codeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { codeFocus.requestFocus() }
    FormPage(modifier = modifier, onBack = onBack, loading = state.verifying) {
        PageTitle(stringResource(Res.string.contact_code_title))
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(
                if (state.contact is Contact.Phone) Res.string.contact_code_sent_phone else Res.string.contact_code_sent_email,
                state.contact.displayText(),
            ),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
            modifier = Modifier.testTag(AccountTestTags.CODE_TARGET),
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        KmpTextField(
            value = state.code,
            onValueChange = { input -> onCodeChange(input.filter { it in '0'..'9' }.take(KMP_CODE_LENGTH)) },
            label = stringResource(Res.string.register_code),
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            contentType = ContentType.SmsOtpCode,
            fieldTestTag = AccountTestTags.CODE_FIELD,
            modifier = Modifier.focusRequester(codeFocus),
        )
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            val counting = state.sendState as? KmpCodeSendState.Counting
            KmpTextButton(
                if (counting != null) {
                    stringResource(Res.string.contact_code_resend_in, counting.seconds)
                } else {
                    stringResource(Res.string.contact_code_resend)
                },
                onClick = onResend,
                enabled = state.canResend,
                modifier = Modifier.testTag(AccountTestTags.CODE_RESEND),
            )
        }
    }
}

/** 输入新的手机号或邮箱。 */
@Composable
internal fun ContactInputScreen(
    state: ContactInputUiState,
    actions: ContactInputActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingArea by rememberSaveable { mutableStateOf(false) }
    val byPhone = state.type == ContactType.Phone
    val error = if (state.exists) stringResource(Res.string.contact_exists) else null
    FormPage(modifier = modifier, onBack = onBack, loading = state.checking) {
        PageTitle(stringResource(if (byPhone) Res.string.contact_add_phone else Res.string.contact_add_email))
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        if (byPhone) {
            PhoneField(
                dialCode = state.dialCode,
                phone = state.phone,
                onPhoneChange = actions.onPhoneChange,
                onPickArea = { pickingArea = true },
                dialCodeTestTag = AccountTestTags.INPUT_DIAL_CODE,
                fieldTestTag = AccountTestTags.INPUT_PHONE,
                errorText = error,
            )
        } else {
            KmpTextField(
                value = state.email,
                onValueChange = actions.onEmailChange,
                label = stringResource(Res.string.login_email),
                clearable = true,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { actions.onNext() }),
                contentType = ContentType.EmailAddress,
                errorText = error,
                fieldTestTag = AccountTestTags.INPUT_EMAIL,
            )
        }
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        ActionButton(
            label = stringResource(Res.string.contact_next),
            onClick = actions.onNext,
            size = ActionButtonSize.Md,
            enabled = state.canContinue,
            modifier = Modifier.fillMaxWidth().testTag(AccountTestTags.INPUT_NEXT),
        )
    }
    if (pickingArea && byPhone) {
        AreaPickerSheet(
            state.dialCode,
            onSelect = { actions.onDialCodeChange(it.dialCode) },
            onDismiss = { pickingArea = false },
        )
    }
}

internal class ContactInputActions(
    val onEmailChange: (String) -> Unit = {},
    val onDialCodeChange: (String) -> Unit = {},
    val onPhoneChange: (String) -> Unit = {},
    val onNext: () -> Unit = {},
)
