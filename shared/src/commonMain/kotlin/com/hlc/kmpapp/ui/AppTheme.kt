package com.hlc.kmpapp.ui

import androidx.compose.runtime.Composable
import com.hlc.kmpapp.designsystem.theme.KmpTheme

/**
 * App 主题：使用 KMP 设计规范（见 docs/design-system/README.md）。
 * KmpTheme 会把 KMP token 桥接进 MaterialTheme，现有 Material3 组件自动换肤。
 */
@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    KmpTheme(content = content)
}
