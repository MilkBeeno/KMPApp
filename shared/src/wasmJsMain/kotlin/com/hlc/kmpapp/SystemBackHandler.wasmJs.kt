@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.hlc.kmpapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember

/** 浏览器后退。 */
@Composable
internal actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val handler = remember { BrowserBack.Handler() }
    SideEffect {
        handler.enabled = enabled
        handler.onBack = onBack
        BrowserBack.sync()
    }
    DisposableEffect(handler) {
        BrowserBack.add(handler)
        onDispose { BrowserBack.remove(handler) }
    }
}

/**
 * 应用内能返回时，在浏览器历史里多垫一条记录；用户后退会先退掉它，由应用处理成返回上一页。
 * 应用已在最底层时撤掉这条记录，再后退就离开网站。不支持浏览器的前进。
 */
private object BrowserBack {
    class Handler {
        var enabled = false
        var onBack: () -> Unit = {}
    }

    private val handlers = mutableListOf<Handler>()
    private var listening = false

    /** 正在撤掉垫的记录：接下来那次后退事件是自己触发的，不是用户。 */
    private var removingGuard = false

    fun add(handler: Handler) {
        if (!listening) {
            listening = true
            listenPopState(::onPopState)
        }
        handlers += handler
        sync()
    }

    fun remove(handler: Handler) {
        handlers -= handler
        sync()
    }

    fun sync() {
        if (removingGuard) return
        val canGoBack = handlers.any { it.enabled }
        if (canGoBack && !hasGuard()) {
            pushGuard()
        } else if (!canGoBack && hasGuard()) {
            removingGuard = true
            goBack()
        }
    }

    private fun onPopState() {
        if (removingGuard) {
            removingGuard = false
        } else if (!hasGuard()) {
            // 后加入的在内层，优先处理
            handlers.lastOrNull { it.enabled }?.onBack?.invoke()
        }
        sync()
    }
}

private fun listenPopState(listener: () -> Unit): Unit = js("window.addEventListener('popstate', () => listener())")

private fun hasGuard(): Boolean = js("Boolean(window.history.state && window.history.state.kmpappGuard)")

private fun pushGuard(): Unit = js("window.history.pushState({ kmpappGuard: true }, '')")

private fun goBack(): Unit = js("window.history.back()")
