package com.hlc.kmpapp.designsystem.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import com.hlc.kmpapp.designsystem.foundation.CellorShadowLayer

/**
 * 按阴影 token 逐层绘制投影，例如 `Modifier.cellorShadow(CellorTheme.shadows.card, shape)`。
 *
 * Cellor 阴影由偏移、模糊半径和颜色定义，与 `Modifier.shadow(elevation)` 的 Material 高程模型观感不同，
 * 因此用 `dropShadow` 绘制。必须放在 `background` 之前。
 */
internal fun Modifier.cellorShadow(layers: List<CellorShadowLayer>, shape: Shape): Modifier =
    layers.fold(this) { acc, layer ->
        acc.dropShadow(shape) {
            radius = layer.blur.toPx()
            color = layer.color
            offset = Offset(layer.offsetX.toPx(), layer.offsetY.toPx())
        }
    }
