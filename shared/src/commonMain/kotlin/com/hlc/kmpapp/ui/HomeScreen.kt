package com.hlc.kmpapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.KmpCard
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.app_name
import com.hlc.kmpapp.resources.application_id
import com.hlc.kmpapp.resources.design_system_entry
import com.hlc.kmpapp.resources.home_click_count
import com.hlc.kmpapp.resources.home_platform
import com.hlc.kmpapp.resources.home_ready
import com.hlc.kmpapp.resources.home_tagline
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
internal fun HomeScreen(
    count: Int,
    platform: String,
    onIncrement: () -> Unit,
    onOpenDesignSystem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = KmpTheme.colors.surface.canvas) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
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
                    )
                }
            }
            Spacer(Modifier.height(KmpSpace.Stack.lg))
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
        HomeScreen(count = 3, platform = "Android 13", onIncrement = {}, onOpenDesignSystem = {})
    }
}
