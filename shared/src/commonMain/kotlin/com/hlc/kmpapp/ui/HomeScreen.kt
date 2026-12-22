package com.hlc.kmpapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.hlc.kmpapp.account.ui.AccountTestTags
import com.hlc.kmpapp.counter.Counter
import com.hlc.kmpapp.counter.CounterTestTags
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.KmpCard
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.app_name
import com.hlc.kmpapp.resources.application_id
import com.hlc.kmpapp.resources.design_system_entry
import com.hlc.kmpapp.resources.home_account
import com.hlc.kmpapp.resources.home_click_count
import com.hlc.kmpapp.resources.home_platform
import com.hlc.kmpapp.resources.home_ready
import com.hlc.kmpapp.resources.home_reset
import com.hlc.kmpapp.resources.home_tagline
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
internal fun HomeScreen(
    count: Int,
    platform: String,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onOpenDesignSystem: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = KmpTheme.colors.surface.canvas) {
        Column(
            // 横屏手机放不下全部内容：可纵向滚动，放得下时仍然居中。
            // 安全区留白放在滚动外层，滚动的内容不会画到状态栏和导航栏下面。
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KmpSpace.Page.Padding.X.lg, vertical = KmpSpace.Page.Padding.Y.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(Res.string.app_name), style = KmpTheme.typography.display.md)
            Spacer(Modifier.height(KmpSpace.Stack.md))
            Text(stringResource(Res.string.home_tagline), style = KmpTheme.typography.title.md)
            Spacer(Modifier.height(KmpSpace.Stack.sm))
            Text(stringResource(Res.string.home_platform, platform), style = KmpTheme.typography.body.md)
            Spacer(Modifier.height(KmpSpace.Section.lg))
            KmpCard {
                Column(
                    modifier = Modifier.padding(KmpSpace.Inset.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.home_ready), style = KmpTheme.typography.title.lg)
                    Spacer(Modifier.height(KmpSpace.Stack.lg))
                    ActionButton(
                        label = stringResource(Res.string.home_click_count, count),
                        onClick = onIncrement,
                        modifier = Modifier.testTag(CounterTestTags.INCREMENT_BUTTON),
                    )
                    Spacer(Modifier.height(KmpSpace.Stack.sm))
                    ActionButton(
                        label = stringResource(Res.string.home_reset),
                        onClick = onReset,
                        modifier = Modifier.testTag(CounterTestTags.RESET_BUTTON),
                        intent = ActionButtonIntent.Neutral,
                        enabled = Counter.canReset(count),
                    )
                }
            }
            Spacer(Modifier.height(KmpSpace.Stack.lg))
            ActionButton(
                label = stringResource(Res.string.home_account),
                onClick = onOpenAccount,
                modifier = Modifier.testTag(AccountTestTags.HOME_ENTRY),
                intent = ActionButtonIntent.Neutral,
                leadingIcon = KmpIcons.Person,
            )
            Spacer(Modifier.height(KmpSpace.Stack.sm))
            ActionButton(
                label = stringResource(Res.string.design_system_entry),
                onClick = onOpenDesignSystem,
                intent = ActionButtonIntent.Neutral,
            )
            Spacer(Modifier.height(KmpSpace.Section.md))
            Text(stringResource(Res.string.application_id), style = KmpTheme.typography.body.sm)
        }
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    AppTheme {
        HomeScreen(count = 3, platform = "Android 13", onIncrement = {}, onReset = {}, onOpenDesignSystem = {}, onOpenAccount = {})
    }
}
