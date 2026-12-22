package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_close
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * 从底部弹出的面板，带标题和关闭按钮。点遮罩、下拉、系统返回或点关闭都会收起，收起动画结束后调用 [onDismiss]。
 *
 * [content] 收到的 `close` 用来在选中某项后带动画收起。由调用方决定何时放进界面：`if (open) KmpBottomSheet(…)`。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KmpBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val colors = KmpTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val close: () -> Unit = {
        closing = true
        scope.launch { state.hide() }.invokeOnCompletion { if (state.isVisible) closing = false else onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // 内容再多也不顶到状态栏下面：留出状态栏，再留一段能看见后面页面的空隙
        modifier = modifier.statusBarsPadding().padding(top = KmpSize.Sheet.topReservedSpace),
        sheetState = state,
        shape = RoundedCornerShape(topStart = KmpRadius.sheet, topEnd = KmpRadius.sheet),
        containerColor = colors.surface.raised,
        contentColor = colors.text.primary,
        scrimColor = colors.overlay.backdrop,
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = KmpSpace.Stack.sm)
                    .size(KmpSize.Sheet.handleWidth, KmpSize.Sheet.handleHeight)
                    .background(colors.border.strong, CircleShape),
            )
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = KmpSize.Sheet.headerHeight)
                .padding(start = KmpSpace.Page.Padding.X.md, end = KmpSpace.Inline.sm),
        ) {
            Text(
                title,
                style = KmpTheme.typography.title.lg,
                color = colors.text.primary,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            FieldIconButton(KmpIcons.Close, stringResource(Res.string.common_close), onClick = close)
        }
        // 收起动画期间不再响应点击，避免连续选中两项
        Column(Modifier.fillMaxWidth().then(if (closing) Modifier.blockTouches() else Modifier)) { content(close) }
    }
}
