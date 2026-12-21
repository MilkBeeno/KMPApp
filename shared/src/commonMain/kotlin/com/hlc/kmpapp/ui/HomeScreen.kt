package com.hlc.kmpapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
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
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(AppSpacing.SCREEN_PADDING),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(AppSpacing.TITLE_GAP))
            Text(stringResource(Res.string.home_tagline), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(AppSpacing.SMALL))
            Text(stringResource(Res.string.home_platform, platform))
            Spacer(Modifier.height(AppSpacing.SECTION_GAP))
            Card {
                Column(
                    modifier = Modifier.padding(AppSpacing.CARD_PADDING),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.home_ready), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(AppSpacing.MEDIUM))
                    Button(onClick = onIncrement) {
                        Text(stringResource(Res.string.home_click_count, count))
                    }
                }
            }
            Spacer(Modifier.height(AppSpacing.MEDIUM))
            ActionButton(
                label = stringResource(Res.string.design_system_entry),
                onClick = onOpenDesignSystem,
                intent = ActionButtonIntent.Neutral,
            )
            Spacer(Modifier.height(AppSpacing.SCREEN_PADDING))
            Text(stringResource(Res.string.application_id), style = MaterialTheme.typography.bodySmall)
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
