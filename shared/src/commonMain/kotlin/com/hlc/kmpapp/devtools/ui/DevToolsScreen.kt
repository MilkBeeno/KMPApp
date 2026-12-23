package com.hlc.kmpapp.devtools.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.hlc.kmpapp.core.config.ApiEndpoint
import com.hlc.kmpapp.designsystem.components.KmpBottomSheet
import com.hlc.kmpapp.designsystem.foundation.KmpLineWidth
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.designsystem.theme.KmpThemeMode
import com.hlc.kmpapp.devtools.ApiHostOption
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.design_system_entry
import com.hlc.kmpapp.resources.dev_tools_default
import com.hlc.kmpapp.resources.dev_tools_host
import com.hlc.kmpapp.resources.dev_tools_not_configured
import com.hlc.kmpapp.resources.dev_tools_theme
import com.hlc.kmpapp.resources.dev_tools_title
import com.hlc.kmpapp.resources.theme_mode_dark
import com.hlc.kmpapp.resources.theme_mode_light
import com.hlc.kmpapp.resources.theme_mode_system
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * @property buildDefault 构建时配置的后端；可选列表里没有它时，弹窗里单独给一行用来换回去。
 */
internal class DevToolsUiState(
    val themeMode: KmpThemeMode,
    val endpoint: ApiEndpoint,
    val hostOptions: List<ApiHostOption>,
    val buildDefault: ApiEndpoint,
)

internal class DevToolsActions(
    val onOpenDesignSystem: () -> Unit = {},
    val onThemeMode: (KmpThemeMode) -> Unit = {},
    val onSelectHost: (ApiHostOption) -> Unit = {},
    val onBuildDefault: () -> Unit = {},
)

/**
 * 开发工具页：设计系统预览的入口、主题、接口域名。只在打开了构建开关的包里能进来。
 * 主题和域名各占一行，显示当前值，点开后在底部弹窗里选。
 */
@Composable
internal fun DevToolsScreen(
    state: DevToolsUiState,
    actions: DevToolsActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var themeOpen by rememberSaveable { mutableStateOf(false) }
    var hostOpen by rememberSaveable { mutableStateOf(false) }
    FormPage(modifier = modifier, title = stringResource(Res.string.dev_tools_title), onBack = onBack) {
        ToolRow(
            label = stringResource(Res.string.design_system_entry),
            tag = DevToolsTestTags.DESIGN_SYSTEM,
            trailing = KmpIcons.ChevronRight,
            onClick = actions.onOpenDesignSystem,
        )
        Divider()
        ToolRow(
            label = stringResource(Res.string.dev_tools_theme),
            detail = stringResource(state.themeMode.label),
            tag = DevToolsTestTags.THEME,
            trailing = KmpIcons.ChevronRight,
            onClick = { themeOpen = true },
        )
        Divider()
        ToolRow(
            label = stringResource(Res.string.dev_tools_host),
            detail = state.endpoint.baseUrl.ifEmpty { stringResource(Res.string.dev_tools_not_configured) },
            tag = DevToolsTestTags.HOST,
            trailing = KmpIcons.ChevronRight,
            onClick = { hostOpen = true },
        )
    }
    if (themeOpen) ThemeSheet(state.themeMode, actions.onThemeMode, onDismiss = { themeOpen = false })
    if (hostOpen) HostSheet(state, actions, onDismiss = { hostOpen = false })
}

private val KmpThemeMode.label: StringResource
    get() = when (this) {
        KmpThemeMode.System -> Res.string.theme_mode_system
        KmpThemeMode.Light -> Res.string.theme_mode_light
        KmpThemeMode.Dark -> Res.string.theme_mode_dark
    }

@Composable
private fun ThemeSheet(current: KmpThemeMode, onSelect: (KmpThemeMode) -> Unit, onDismiss: () -> Unit) {
    KmpBottomSheet(title = stringResource(Res.string.dev_tools_theme), onDismiss = onDismiss) { close ->
        SheetRows {
            KmpThemeMode.entries.forEachIndexed { index, mode ->
                if (index > 0) Divider()
                ChoiceRow(
                    label = stringResource(mode.label),
                    selected = mode == current,
                    tag = DevToolsTestTags.theme(mode.name),
                    onClick = {
                        onSelect(mode)
                        close()
                    },
                )
            }
        }
    }
}

@Composable
private fun HostSheet(state: DevToolsUiState, actions: DevToolsActions, onDismiss: () -> Unit) {
    KmpBottomSheet(title = stringResource(Res.string.dev_tools_host), onDismiss = onDismiss) { close ->
        SheetRows {
            state.hostOptions.forEachIndexed { index, option ->
                if (index > 0) Divider()
                ChoiceRow(
                    label = option.name,
                    detail = option.endpoint.baseUrl,
                    selected = option.endpoint == state.endpoint,
                    tag = DevToolsTestTags.host(index),
                    onClick = {
                        actions.onSelectHost(option)
                        close()
                    },
                )
            }
            // 列表里已经有构建默认的那一套时，不再重复给一行
            if (state.hostOptions.none { it.endpoint == state.buildDefault }) {
                if (state.hostOptions.isNotEmpty()) Divider()
                ChoiceRow(
                    label = stringResource(Res.string.dev_tools_default),
                    detail = state.buildDefault.baseUrl.ifEmpty { stringResource(Res.string.dev_tools_not_configured) },
                    selected = state.endpoint == state.buildDefault,
                    tag = DevToolsTestTags.DEFAULT_HOST,
                    onClick = {
                        actions.onBuildDefault()
                        close()
                    },
                )
            }
        }
    }
}

/** 弹窗里的选项列表：选项多时可以滚动，底部留出间距。 */
@Composable
private fun SheetRows(content: @Composable ColumnScope.() -> Unit) {
    Column(
        content = content,
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KmpSpace.Page.Padding.X.md)
            .padding(bottom = KmpSpace.Stack.lg),
    )
}

@Composable
private fun Divider() = HorizontalDivider(thickness = KmpLineWidth.divider, color = KmpTheme.colors.border.default)

/** 可以选中的一行：选中时右边有对勾，读屏也会念出选中状态，不只靠颜色。 */
@Composable
private fun ChoiceRow(label: String, selected: Boolean, tag: String, onClick: () -> Unit, detail: String? = null) {
    ToolRow(
        label = label,
        detail = detail,
        tag = tag,
        trailing = if (selected) KmpIcons.Check else null,
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected },
    )
}

@Composable
private fun ToolRow(
    label: String,
    tag: String,
    trailing: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val colors = KmpTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.lg),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = KmpSize.ListItem.minHeight)
            .testTag(tag)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = KmpTheme.typography.body.lg, color = colors.text.primary)
            if (detail != null) Text(detail, style = KmpTheme.typography.caption, color = colors.text.secondary)
        }
        if (trailing != null) {
            Icon(trailing, contentDescription = null, tint = colors.icon.secondary, modifier = Modifier.size(KmpSize.ListItem.trailingIcon))
        }
    }
}

@Preview
@Composable
private fun DevToolsScreenPreview() {
    val beta = ApiHostOption("Beta", ApiEndpoint("https://beta.example.com", "beta"))
    val state = DevToolsUiState(
        themeMode = KmpThemeMode.System,
        endpoint = beta.endpoint,
        hostOptions = listOf(ApiHostOption("Release", ApiEndpoint("https://api.example.com")), beta),
        buildDefault = ApiEndpoint("https://api.example.com"),
    )
    AppTheme { DevToolsScreen(state, DevToolsActions(), onBack = {}) }
}
