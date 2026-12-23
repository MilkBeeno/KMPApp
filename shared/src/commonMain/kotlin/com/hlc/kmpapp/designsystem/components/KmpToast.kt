package com.hlc.kmpapp.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import com.hlc.kmpapp.designsystem.foundation.KmpComponentTokens
import com.hlc.kmpapp.designsystem.foundation.KmpMotion
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.foundation.KmpZIndex
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import kotlinx.coroutines.delay

/** 提示的状态。同一时间只显示一条，新的提示立即替换旧的并重新计时。 */
@Stable
internal class KmpToastState {
    var message: String by mutableStateOf("")
        private set
    var visible: Boolean by mutableStateOf(false)
        private set
    internal var showCount: Int by mutableIntStateOf(0)
        private set

    fun show(message: String) {
        this.message = message
        visible = true
        showCount++
    }

    fun dismiss() {
        visible = false
    }
}

/** 放在页面最外层的 Box 里，覆盖整个页面但不拦截点击。提示显示在底部，键盘弹出时在键盘上方。 */
@Composable
internal fun KmpToastHost(state: KmpToastState, modifier: Modifier = Modifier) {
    LaunchedEffect(state, state.showCount) {
        if (state.visible) {
            delay(KMP_TOAST_DURATION_MS)
            state.dismiss()
        }
    }
    Box(
        // 靠下显示：居中的话，键盘弹出时正好盖住正在填的输入框
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxSize()
            .zIndex(KmpZIndex.toast)
            .safeDrawingPadding()
            .padding(KmpSpace.Inset.xl),
    ) {
        AnimatedVisibility(
            visible = state.visible,
            enter = fadeIn(tween(KmpMotion.Toast.enter.durationMillis, easing = KmpMotion.Toast.enter.easing)),
            exit = fadeOut(tween(KmpMotion.Toast.exit.durationMillis, easing = KmpMotion.Toast.exit.easing)),
        ) {
            Text(
                text = state.message,
                style = KmpTheme.typography.body.md,
                color = KmpTheme.colors.text.onFeedback,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .background(KmpTheme.colors.surface.toast, RoundedCornerShape(KmpComponentTokens.Toast.radius))
                    .padding(horizontal = KmpSpace.Inset.md, vertical = KmpSpace.Inset.sm),
            )
        }
    }
}

/** 与 Android 的长提示时长一致。 */
internal const val KMP_TOAST_DURATION_MS: Long = 3_500
