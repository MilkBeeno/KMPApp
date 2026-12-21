package com.hlc.kmpapp.designsystem.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.ActionButtonVariant
import com.hlc.kmpapp.designsystem.components.ActionIconButton
import com.hlc.kmpapp.designsystem.components.CellorCard
import com.hlc.kmpapp.designsystem.components.CellorCardSurface
import com.hlc.kmpapp.designsystem.components.StatusPill
import com.hlc.kmpapp.designsystem.components.StatusPillAppearance
import com.hlc.kmpapp.designsystem.components.StatusPillShape
import com.hlc.kmpapp.designsystem.components.StatusPillSize
import com.hlc.kmpapp.designsystem.components.StatusPillTone
import com.hlc.kmpapp.designsystem.foundation.CellorLineWidth
import com.hlc.kmpapp.designsystem.foundation.CellorRadius
import com.hlc.kmpapp.designsystem.foundation.CellorSize
import com.hlc.kmpapp.designsystem.foundation.CellorSpace
import com.hlc.kmpapp.designsystem.theme.CellorTheme
import com.hlc.kmpapp.designsystem.theme.CellorThemeMode
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.design_system_back
import com.hlc.kmpapp.resources.design_system_title
import com.hlc.kmpapp.resources.theme_mode_dark
import com.hlc.kmpapp.resources.theme_mode_light
import com.hlc.kmpapp.resources.theme_mode_system
import org.jetbrains.compose.resources.stringResource

/**
 * App 内的设计系统预览页：顶栏带返回和主题切换（跟随系统 → 浅色 → 深色）。
 */
@Composable
internal fun DesignSystemGalleryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var modeIndex by rememberSaveable { mutableIntStateOf(CellorThemeMode.System.ordinal) }
    val mode = CellorThemeMode.entries[modeIndex]
    DesignSystemGallery(
        mode = mode,
        modifier = modifier.safeDrawingPadding(),
        topBar = {
            GalleryTopBar(
                mode = mode,
                onBack = onBack,
                onToggleMode = { modeIndex = (modeIndex + 1) % CellorThemeMode.entries.size },
            )
        },
    )
}

/**
 * 设计系统预览内容：颜色、字体与各组件的全部样式。
 * 自带 [CellorTheme]，因此可以独立于 App 主题切换明暗。
 */
@Composable
internal fun DesignSystemGallery(
    mode: CellorThemeMode = CellorThemeMode.System,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
) {
    CellorTheme(mode = mode) {
        val colors = CellorTheme.colors
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface.canvas)
                .then(modifier),
        ) {
            topBar()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(CellorSpace.Page.Padding.X.md),
                verticalArrangement = Arrangement.spacedBy(CellorSpace.Section.sm),
            ) {
                Text("Cellor Design System", style = CellorTheme.typography.display.sm, color = colors.text.primary)
                ColorSection()
                TypographySection()
                ButtonSection()
                PillSection()
                CardSection()
            }
        }
    }
}

/** NavBar 规格：内容高 60、图标 24、热区 44。 */
@Composable
private fun GalleryTopBar(mode: CellorThemeMode, onBack: () -> Unit, onToggleMode: () -> Unit) {
    val colors = CellorTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(NAV_BAR_HEIGHT)
            .padding(horizontal = CellorSpace.Inline.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.design_system_back),
                tint = colors.icon.primary,
                modifier = Modifier.size(CellorSize.Icon.md),
            )
        }
        Text(
            stringResource(Res.string.design_system_title),
            style = CellorTheme.typography.title.lg,
            color = colors.text.primary,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            label = stringResource(
                when (mode) {
                    CellorThemeMode.System -> Res.string.theme_mode_system
                    CellorThemeMode.Light -> Res.string.theme_mode_light
                    CellorThemeMode.Dark -> Res.string.theme_mode_dark
                },
            ),
            onClick = onToggleMode,
            intent = ActionButtonIntent.Neutral,
            size = ActionButtonSize.Xs,
            modifier = Modifier.padding(end = CellorSpace.Inline.md),
        )
    }
}

