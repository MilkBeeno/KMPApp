package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import com.hlc.kmpapp.auth.domain.Area
import com.hlc.kmpapp.auth.domain.AreaCatalog
import com.hlc.kmpapp.designsystem.components.KmpBottomSheet
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.area_dial_code
import com.hlc.kmpapp.resources.area_dial_code_value
import com.hlc.kmpapp.resources.area_no_results
import com.hlc.kmpapp.resources.area_search
import com.hlc.kmpapp.resources.area_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** 手机号输入框前面的区号：点它打开国家 / 地区面板。还没有区号时只显示加号。 */
@Composable
internal fun DialCodeButton(dialCode: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.area_dial_code)
    val value = stringResource(Res.string.area_dial_code_value, dialCode)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // 还没有区号时只有一个加号，也要够大、好点
        modifier = modifier
            .defaultMinSize(minWidth = KmpSize.Button.md, minHeight = KmpSize.Button.md)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$label, $value" },
    ) {
        Text(value, style = KmpTheme.typography.body.lg, color = KmpTheme.colors.text.primary)
        Icon(
            KmpIcons.ArrowDropDown,
            contentDescription = null,
            tint = KmpTheme.colors.icon.secondary,
            modifier = Modifier.size(KmpSize.Icon.sm),
        )
    }
}

/** 国家 / 地区面板。选中一项后收起，并把它的区号交给 [onSelect]。 */
@Composable
internal fun AreaPickerSheet(selectedDialCode: String, onSelect: (Area) -> Unit, onDismiss: () -> Unit) {
    KmpBottomSheet(title = stringResource(Res.string.area_title), onDismiss = onDismiss) { close ->
        AreaPickerContent(selectedDialCode) { area ->
            onSelect(area)
            close()
        }
    }
}

/** 面板里的内容：搜索框、按首字母分组的列表和右侧的字母索引。 */
@Composable
internal fun ColumnScope.AreaPickerContent(selectedDialCode: String, onSelect: (Area) -> Unit) {
    var query by remember { mutableStateOf("") }
    val groups = remember(query) { AreaCatalog.search(query).groupBy { it.initial } }
    // 每个分组的标题在列表里排第几项，字母索引靠它跳转
    val headerIndex = remember(groups) {
        var index = 0
        groups.mapValues { (_, areas) -> index.also { index += areas.size + 1 } }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // 换了关键字就从头看结果
    LaunchedEffect(query) { listState.scrollToItem(0) }

    KmpTextField(
        value = query,
        onValueChange = { query = it },
        label = stringResource(Res.string.area_search),
        clearable = true,
        imeAction = ImeAction.Search,
        fieldTestTag = AuthTestTags.AREA_SEARCH,
        leading = {
            Icon(
                KmpIcons.Search,
                contentDescription = null,
                tint = KmpTheme.colors.icon.secondary,
                modifier = Modifier.size(KmpSize.Icon.sm),
            )
        },
        modifier = Modifier.padding(horizontal = KmpSpace.Page.Padding.X.md, vertical = KmpSpace.Stack.sm),
    )
    if (groups.isEmpty()) {
        Text(
            stringResource(Res.string.area_no_results, query.trim()),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(KmpSpace.Inset.xl),
        )
        return
    }
    Row(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(state = listState, modifier = Modifier.weight(1f).testTag(AuthTestTags.AREA_LIST)) {
            groups.forEach { (initial, areas) ->
                item(key = initial.toString()) { GroupHeader(initial) }
                items(areas.size, key = { areas[it].countryCode }) { index ->
                    AreaRow(areas[index], selected = areas[index].dialCode == selectedDialCode, onSelect)
                }
            }
        }
        // 搜索时结果不多，而且键盘占了地方，字母会挤得看不清，所以不显示索引
        if (query.isBlank()) Column(
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight().width(KmpSize.Icon.lg),
        ) {
            groups.keys.forEach { initial ->
                Text(
                    initial.toString(),
                    style = KmpTheme.typography.caption,
                    color = KmpTheme.colors.text.link,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag(AuthTestTags.areaIndex(initial))
                        .clickable(role = Role.Button) {
                            scope.launch { listState.scrollToItem(headerIndex.getValue(initial)) }
                        },
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(initial: Char) {
    Text(
        initial.toString(),
        style = KmpTheme.typography.title.md,
        color = KmpTheme.colors.text.secondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KmpSpace.Page.Padding.X.md, vertical = KmpSpace.Stack.sm)
            .testTag(AuthTestTags.areaGroup(initial))
            .semantics { heading() },
    )
}

@Composable
private fun AreaRow(area: Area, selected: Boolean, onSelect: (Area) -> Unit) {
    val colors = KmpTheme.colors
    val color = if (selected) colors.text.link else colors.text.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.md),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = KmpSize.Input.countryRowMinHeight)
            .testTag(AuthTestTags.areaRow(area.countryCode))
            .clickable(role = Role.Button) { onSelect(area) }
            .semantics { this.selected = selected }
            .padding(horizontal = KmpSpace.Page.Padding.X.md),
    ) {
        Text(area.name, style = KmpTheme.typography.body.lg, color = color, modifier = Modifier.weight(1f))
        Text(
            stringResource(Res.string.area_dial_code_value, area.dialCode),
            style = KmpTheme.typography.body.lg,
            color = if (selected) color else colors.text.secondary,
        )
        // 选中的行多一个对勾，不只靠颜色区分
        Box(Modifier.size(KmpSize.Icon.sm)) {
            if (selected) Icon(KmpIcons.Check, contentDescription = null, tint = color)
        }
    }
}
