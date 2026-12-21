package com.hlc.kmpapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = BRAND_PRIMARY,
            background = SCREEN_BACKGROUND,
        ),
        content = content,
    )
}

private val BRAND_PRIMARY = Color(0xFF5266D6)
private val SCREEN_BACKGROUND = Color(0xFFF5F6FC)

internal object AppSpacing {
    val SMALL = 8.dp
    val TITLE_GAP = 12.dp
    val MEDIUM = 16.dp
    val SCREEN_PADDING = 24.dp
    val CARD_PADDING = 28.dp
    val SECTION_GAP = 32.dp
}
