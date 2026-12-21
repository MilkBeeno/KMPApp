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
import com.hlc.kmpapp.designsystem.foundation.CellorColors
import com.hlc.kmpapp.designsystem.foundation.CellorDarkColors
import com.hlc.kmpapp.designsystem.foundation.CellorDarkShadows
import com.hlc.kmpapp.designsystem.foundation.CellorFontFamilies
import com.hlc.kmpapp.designsystem.foundation.CellorLightColors
import com.hlc.kmpapp.designsystem.foundation.CellorLightShadows
import com.hlc.kmpapp.designsystem.foundation.CellorRadius
import com.hlc.kmpapp.designsystem.foundation.CellorShadows
import com.hlc.kmpapp.designsystem.foundation.CellorTypography
import com.hlc.kmpapp.designsystem.foundation.cellorTypography

/** 主题模式：跟随系统 / 浅色 / 深色。 */
internal enum class CellorThemeMode { System, Light, Dark }

/**
 * 涨跌色约定：[RedUp]（默认）直接使用 token 中的 `market` 配色，[GreenUp] 交换 `market.up` / `market.down`。
 */
internal enum class MarketColorConvention { RedUp, GreenUp }

internal fun CellorColors.withMarketConvention(convention: MarketColorConvention): CellorColors =
    when (convention) {
        MarketColorConvention.RedUp -> this
        MarketColorConvention.GreenUp -> copy(market = market.copy(up = market.down, down = market.up))
    }

private val LocalCellorColors = staticCompositionLocalOf { CellorLightColors }
private val LocalCellorTypography = staticCompositionLocalOf { cellorTypography() }
private val LocalCellorShadows = staticCompositionLocalOf { CellorLightShadows }
private val LocalCellorIsDark = staticCompositionLocalOf { false }

/**
 * Cellor 设计系统根主题，向下提供颜色、字体、阴影 token。
 *
 * 同时把 Cellor 语义 token 桥接进 [MaterialTheme]，所以页面里的 Material3 组件
 * （Card、Button、Surface…）也会落在 Cellor 色板 / 字阶 / 圆角上。
 * 新代码优先使用 `designsystem.components` 里的 Cellor 组件与 [CellorTheme] 访问器。
 */
@Composable
internal fun CellorTheme(
    mode: CellorThemeMode = CellorThemeMode.System,
    marketColorConvention: MarketColorConvention = MarketColorConvention.RedUp,
    fonts: CellorFontFamilies = CellorFontFamilies(),
    content: @Composable () -> Unit,
) {
    val isDark = when (mode) {
        CellorThemeMode.System -> isSystemInDarkTheme()
        CellorThemeMode.Light -> false
        CellorThemeMode.Dark -> true
    }
    val colors = remember(isDark, marketColorConvention) {
        (if (isDark) CellorDarkColors else CellorLightColors).withMarketConvention(marketColorConvention)
    }
    val typography = remember(fonts) { cellorTypography(fonts) }
    val shadows = if (isDark) CellorDarkShadows else CellorLightShadows

    CompositionLocalProvider(
        LocalCellorColors provides colors,
        LocalCellorTypography provides typography,
        LocalCellorShadows provides shadows,
        LocalCellorIsDark provides isDark,
    ) {
        MaterialTheme(
            colorScheme = remember(colors, isDark) { colors.toMaterialColorScheme(isDark) },
            typography = remember(typography) { typography.toMaterialTypography() },
            shapes = CellorMaterialShapes,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colors.text.primary,
                LocalTextStyle provides typography.body.md,
                content = content,
            )
        }
    }
}

/** 主题访问器：`CellorTheme.colors.text.primary`、`CellorTheme.typography.title.md`。 */
internal object CellorTheme {
    val colors: CellorColors
        @Composable @ReadOnlyComposable
        get() = LocalCellorColors.current

    val typography: CellorTypography
        @Composable @ReadOnlyComposable
        get() = LocalCellorTypography.current

    val shadows: CellorShadows
        @Composable @ReadOnlyComposable
        get() = LocalCellorShadows.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalCellorIsDark.current
}

// ---------------------------------------------------------------- Material3 bridge

private fun CellorColors.toMaterialColorScheme(isDark: Boolean): ColorScheme {
    val scheme = if (isDark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = brand.solid,
        onPrimary = brand.onSolid,
        primaryContainer = brand.bg,
        onPrimaryContainer = brand.emphasis,
        inversePrimary = brand.border,
        // secondary = Cellor 的中性主操作（ActionButton intent=Primary）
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
        // Material3 Card 默认使用 surfaceContainerHighest，对齐 Cellor 卡片的 panel 表面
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

private fun CellorTypography.toMaterialTypography(): Typography = Typography(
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

private val CellorMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(CellorRadius.xs),
    small = RoundedCornerShape(CellorRadius.sm),
    medium = RoundedCornerShape(CellorRadius.md),
    large = RoundedCornerShape(CellorRadius.lg),
    extraLarge = RoundedCornerShape(CellorRadius.xl),
)
