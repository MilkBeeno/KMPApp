package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpLineWidth
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_confirm
import com.hlc.kmpapp.resources.login_password
import com.hlc.kmpapp.resources.password_description
import com.hlc.kmpapp.resources.password_rule_characters
import com.hlc.kmpapp.resources.password_rule_length
import com.hlc.kmpapp.resources.password_rule_met
import com.hlc.kmpapp.resources.password_rule_not_met
import com.hlc.kmpapp.resources.password_title
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** 设置密码：两条规则随输入实时显示是否满足。 */
@Composable
internal fun SetPasswordScreen(
    state: SetPasswordUiState,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    FormPage(modifier = modifier, onBack = onBack, loading = state.loading) {
        Text(
            stringResource(Res.string.password_title),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(Res.string.password_description),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        KmpTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(Res.string.login_password),
            password = true,
            maxLength = AuthValidation.PASSWORD_MAX_LENGTH,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            contentType = ContentType.NewPassword,
            fieldTestTag = AuthTestTags.SET_PASSWORD_FIELD,
            modifier = Modifier.focusRequester(focus),
        )
        Spacer(Modifier.height(KmpSpace.Stack.lg))
        Rule(stringResource(Res.string.password_rule_length), state.lengthValid, AuthTestTags.SET_PASSWORD_RULE_LENGTH)
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Rule(
            stringResource(Res.string.password_rule_characters),
            state.charactersValid,
            AuthTestTags.SET_PASSWORD_RULE_CHARACTERS,
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        ActionButton(
            label = stringResource(Res.string.common_confirm),
            onClick = onSubmit,
            size = ActionButtonSize.Md,
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.SET_PASSWORD_SUBMIT),
        )
    }
}

@Composable
private fun Rule(text: String, met: Boolean, tag: String) {
    val colors = KmpTheme.colors
    val stateText = stringResource(if (met) Res.string.password_rule_met else Res.string.password_rule_not_met)
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm),
        // 颜色之外，读屏也能知道这条规则是否满足
        modifier = Modifier.testTag(tag).semantics(mergeDescendants = true) { stateDescription = stateText },
    ) {
        val mark = Modifier.padding(top = KmpSpace.Stack.xxs).size(KmpSize.Icon.xs)
        if (met) {
            Icon(KmpIcons.Check, contentDescription = null, tint = colors.status.success.solid, modifier = mark)
        } else {
            // 没满足时是空心圆，不只靠颜色区分
            Box(mark.padding(KmpSpace.Stack.xxs).border(KmpLineWidth.icon, colors.text.tertiary, CircleShape))
        }
        Text(
            text,
            style = KmpTheme.typography.body.md,
            color = if (met) colors.text.primary else colors.text.secondary,
        )
    }
}

@Preview
@Composable
private fun SetPasswordScreenPreview() {
    AppTheme { SetPasswordScreen(SetPasswordUiState(password = "abc123"), {}, {}, {}) }
}
