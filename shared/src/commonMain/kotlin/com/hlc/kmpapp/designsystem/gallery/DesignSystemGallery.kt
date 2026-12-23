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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.ActionButtonVariant
import com.hlc.kmpapp.designsystem.components.ActionIconButton
import com.hlc.kmpapp.designsystem.components.KmpCard
import com.hlc.kmpapp.designsystem.components.KmpCardSurface
import com.hlc.kmpapp.designsystem.components.KmpLoadingOverlay
import com.hlc.kmpapp.designsystem.components.KmpNavBar
import com.hlc.kmpapp.designsystem.components.KmpToastHost
import com.hlc.kmpapp.designsystem.components.KmpToastState
import com.hlc.kmpapp.designsystem.foundation.KmpLineWidth
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.designsystem.theme.KmpThemeMode
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.design_system_title
import com.hlc.kmpapp.resources.gallery_button_add
import com.hlc.kmpapp.resources.gallery_button_disabled
import com.hlc.kmpapp.resources.gallery_button_loading
import com.hlc.kmpapp.resources.gallery_button_next
import com.hlc.kmpapp.resources.gallery_card_surface
import com.hlc.kmpapp.resources.gallery_heading
import com.hlc.kmpapp.resources.gallery_section_color
import com.hlc.kmpapp.resources.gallery_section_typography
import com.hlc.kmpapp.resources.theme_mode_dark
import com.hlc.kmpapp.resources.theme_mode_light
import com.hlc.kmpapp.resources.theme_mode_system
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * App 内的设计系统预览页：顶栏带返回和主题切换（跟随系统 → 浅色 → 深色）。
 */
@Composable
internal fun DesignSystemGalleryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var modeIndex by rememberSaveable { mutableIntStateOf(KmpThemeMode.System.ordinal) }
    val mode = KmpThemeMode.entries[modeIndex]
    DesignSystemGallery(
        mode = mode,
        modifier = modifier.safeDrawingPadding(),
        topBar = {
            GalleryTopBar(
                mode = mode,
                onBack = onBack,
                onToggleMode = { modeIndex = (modeIndex + 1) % KmpThemeMode.entries.size },
            )
        },
    )
}

/**
 * 设计系统预览内容：颜色、字体与各组件的全部样式。
 * 自带 [KmpTheme]，因此可以独立于 App 主题切换明暗。
 */
@Composable
internal fun DesignSystemGallery(
    mode: KmpThemeMode = KmpThemeMode.System,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
) {
    KmpTheme(mode = mode) {
        val colors = KmpTheme.colors
        val toast = remember { KmpToastState() }
        var loading by remember { mutableStateOf(false) }
        LaunchedEffect(loading) {
            if (loading) {
                delay(DEMO_LOADING_MS)
                loading = false
            }
        }
        Box(Modifier.fillMaxSize().background(colors.surface.canvas)) {
            Column(modifier = Modifier.fillMaxSize().then(modifier)) {
                topBar()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(KmpSpace.Page.Padding.X.md),
                    verticalArrangement = Arrangement.spacedBy(KmpSpace.Section.sm),
                ) {
                    Text(stringResource(Res.string.gallery_heading), style = KmpTheme.typography.display.sm, color = colors.text.primary)
                    ColorSection()
                    TypographySection()
                    ButtonSection()
                    CardSection()
                    FieldSection()
                    IconSection()
                    FeedbackSection(onShowToast = toast::show, onShowLoading = { loading = true })
                }
            }
            KmpLoadingOverlay(visible = loading)
            KmpToastHost(toast)
        }
    }
}

private const val DEMO_LOADING_MS = 2_000L

