package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.foundation.KmpZIndex
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_loading
import org.jetbrains.compose.resources.stringResource

/**
 * 盖住整个页面的加载状态，放在页面最外层的 Box 里。显示时收起键盘并拦截下层的点击。
 *
 * 它只挡住触摸，读屏和键盘仍可能触发下层按钮，防重复提交要在 ViewModel 里判断。
 */
@Composable
internal fun KmpLoadingOverlay(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible) return
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { focusManager.clearFocus() }
    val description = stringResource(Res.string.common_loading)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .zIndex(KmpZIndex.modalStack)
            .blockTouches(),
    ) {
        Box(
            modifier = Modifier
                .background(KmpTheme.colors.surface.feedback, RoundedCornerShape(KmpRadius.panel))
                .padding(KmpSpace.Inset.lg),
        ) {
            CircularProgressIndicator(
                color = KmpTheme.colors.text.onFeedback,
                strokeWidth = KmpSize.Progress.ringStroke,
                modifier = Modifier.size(KmpSize.Progress.ringSm).semantics { contentDescription = description },
            )
        }
    }
}

/** 在子节点收到之前就吃掉所有触摸和点击。 */
internal fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}
