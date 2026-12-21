package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.hlc.kmpapp.designsystem.foundation.CellorColors
import com.hlc.kmpapp.designsystem.foundation.CellorLineWidth
import com.hlc.kmpapp.designsystem.foundation.CellorOpacity
import com.hlc.kmpapp.designsystem.foundation.CellorRadius
import com.hlc.kmpapp.designsystem.foundation.CellorSize
import com.hlc.kmpapp.designsystem.foundation.CellorSpace
import com.hlc.kmpapp.designsystem.theme.CellorTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.status_pill_remove
import org.jetbrains.compose.resources.stringResource

/** tone 契约锁定语义值；禁止扩展涨跌方向色（up/down）——涨跌 chip 在业务层用 market token 组合。 */
internal enum class StatusPillTone { Success, Warning, Danger, Info, Brand, Neutral }

/** filled：浅色语义底；outline：透明底 + 细边框；solid：强语义底 + onSolid 前景。三者互斥，禁止混用。 */
internal enum class StatusPillAppearance { Filled, Outline, Solid }

/** rounded：按尺寸分级小圆角；pill：全圆角胶囊；dot：无底色，圆点 + 文字。 */
internal enum class StatusPillShape { Rounded, Pill, Dot }

/** md 30 / sm 24 / xs 16。 */
internal enum class StatusPillSize { Md, Sm, Xs }

/**
 * 全站统一的标签 / 徽标组件（Tag）。页面禁止用 `Box + background + 小字` 自建标签。
 *
 * - 传 [onClick] 变为可交互标签，配合 [selected] 表达选中态（选中强制 solid 外观）
 * - 传 [onDismiss] 尾部显示关闭按钮
 */
@Composable
internal fun StatusPill(
    label: String,
    tone: StatusPillTone,
    modifier: Modifier = Modifier,
    appearance: StatusPillAppearance = StatusPillAppearance.Filled,
    shape: StatusPillShape = StatusPillShape.Rounded,
    size: StatusPillSize = StatusPillSize.Md,
    icon: ImageVector? = null,
    dotColor: Color? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = CellorTheme.colors
    val typography = CellorTheme.typography
    val textStyle = when (size) {
        StatusPillSize.Xs -> typography.micro
        StatusPillSize.Sm -> typography.label.md
        StatusPillSize.Md -> typography.label.lg
    }
    val iconSize = when (size) {
        StatusPillSize.Xs -> CellorSize.Icon.nano
        StatusPillSize.Sm -> CellorSize.Icon.micro
        StatusPillSize.Md -> CellorSize.Icon.xs
    }
    val disabledAlpha = if (enabled) 1f else CellorOpacity.disabled
    val toneColors = resolveStatusTone(colors, tone)

    if (shape == StatusPillShape.Dot) {
        val dot = dotColor ?: if (tone == StatusPillTone.Neutral) colors.text.disabled else toneColors.solid
        val text = if (tone == StatusPillTone.Warning || tone == StatusPillTone.Danger) {
            colors.text.primary
        } else {
            colors.text.tertiary
        }
        Row(
            modifier = modifier.alpha(disabledAlpha),
            horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(CellorSize.VisualDot.md).background(dot, CircleShape))
            if (icon != null) Icon(icon, null, tint = text, modifier = Modifier.size(iconSize))
            Text(label, style = textStyle, color = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        return
    }

    val effective = if (selected) StatusPillAppearance.Solid else appearance
    val foreground = if (effective == StatusPillAppearance.Solid) toneColors.onSolid else toneColors.foreground
    val corner = when {
        shape == StatusPillShape.Pill -> CircleShape
        size == StatusPillSize.Md -> RoundedCornerShape(CellorRadius.sm)
        else -> RoundedCornerShape(CellorRadius.xs)
    }
    val (minHeight, padH, padV) = when (size) {
        StatusPillSize.Md -> Triple(CellorSize.Tag.mdMinHeight, CellorSpace.Inline.sm, CellorSpace.Inline.xs)
        StatusPillSize.Sm -> Triple(CellorSize.Tag.smMinHeight, CellorSpace.Inline.xs, CellorSpace.Inline.xs)
        StatusPillSize.Xs -> Triple(CellorSize.Tag.xsMinHeight, CellorSpace.Inset.xxs, CellorSpace.Stack.xxs)
    }
    val surface = when (effective) {
        StatusPillAppearance.Outline -> Modifier.border(CellorLineWidth.border, toneColors.border, corner)
        StatusPillAppearance.Solid -> Modifier.background(toneColors.solid, corner)
        StatusPillAppearance.Filled -> Modifier.background(toneColors.bg, corner)
    }
    val clickable = if (onClick != null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .alpha(disabledAlpha)
            .defaultMinSize(minHeight = minHeight)
            .clip(corner)
            .then(surface)
            .then(clickable)
            .semantics { if (onClick != null) this.selected = selected }
            .padding(horizontal = padH, vertical = padV),
        horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, tint = foreground, modifier = Modifier.size(iconSize))
        Text(label, style = textStyle, color = foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onDismiss != null) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(Res.string.status_pill_remove, label),
                tint = foreground,
                modifier = Modifier
                    .size(iconSize)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onDismiss),
            )
        }
    }
}

private class ResolvedTone(
    val bg: Color,
    val border: Color,
    val solid: Color,
    val onSolid: Color,
    val foreground: Color,
)

/** tone → 底色 / 边框 / 实底 / 前景。 */
private fun resolveStatusTone(colors: CellorColors, tone: StatusPillTone): ResolvedTone = when (tone) {
    StatusPillTone.Success -> with(colors.status.success) {
        ResolvedTone(bg, colors.border.subtle, solid, onSolid, colors.icon.success)
    }
    StatusPillTone.Warning -> with(colors.status.warning) {
        ResolvedTone(bg, colors.border.subtle, solid, onSolid, colors.icon.warning)
    }
    StatusPillTone.Danger -> with(colors.status.danger) {
        ResolvedTone(bg, colors.border.subtle, solid, onSolid, colors.icon.danger)
    }
    StatusPillTone.Info -> with(colors.status.info) {
        ResolvedTone(bg, colors.border.subtle, solid, onSolid, colors.icon.info)
    }
    StatusPillTone.Brand -> with(colors.brand) { ResolvedTone(bg, border, solid, onSolid, solid) }
    StatusPillTone.Neutral -> ResolvedTone(
        bg = colors.surface.subtle,
        border = colors.border.subtle,
        solid = colors.surface.subtle,
        onSolid = colors.text.secondary,
        foreground = colors.text.primary,
    )
}
