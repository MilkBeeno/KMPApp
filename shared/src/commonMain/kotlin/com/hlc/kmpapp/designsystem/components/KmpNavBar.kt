package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_back
import org.jetbrains.compose.resources.stringResource

/** 页面顶栏：内容高 60。[onBack] 为空时不显示返回按钮。状态栏留白由页面处理。 */
@Composable
internal fun KmpNavBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = KmpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(KmpSize.NavBar.height)
            .padding(horizontal = KmpSpace.Inline.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    KmpIcons.Back,
                    contentDescription = stringResource(Res.string.common_back),
                    tint = colors.icon.primary,
                    modifier = Modifier.size(KmpSize.Icon.header),
                )
            }
        } else {
            Spacer(Modifier.width(KmpSpace.Inline.md))
        }
        if (title != null) {
            Text(
                title,
                style = KmpTheme.typography.title.lg,
                color = colors.text.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        } else {
            // 不放空文字：读屏会停在一个什么都不念的节点上
            Spacer(Modifier.weight(1f))
        }
        actions()
    }
}
