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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import com.hlc.kmpapp.auth.domain.PasswordError
import com.hlc.kmpapp.resources.change_password_characters
import com.hlc.kmpapp.resources.change_password_confirm
import com.hlc.kmpapp.resources.change_password_current
import com.hlc.kmpapp.resources.change_password_forgot
import com.hlc.kmpapp.resources.change_password_mismatch
import com.hlc.kmpapp.resources.change_password_new
import com.hlc.kmpapp.resources.change_password_save
import com.hlc.kmpapp.resources.change_password_title
import com.hlc.kmpapp.resources.change_password_too_long
import com.hlc.kmpapp.resources.change_password_too_short

/** 用旧密码换新密码。 */
@Composable
internal fun ChangePasswordScreen(
    state: ChangePasswordUiState,
    actions: ChangePasswordActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FormPage(
        modifier = modifier,
        title = stringResource(Res.string.change_password_title),
        onBack = onBack,
        loading = state.loading,
    ) {
        KmpTextField(
            value = state.current,
            onValueChange = actions.onCurrentChange,
            label = stringResource(Res.string.change_password_current),
            password = true,
            contentType = ContentType.Password,
            fieldTestTag = AccountTestTags.PASSWORD_CURRENT,
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        // 得到过焦点之后再失去才算「离开」，页面刚打开时不算。
        // 点框里的眼睛按钮时焦点会先离开再回来，所以等一帧：这一帧里焦点回来了就不算离开
        var hadFocus by remember { mutableStateOf(false) }
        var focused by remember { mutableStateOf(false) }
        LaunchedEffect(focused) {
            if (!focused && hadFocus) {
                withFrameNanos {}
                actions.onNewFocusLost()
            }
        }
        KmpTextField(
            value = state.new,
            onValueChange = actions.onNewChange,
            label = stringResource(Res.string.change_password_new),
            password = true,
            contentType = ContentType.NewPassword,
            errorText = when (state.newPasswordError) {
                PasswordError.TooShort -> stringResource(Res.string.change_password_too_short)
                PasswordError.TooLong -> stringResource(Res.string.change_password_too_long)
                PasswordError.Characters -> stringResource(Res.string.change_password_characters)
                null -> null
            },
            fieldTestTag = AccountTestTags.PASSWORD_NEW,
            modifier = Modifier.onFocusChanged {
                focused = it.hasFocus
                if (it.hasFocus) hadFocus = true
            },
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        KmpTextField(
            value = state.confirm,
            onValueChange = actions.onConfirmChange,
            label = stringResource(Res.string.change_password_confirm),
            password = true,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { actions.onSave() }),
            contentType = ContentType.NewPassword,
            errorText = if (state.confirmMismatch) stringResource(Res.string.change_password_mismatch) else null,
            fieldTestTag = AccountTestTags.PASSWORD_CONFIRM,
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        ActionButton(
            label = stringResource(Res.string.change_password_save),
            onClick = actions.onSave,
            size = ActionButtonSize.Md,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth().testTag(AccountTestTags.PASSWORD_SAVE),
        )
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            KmpTextButton(
                stringResource(Res.string.change_password_forgot),
                onClick = actions.onForgotPassword,
                color = KmpTheme.colors.text.secondary,
                modifier = Modifier.testTag(AccountTestTags.PASSWORD_FORGOT),
            )
        }
    }
}

internal class ChangePasswordActions(
    val onCurrentChange: (String) -> Unit = {},
    val onNewChange: (String) -> Unit = {},
    val onConfirmChange: (String) -> Unit = {},
    val onNewFocusLost: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onForgotPassword: () -> Unit = {},
)
