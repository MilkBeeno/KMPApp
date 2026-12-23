package com.hlc.kmpapp.devtools.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.dev_tools_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * 盖在页面上的悬浮球：轻点打开开发工具，按住可以拖到别处，松手后留在屏幕内。
 *
 * @param dragged 拖到的位置，没拖过时为 null。由外面保存，这样进出开发工具页后球还在原处；只在本次运行期间保持。
 */
@Composable
internal fun DevToolsBall(dragged: MutableState<Offset?>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding()) {
        val density = LocalDensity.current
        val ball = with(density) { KmpSize.Button.lg.toPx() }
        val margin = with(density) { KmpSpace.Page.Padding.X.md.toPx() }
        // 球的左上角最远能到哪
        val limit = Offset(
            (constraints.maxWidth - ball).coerceAtLeast(0f),
            (constraints.maxHeight - ball).coerceAtLeast(0f),
        )
        val currentLimit by rememberUpdatedState(limit)
        // 还没拖过时停在右侧偏下，不挡页面底部的主按钮
        val position = (dragged.value ?: Offset(limit.x - margin, limit.y * INITIAL_HEIGHT_RATIO)).within(limit)
        val currentPosition by rememberUpdatedState(position)
        val colors = KmpTheme.colors
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(position.x.roundToInt(), position.y.roundToInt()) }
                .size(KmpSize.Button.lg)
                .clip(CircleShape)
                .background(colors.text.primary)
                .testTag(DevToolsTestTags.BALL)
                .pointerInput(Unit) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        dragged.value = (currentPosition + amount).within(currentLimit)
                    }
                }
                .clickable(role = Role.Button, onClick = onClick),
        ) {
            Icon(
                KmpIcons.Settings,
                contentDescription = stringResource(Res.string.dev_tools_title),
                tint = colors.contrast.onInverseSurface,
                modifier = Modifier.size(KmpSize.Icon.md),
            )
        }
    }
}

private fun Offset.within(limit: Offset): Offset = Offset(x.coerceIn(0f, limit.x), y.coerceIn(0f, limit.y))

private const val INITIAL_HEIGHT_RATIO = 0.82f