private val NAV_BAR_HEIGHT = 60.dp

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = CellorTheme.typography.title.lg, color = CellorTheme.colors.text.primary)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSection() {
    val c = CellorTheme.colors
    SectionTitle("Color")
    val swatches = listOf(
        "brand.solid" to c.brand.solid, "brand.bg" to c.brand.bg, "text.primary" to c.text.primary,
        "text.secondary" to c.text.secondary, "text.link" to c.text.link, "surface.panel" to c.surface.panel,
        "surface.raised" to c.surface.raised, "border.default" to c.border.default,
        "status.success" to c.status.success.solid, "status.warning" to c.status.warning.solid,
        "status.danger" to c.status.danger.solid, "status.info" to c.status.info.solid,
        "market.up" to c.market.up.solid, "market.down" to c.market.down.solid,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.sm),
        verticalArrangement = Arrangement.spacedBy(CellorSpace.Stack.sm),
    ) {
        swatches.forEach { (name, color) -> Swatch(name, color) }
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(CellorSize.Avatar.lg)
                .background(color, RoundedCornerShape(CellorRadius.sm))
                .border(CellorLineWidth.border, CellorTheme.colors.border.subtle, RoundedCornerShape(CellorRadius.sm)),
        )
        Text(name, style = CellorTheme.typography.micro, color = CellorTheme.colors.text.tertiary)
    }
}

@Composable
private fun TypographySection() {
    val t = CellorTheme.typography
    SectionTitle("Typography")
    Column(verticalArrangement = Arrangement.spacedBy(CellorSpace.Stack.xs)) {
        listOf(
            "display.md 32/44" to t.display.md, "title.xl 24/32" to t.title.xl, "title.md 16/22" to t.title.md,
            "body.lg 16/24" to t.body.lg, "body.md 14/20" to t.body.md, "label.md 12/16" to t.label.md,
            "caption 12/16" to t.caption,
        ).forEach { (name, style) -> Text(name, style = style, color = CellorTheme.colors.text.primary) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonSection() {
    SectionTitle("ActionButton")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.sm),
        verticalArrangement = Arrangement.spacedBy(CellorSpace.Stack.sm),
    ) {
        ActionButtonIntent.entries.forEach { intent ->
            ActionButton(label = intent.name, onClick = {}, intent = intent)
        }
        ActionButtonIntent.entries.forEach { intent ->
            ActionButton(label = intent.name, onClick = {}, intent = intent, variant = ActionButtonVariant.Outline)
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionButtonSize.entries.forEach { size ->
            ActionButton(label = size.name, onClick = {}, size = size, intent = ActionButtonIntent.Brand)
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionButton("Next", onClick = {}, trailingIcon = Icons.AutoMirrored.Filled.ArrowForward)
        ActionButton("Loading", onClick = {}, loading = true, loadingLabel = "Loading")
        ActionButton("Disabled", onClick = {}, enabled = false)
        ActionIconButton(Icons.Default.Add, contentDescription = "Add", onClick = {}, intent = ActionButtonIntent.Brand)
    }
    ActionButton(
        label = "Brand / Lg",
        onClick = {},
        intent = ActionButtonIntent.Brand,
        size = ActionButtonSize.Lg,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillSection() {
    SectionTitle("StatusPill")
    StatusPillAppearance.entries.forEach { appearance ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.sm)) {
            StatusPillTone.entries.forEach { tone ->
                StatusPill(label = tone.name, tone = tone, appearance = appearance)
            }
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CellorSpace.Inline.sm),
        verticalArrangement = Arrangement.spacedBy(CellorSpace.Stack.sm),
    ) {
        StatusPill("Pill", StatusPillTone.Brand, shape = StatusPillShape.Pill, icon = Icons.Default.Check)
        StatusPill("Small", StatusPillTone.Info, size = StatusPillSize.Sm)
        StatusPill("XS", StatusPillTone.Success, size = StatusPillSize.Xs)
        StatusPill("Dismissible", StatusPillTone.Neutral, onDismiss = {})
        StatusPill("Serious", StatusPillTone.Danger, shape = StatusPillShape.Dot)
        StatusPill("Good", StatusPillTone.Success, shape = StatusPillShape.Dot)
    }
}

@Composable
private fun CardSection() {
    SectionTitle("CellorCard")
    CellorCardSurface.entries.forEach { surface ->
        CellorCard(surface = surface, modifier = Modifier.fillMaxWidth()) {
            Text(
                "surface = ${surface.name}",
                style = CellorTheme.typography.cardTitle,
                color = CellorTheme.colors.text.primary,
                modifier = Modifier.padding(vertical = CellorSpace.Stack.xs),
            )
        }
    }
}
