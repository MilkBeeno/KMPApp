package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hlc.kmpapp.designsystem.foundation.CellorColors
import com.hlc.kmpapp.designsystem.foundation.CellorComponentTokens
import com.hlc.kmpapp.designsystem.foundation.CellorLineWidth
import com.hlc.kmpapp.designsystem.foundation.CellorOpacity
import com.hlc.kmpapp.designsystem.foundation.CellorSize
import com.hlc.kmpapp.designsystem.foundation.CellorSpace
import com.hlc.kmpapp.designsystem.foundation.CellorTypography
import com.hlc.kmpapp.designsystem.theme.CellorTheme

/**
 * intent 按业务结果选择：
 * - [Brand] 仅用于关系建立、公开发布、主动沟通或交易转化；
 * - 保存 / 下一步 / 完成等普通主操作默认 [Primary]（中性黑）；次级与已完成态用 [Neutral]。
 */
internal enum class ActionButtonIntent { Primary, Brand, Neutral, Info, Success, Warning, Danger }

/** filled：主 CTA；outline：次级；ghost：仅用于图片 / 视频 / banner 上的透明按钮。 */
internal enum class ActionButtonVariant { Filled, Outline, Ghost }

/** ghost 的媒体对比：Light = 黑色半透明底 + 白色前景（默认）；Dark = 白色半透明底 + 黑色前景。 */
internal enum class ActionButtonMediaContrast { Light, Dark }

/** xxs 24 / xs 32 / sm 40（默认）/ md 48 / lg 56。 */
internal enum class ActionButtonSize { Xxs, Xs, Sm, Md, Lg }

/**
 * Cellor 主按钮。
 *
 * - [leadingIcon] 表达动作（编辑、上传…），[trailingIcon] 表达方向（继续、下一步…）
 * - [loading] 时显示加载指示并禁止点击，可用 [loadingLabel] 替换文案
 * - 只有图标、没有文字时使用 [ActionIconButton]
 */
@Composable
internal fun ActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    intent: ActionButtonIntent = ActionButtonIntent.Primary,
    variant: ActionButtonVariant = ActionButtonVariant.Filled,
    size: ActionButtonSize = ActionButtonSize.Sm,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingLabel: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    mediaContrast: ActionButtonMediaContrast = ActionButtonMediaContrast.Light,
    foregroundColor: Color? = null,
) {
    val config = sizeConfig(size, CellorTheme.typography)
    val style = resolveStyle(CellorTheme.colors, intent, variant, mediaContrast, foregroundColor)
    val radius = when (size) {
        ActionButtonSize.Xxs, ActionButtonSize.Xs -> CellorComponentTokens.ActionButton.RadiusBySize.xs
        ActionButtonSize.Sm -> CellorComponentTokens.ActionButton.RadiusBySize.sm
        ActionButtonSize.Md -> CellorComponentTokens.ActionButton.RadiusBySize.md
        ActionButtonSize.Lg -> CellorComponentTokens.ActionButton.RadiusBySize.lg
    }
    val visibleLabel = if (loading) loadingLabel else label

    ButtonSurface(
        shape = RoundedCornerShape(radius),
        style = style,
        enabled = enabled,
        loading = loading,
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = config.height)
            .semantics { if (visibleLabel == null) contentDescription = label },
        contentPadding = config.horizontalPadding,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(config.contentGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                Spinner(style.spinner, config.iconSize)
            } else if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = style.foreground, modifier = Modifier.size(config.iconSize))
            }
            if (visibleLabel != null) {
                Text(
                    text = visibleLabel,
                    style = config.textStyle,
                    color = style.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!loading && trailingIcon != null) {
                Icon(trailingIcon, contentDescription = null, tint = style.foreground, modifier = Modifier.size(config.iconSize))
            }
        }
    }
}

/**
 * 纯图标圆形按钮。无可见文案，[contentDescription] 必填。
 * 32/40/48/56 容器分别承载 16/20/24/32 图标。
 */
@Composable
internal fun ActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    intent: ActionButtonIntent = ActionButtonIntent.Primary,
    variant: ActionButtonVariant = ActionButtonVariant.Filled,
    size: ActionButtonSize = ActionButtonSize.Sm,
    enabled: Boolean = true,
    loading: Boolean = false,
    mediaContrast: ActionButtonMediaContrast = ActionButtonMediaContrast.Light,
) {
    val config = sizeConfig(size, CellorTheme.typography)
    val style = resolveStyle(CellorTheme.colors, intent, variant, mediaContrast, null)
    val iconSize = when (size) {
        ActionButtonSize.Xxs -> CellorSize.Icon.nano
        ActionButtonSize.Xs -> CellorSize.Icon.xs
        ActionButtonSize.Sm -> CellorSize.Icon.sm
        ActionButtonSize.Md -> CellorSize.Icon.md
        ActionButtonSize.Lg -> CellorSize.Icon.lg
    }
    ButtonSurface(
        shape = CircleShape,
        style = style,
        enabled = enabled,
        loading = loading,
        onClick = onClick,
        modifier = modifier
            .size(config.height)
            .semantics { this.contentDescription = contentDescription },
        contentPadding = CellorSpace.none,
    ) {
        if (loading) {
            Spinner(style.spinner, config.iconSize)
        } else {
            Icon(icon, contentDescription = null, tint = style.foreground, modifier = Modifier.size(iconSize))
        }
    }
}

