package com.hlc.kmpapp.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import com.hlc.kmpapp.SystemBackHandler
import com.hlc.kmpapp.designsystem.components.KmpLoadingOverlay
import com.hlc.kmpapp.designsystem.components.KmpNavBar
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme

/**
 * 表单类页面的骨架：顶栏固定，内容可滚动、宽屏时居中限宽，点空白处收起键盘。
 *
 * 安全区留白包含键盘，所以键盘弹出时内容区会变矮，靠滚动仍能看到按钮。
 */
@Composable
internal fun FormPage(
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    loading: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 请求进行中不让系统返回把页面关掉：请求可能已经到了服务端，页面一关结果就没人接了
    SystemBackHandler(enabled = loading) {}
    val focusManager = LocalFocusManager.current
    Surface(modifier = modifier.fillMaxSize(), color = KmpTheme.colors.surface.canvas) {
        Box {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
                    .safeDrawingPadding(),
            ) {
                if (title != null || onBack != null || actions != null) {
                    KmpNavBar(title = title, onBack = onBack, actions = actions ?: {})
                }
                Column(
                    content = content,
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .widthIn(max = KmpSize.Form.maxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = KmpSpace.Page.Padding.X.md, vertical = KmpSpace.Page.Padding.Y.lg),
                )
            }
            KmpLoadingOverlay(visible = loading)
        }
    }
}
