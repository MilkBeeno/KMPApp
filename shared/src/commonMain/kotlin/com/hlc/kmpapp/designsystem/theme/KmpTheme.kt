package com.hlc.kmpapp.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.hlc.kmpapp.designsystem.foundation.KmpColors
import com.hlc.kmpapp.designsystem.foundation.KmpDarkColors
import com.hlc.kmpapp.designsystem.foundation.KmpDarkShadows
import com.hlc.kmpapp.designsystem.foundation.KmpFontFamilies
import com.hlc.kmpapp.designsystem.foundation.KmpLightColors
import com.hlc.kmpapp.designsystem.foundation.KmpLightShadows
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpShadows
import com.hlc.kmpapp.designsystem.foundation.KmpTypography
import com.hlc.kmpapp.designsystem.foundation.kmpTypography

/** 主题模式：跟随系统 / 浅色 / 深色。 */
internal enum class KmpThemeMode { System, Light, Dark }

/**
 * 涨跌色约定：[RedUp]（默认）直接使用 token 中的 `market` 配色，[GreenUp] 交换 `market.up` / `market.down`。
 */
internal enum class MarketColorConvention { RedUp, GreenUp }

internal fun KmpColors.withMarketConvention(convention: MarketColorConvention): KmpColors =
    when (convention) {
        MarketColorConvention.RedUp -> this
        MarketColorConvention.GreenUp -> copy(market = market.copy(up = market.down, down = market.up))
    }

private val LocalKmpColors = staticCompositionLocalOf { KmpLightColors }
private val LocalKmpTypography = staticCompositionLocalOf { kmpTypography() }
private val LocalKmpShadows = staticCompositionLocalOf { KmpLightShadows }
private val LocalKmpIsDark = staticCompositionLocalOf { false }

/**
 * KMP 设计系统根主题，向下提供颜色、字体、阴影 token。
 *
 * 同时把 KMP 语义 token 桥接进 [MaterialTheme]，所以页面里的 Material3 组件
 * （Card、Button、Surface…）也会落在 KMP 色板 / 字阶 / 圆角上。
 * 新代码优先使用 `designsystem.components` 里的 KMP 组件与 [KmpTheme] 访问器。
 */
@Composable
internal fun KmpTheme(
    mode: KmpThemeMode = KmpThemeMode.System,
    marketColorConvention: MarketColorConvention = MarketColorConvention.RedUp,
    fonts: KmpFontFamilies = KmpFontFamilies(),
    content: @Composable () -> Unit,
) {
    val isDark = when (mode) {
        KmpThemeMode.System -> isSystemInDarkTheme()
        KmpThemeMode.Light -> false
        KmpThemeMode.Dark -> true
    }
    val colors = remember(isDark, marketColorConvention) {
        (if (isDark) KmpDarkColors else KmpLightColors).withMarketConvention(marketColorConvention)
    }
    val typography = remember(fonts) { kmpTypography(fonts) }
    val shadows = if (isDark) KmpDarkShadows else KmpLightShadows

    CompositionLocalProvider(
        LocalKmpColors provides colors,
        LocalKmpTypography provides typography,
        LocalKmpShadows provides shadows,
        LocalKmpIsDark provides isDark,
    ) {
        MaterialTheme(
            colorScheme = remember(colors, isDark) { colors.toMaterialColorScheme(isDark) },
            typography = remember(typography) { typography.toMaterialTypography() },
            shapes = KmpMaterialShapes,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colors.text.primary,
                LocalTextStyle provides typography.body.md,
                content = content,
            )
        }
    }
}

/** 主题访问器：`KmpTheme.colors.text.primary`、`KmpTheme.typography.title.md`。 */
internal object KmpTheme {
    val colors: KmpColors
        @Composable @ReadOnlyComposable
        get() = LocalKmpColors.current

    val typography: KmpTypography
        @Composable @ReadOnlyComposable
        get() = LocalKmpTypography.current

    val shadows: KmpShadows
        @Composable @ReadOnlyComposable
        get() = LocalKmpShadows.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalKmpIsDark.current
}

// ---------------------------------------------------------------- Material3 bridge

private fun KmpColors.toMaterialColorScheme(isDark: Boolean): ColorScheme {
    val scheme = if (isDark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = brand.solid,
        onPrimary = brand.onSolid,
        primaryContainer = brand.bg,
        onPrimaryContainer = brand.emphasis,
        inversePrimary = brand.border,
        // secondary = KMP 的中性主操作（ActionButton intent=Primary）
        secondary = text.primary,
        onSecondary = contrast.onInverseSurface,
        secondaryContainer = surface.subtle,
        onSecondaryContainer = text.primary,
        tertiary = text.link,
        onTertiary = contrast.onSolid,
        background = surface.canvas,
        onBackground = text.primary,
        surface = surface.panel,
        onSurface = text.primary,
        surfaceVariant = surface.subtle,
        onSurfaceVariant = text.secondary,
        surfaceTint = brand.solid,
        surfaceDim = surface.canvas,
        surfaceBright = surface.panel,
        surfaceContainerLowest = surface.base,
        surfaceContainerLow = surface.panel,
        surfaceContainer = surface.panel,
        surfaceContainerHigh = surface.raised,
        // Material3 Card 默认使用 surfaceContainerHighest，对齐 KMP 卡片的 panel 表面
        surfaceContainerHighest = surface.panel,
        inverseSurface = contrast.inverseSurface,
        inverseOnSurface = contrast.onInverseSurface,
        error = status.danger.solid,
        onError = status.danger.onSolid,
        errorContainer = status.danger.bg,
        onErrorContainer = icon.danger,
        outline = border.default,
        outlineVariant = border.subtle,
        scrim = overlay.backdrop,
    )
}

private fun KmpTypography.toMaterialTypography(): Typography = Typography(
    displayLarge = display.lg,
    displayMedium = display.md,
    displaySmall = display.sm,
    headlineLarge = display.sm,
    headlineMedium = title.xl,
    headlineSmall = title.lg,
    titleLarge = title.lg,
    titleMedium = title.md,
    titleSmall = title.sm,
    bodyLarge = body.lg,
    bodyMedium = body.md,
    bodySmall = body.sm,
    labelLarge = label.lg,
    labelMedium = label.md,
    labelSmall = micro,
)

private val KmpMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(KmpRadius.xs),
    small = RoundedCornerShape(KmpRadius.sm),
    medium = RoundedCornerShape(KmpRadius.md),
    large = RoundedCornerShape(KmpRadius.lg),
    extraLarge = RoundedCornerShape(KmpRadius.xl),
)