// ---------------------------------------------------------------- internals

private class ButtonSizeConfig(
    val contentGap: Dp,
    val height: Dp,
    val horizontalPadding: Dp,
    val iconSize: Dp,
    val textStyle: TextStyle,
)

private fun sizeConfig(size: ActionButtonSize, typography: CellorTypography): ButtonSizeConfig = when (size) {
    ActionButtonSize.Xxs -> ButtonSizeConfig(
        CellorSpace.Inline.xs, CellorSize.Form.Field.xs, CellorSpace.Stack.sm, CellorSize.Icon.nano, typography.button.sm,
    )
    ActionButtonSize.Xs -> ButtonSizeConfig(
        CellorSpace.Inline.xs, CellorSize.Button.xs, CellorSpace.Stack.sm, CellorSize.Icon.xs, typography.button.md,
    )
    ActionButtonSize.Sm -> ButtonSizeConfig(
        CellorSpace.Inline.xs, CellorSize.Button.sm, CellorSpace.Stack.md, CellorSize.Icon.xs, typography.button.lg,
    )
    ActionButtonSize.Md -> ButtonSizeConfig(
        CellorSpace.Stack.sm, CellorSize.Button.md, CellorSpace.Inset.md, CellorSize.Icon.sm, typography.button.xl,
    )
    ActionButtonSize.Lg -> ButtonSizeConfig(
        CellorSpace.Stack.sm, CellorSize.Button.lg, CellorSpace.Section.md, CellorSize.Icon.md, typography.button.xl,
    )
}

private class ButtonStyle(
    val background: Color,
    val border: Color,
    val borderWidth: Dp,
    val foreground: Color,
    val spinner: Color,
)

private fun resolveStyle(
    colors: CellorColors,
    intent: ActionButtonIntent,
    requestedVariant: ActionButtonVariant,
    mediaContrast: ActionButtonMediaContrast,
    foregroundOverride: Color?,
): ButtonStyle {
    // Neutral 始终使用 outline 样式
    val variant = if (intent == ActionButtonIntent.Neutral && requestedVariant == ActionButtonVariant.Filled) {
        ActionButtonVariant.Outline
    } else {
        requestedVariant
    }
    val transparent = colors.contrast.transparent
    return when (variant) {
        ActionButtonVariant.Ghost -> {
            val media = if (mediaContrast == ActionButtonMediaContrast.Dark) {
                colors.media.control.inverse
            } else {
                colors.media.control.default
            }
            val fg = foregroundOverride ?: media.foreground
            ButtonStyle(media.background, media.border, CellorLineWidth.border, fg, media.foreground)
        }
        ActionButtonVariant.Filled -> {
            val (bg, fg) = when (intent) {
                ActionButtonIntent.Primary -> colors.text.primary to colors.contrast.onInverseSurface
                ActionButtonIntent.Brand -> colors.brand.solid to colors.brand.onSolid
                ActionButtonIntent.Danger -> colors.status.danger.solid to colors.status.danger.onSolid
                ActionButtonIntent.Info -> colors.status.info.solid to colors.status.info.onSolid
                ActionButtonIntent.Success -> colors.status.success.solid to colors.text.inverse
                ActionButtonIntent.Warning -> colors.status.warning.solid to colors.text.inverse
                ActionButtonIntent.Neutral -> transparent to colors.text.primary // 不可达：已转 outline
            }
            val resolvedFg = foregroundOverride ?: fg
            ButtonStyle(bg, bg, CellorLineWidth.none, resolvedFg, resolvedFg)
        }
        ActionButtonVariant.Outline -> {
            val (border, fg) = when (intent) {
                ActionButtonIntent.Primary -> colors.text.primary to colors.text.primary
                ActionButtonIntent.Brand -> colors.brand.solid to colors.brand.solid
                ActionButtonIntent.Danger -> colors.icon.danger to colors.icon.danger
                ActionButtonIntent.Info -> colors.status.info.solid to colors.icon.info
                ActionButtonIntent.Success -> colors.status.success.solid to colors.status.success.solid
                ActionButtonIntent.Warning -> colors.status.warning.solid to colors.status.warning.solid
                ActionButtonIntent.Neutral -> colors.border.secondaryButton to colors.text.primary
            }
            val resolvedFg = foregroundOverride ?: fg
            val spinner = if (intent == ActionButtonIntent.Neutral) colors.text.secondary else resolvedFg
            ButtonStyle(transparent, border, CellorLineWidth.border, resolvedFg, spinner)
        }
    }
}

@Composable
private fun ButtonSurface(
    shape: Shape,
    style: ButtonStyle,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    contentPadding: Dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            // 禁用态保留 intent 原色，仅整体降低透明度
            .alpha(if (enabled) 1f else CellorOpacity.disabled)
            .clip(shape)
            .background(style.background, shape)
            .then(
                if (style.borderWidth > 0.dp) {
                    Modifier.border(BorderStroke(style.borderWidth, style.border), shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = style.foreground),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = contentPadding),
    ) {
        content()
    }
}

@Composable
private fun Spinner(color: Color, size: Dp) {
    CircularProgressIndicator(color = color, strokeWidth = 2.dp, modifier = Modifier.size(size))
}