@Composable
private fun GalleryTopBar(mode: KmpThemeMode, onBack: () -> Unit, onToggleMode: () -> Unit) {
    KmpNavBar(title = stringResource(Res.string.design_system_title), onBack = onBack) {
        ActionButton(
            label = stringResource(
                when (mode) {
                    KmpThemeMode.System -> Res.string.theme_mode_system
                    KmpThemeMode.Light -> Res.string.theme_mode_light
                    KmpThemeMode.Dark -> Res.string.theme_mode_dark
                },
            ),
            onClick = onToggleMode,
            intent = ActionButtonIntent.Neutral,
            size = ActionButtonSize.Xs,
            modifier = Modifier.padding(end = KmpSpace.Inline.md),
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = KmpTheme.typography.title.lg, color = KmpTheme.colors.text.primary)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSection() {
    val c = KmpTheme.colors
    SectionTitle(stringResource(Res.string.gallery_section_color))
    val swatches = listOf(
        "brand.solid" to c.brand.solid, "brand.bg" to c.brand.bg, "text.primary" to c.text.primary,
        "text.secondary" to c.text.secondary, "text.link" to c.text.link, "surface.panel" to c.surface.panel,
        "surface.raised" to c.surface.raised, "border.default" to c.border.default,
        "status.success" to c.status.success.solid, "status.warning" to c.status.warning.solid,
        "status.danger" to c.status.danger.solid, "status.info" to c.status.info.solid,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm),
        verticalArrangement = Arrangement.spacedBy(KmpSpace.Stack.sm),
    ) {
        swatches.forEach { (name, color) -> Swatch(name, color) }
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(KmpSize.Avatar.lg)
                .background(color, RoundedCornerShape(KmpRadius.sm))
                .border(KmpLineWidth.border, KmpTheme.colors.border.subtle, RoundedCornerShape(KmpRadius.sm)),
        )
        Text(name, style = KmpTheme.typography.micro, color = KmpTheme.colors.text.tertiary)
    }
}

@Composable
private fun TypographySection() {
    val t = KmpTheme.typography
    SectionTitle(stringResource(Res.string.gallery_section_typography))
    Column(verticalArrangement = Arrangement.spacedBy(KmpSpace.Stack.xs)) {
        listOf(
            "display.md 32/44" to t.display.md, "title.xl 24/32" to t.title.xl, "title.md 16/22" to t.title.md,
            "body.lg 16/24" to t.body.lg, "body.md 14/20" to t.body.md, "label.md 12/16" to t.label.md,
            "caption 12/16" to t.caption,
        ).forEach { (name, style) -> Text(name, style = style, color = KmpTheme.colors.text.primary) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonSection() {
    SectionTitle("ActionButton")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm),
        verticalArrangement = Arrangement.spacedBy(KmpSpace.Stack.sm),
    ) {
        ActionButtonIntent.entries.forEach { intent ->
            ActionButton(label = intent.name, onClick = {}, intent = intent)
        }
        ActionButtonIntent.entries.forEach { intent ->
            ActionButton(label = intent.name, onClick = {}, intent = intent, variant = ActionButtonVariant.Outline)
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionButtonSize.entries.forEach { size ->
            ActionButton(label = size.name, onClick = {}, size = size, intent = ActionButtonIntent.Brand)
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionButton(
            stringResource(Res.string.gallery_button_next),
            onClick = {},
            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
        )
        val loading = stringResource(Res.string.gallery_button_loading)
        ActionButton(loading, onClick = {}, loading = true, loadingLabel = loading)
        ActionButton(stringResource(Res.string.gallery_button_disabled), onClick = {}, enabled = false)
        ActionIconButton(
            Icons.Default.Add,
            contentDescription = stringResource(Res.string.gallery_button_add),
            onClick = {},
            intent = ActionButtonIntent.Brand,
        )
    }
    ActionButton(
        label = "${ActionButtonIntent.Brand.name} / ${ActionButtonSize.Lg.name}",
        onClick = {},
        intent = ActionButtonIntent.Brand,
        size = ActionButtonSize.Lg,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CardSection() {
    SectionTitle("KmpCard")
    KmpCardSurface.entries.forEach { surface ->
        KmpCard(surface = surface, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(Res.string.gallery_card_surface, surface.name),
                style = KmpTheme.typography.cardTitle,
                color = KmpTheme.colors.text.primary,
                modifier = Modifier.padding(vertical = KmpSpace.Stack.xs),
            )
        }
    }
}
