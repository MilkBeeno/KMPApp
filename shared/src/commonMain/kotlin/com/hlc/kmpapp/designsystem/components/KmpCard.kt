package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.hlc.kmpapp.designsystem.foundation.KmpComponentTokens
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.designsystem.theme.kmpShadow

/** default / list：panel；emphasis：raised + 卡片阴影；raised：raised；plain：canvas、无圆角。 */
internal enum class KmpCardSurface { Default, Emphasis, List, Plain, Raised }

internal enum class KmpCardSize { Sm, Md }

/**
 * 卡片容器。命名加 KMP 前缀以避免与 Material3 `Card` 冲突。
 * 圆角与内边距来自 `KmpComponentTokens.Card`。
 */
@Composable
internal fun KmpCard(
    modifier: Modifier = Modifier,
    size: KmpCardSize = KmpCardSize.Md,
    surface: KmpCardSurface = KmpCardSurface.Default,
    content: @Composable () -> Unit,
) {
    val colors = KmpTheme.colors
    val shape = RoundedCornerShape(
        if (surface == KmpCardSurface.Plain) KmpRadius.none else KmpComponentTokens.Card.radius,
    )
    val (padX, padY) = when (size) {
        KmpCardSize.Sm -> KmpComponentTokens.Card.PaddingBySize.Sm.x to KmpComponentTokens.Card.PaddingBySize.Sm.y
        KmpCardSize.Md -> KmpComponentTokens.Card.PaddingBySize.Md.x to KmpComponentTokens.Card.PaddingBySize.Md.y
    }
    val background = when (surface) {
        KmpCardSurface.Default, KmpCardSurface.List -> colors.surface.panel
        KmpCardSurface.Emphasis, KmpCardSurface.Raised -> colors.surface.raised
        KmpCardSurface.Plain -> colors.surface.canvas
    }
    val shadow = if (surface == KmpCardSurface.Emphasis) {
        Modifier.kmpShadow(KmpTheme.shadows.card, shape)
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
                vertical = if (surface == KmpCardSurface.List) KmpSpace.none else padY,
            ),
    ) {
        content()
    }
}
