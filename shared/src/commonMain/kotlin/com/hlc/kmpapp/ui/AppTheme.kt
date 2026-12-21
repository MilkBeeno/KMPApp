package com.hlc.kmpapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.hlc.kmpapp.designsystem.theme.CellorTheme

/**
 * App 主题：使用 Cellor 设计规范（见 docs/design-system/README.md）。
 * CellorTheme 会把 Cellor token 桥接进 MaterialTheme，现有 Material3 组件自动换肤。
 */
@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    CellorTheme(content = content)
}

internal object AppSpacing {
    val SMALL = 8.dp
    val TITLE_GAP = 12.dp
    val MEDIUM = 16.dp
    val SCREEN_PADDING = 24.dp
    val CARD_PADDING = 28.dp
    val SECTION_GAP = 32.dp
}
