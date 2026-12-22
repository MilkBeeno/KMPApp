package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.welcome_feature_brokers
import com.hlc.kmpapp.resources.welcome_feature_copy_trading
import com.hlc.kmpapp.resources.welcome_feature_traders
import com.hlc.kmpapp.resources.welcome_get_started
import com.hlc.kmpapp.resources.welcome_sign_in
import com.hlc.kmpapp.resources.welcome_subtitle
import com.hlc.kmpapp.resources.design_system_entry
import com.hlc.kmpapp.resources.welcome_title
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * 没登录的用户在这里选择登录或注册。
 *
 * @param onGetStarted 注册流程做好之前传 null，按钮不显示。
 * @param onOpenDesignSystem 欢迎页右上角的设计系统预览入口。
 */
@Composable
internal fun WelcomeScreen(
    onSignIn: () -> Unit,
    onGetStarted: (() -> Unit)?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onOpenDesignSystem: () -> Unit = {},
) {
    val colors = KmpTheme.colors
    FormPage(
        modifier = modifier,
        onBack = onBack,
        actions = {
            KmpTextButton(
                label = stringResource(Res.string.design_system_entry),
                onClick = onOpenDesignSystem,
                modifier = Modifier.testTag(AuthTestTags.WELCOME_DESIGN_SYSTEM),
            )
        },
    ) {
        Spacer(Modifier.height(KmpSpace.Section.xl))
        Text(
            stringResource(Res.string.welcome_title),
            style = KmpTheme.typography.display.md,
            color = colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(Res.string.welcome_subtitle),
            style = KmpTheme.typography.body.lg,
            color = colors.text.secondary,
        )
        Spacer(Modifier.height(KmpSpace.Section.xl))
        Column(verticalArrangement = Arrangement.spacedBy(KmpSpace.Stack.lg)) {
            Feature(stringResource(Res.string.welcome_feature_copy_trading))
            Feature(stringResource(Res.string.welcome_feature_traders))
            Feature(stringResource(Res.string.welcome_feature_brokers))
        }
        Spacer(Modifier.height(KmpSpace.Section.xl))
        if (onGetStarted != null) {
            ActionButton(
                label = stringResource(Res.string.welcome_get_started),
                onClick = onGetStarted,
                size = ActionButtonSize.Md,
                modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.WELCOME_GET_STARTED),
            )
            Spacer(Modifier.height(KmpSpace.Stack.lg))
        }
        ActionButton(
            label = stringResource(Res.string.welcome_sign_in),
            onClick = onSignIn,
            // 只有一个按钮时它就是主操作
            intent = if (onGetStarted != null) ActionButtonIntent.Neutral else ActionButtonIntent.Primary,
            size = ActionButtonSize.Md,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.WELCOME_SIGN_IN),
        )
    }
}

@Composable
private fun Feature(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KmpIcons.Check,
            contentDescription = null,
            tint = KmpTheme.colors.icon.primary,
            modifier = Modifier.size(KmpSize.Icon.sm),
        )
        Text(text, style = KmpTheme.typography.body.lg, color = KmpTheme.colors.text.primary)
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    AppTheme { WelcomeScreen(onSignIn = {}, onGetStarted = {}, onBack = null) }
}
