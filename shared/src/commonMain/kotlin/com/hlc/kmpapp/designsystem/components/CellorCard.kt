package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.hlc.kmpapp.designsystem.foundation.CellorComponentTokens
import com.hlc.kmpapp.designsystem.foundation.CellorRadius
import com.hlc.kmpapp.designsystem.foundation.CellorSpace
import com.hlc.kmpapp.designsystem.theme.CellorTheme
import com.hlc.kmpapp.designsystem.theme.cellorShadow

/** default / list：panel；emphasis：raised + 卡片阴影；raised：raised；plain：canvas、无圆角。 */
internal enum class CellorCardSurface { Default, Emphasis, List, Plain, Raised }

internal enum class CellorCardSize { Sm, Md }

/**
 * 卡片容器。命名加 Cellor 前缀以避免与 Material3 `Card` 冲突。
 * 圆角与内边距来自 `CellorComponentTokens.Card`。
 */
@Composable
internal fun CellorCard(
    modifier: Modifier = Modifier,
    size: CellorCardSize = CellorCardSize.Md,
    surface: CellorCardSurface = CellorCardSurface.Default,
    content: @Composable () -> Unit,
) {
    val colors = CellorTheme.colors
    val shape = RoundedCornerShape(
        if (surface == CellorCardSurface.Plain) CellorRadius.none else CellorComponentTokens.Card.radius,
    )
    val (padX, padY) = when (size) {
        CellorCardSize.Sm -> CellorComponentTokens.Card.PaddingBySize.Sm.x to CellorComponentTokens.Card.PaddingBySize.Sm.y
        CellorCardSize.Md -> CellorComponentTokens.Card.PaddingBySize.Md.x to CellorComponentTokens.Card.PaddingBySize.Md.y
    }
    val background = when (surface) {
        CellorCardSurface.Default, CellorCardSurface.List -> colors.surface.panel
        CellorCardSurface.Emphasis, CellorCardSurface.Raised -> colors.surface.raised
        CellorCardSurface.Plain -> colors.surface.canvas
    }
    val shadow = if (surface == CellorCardSurface.Emphasis) {
        Modifier.cellorShadow(CellorTheme.shadows.card, shape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(shadow)
            .clip(shape)
            .background(background, shape)
            .padding(
                horizontal = padX,
                vertical = if (surface == CellorCardSurface.List) CellorSpace.none else padY,
            ),
    ) {
        content()
    }
}
