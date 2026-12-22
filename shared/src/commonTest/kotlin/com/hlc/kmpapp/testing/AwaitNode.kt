package com.hlc.kmpapp.testing

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val MAX_POLLS = 100
private const val POLL_INTERVAL_MS = 50L

/**
 * 等到有节点满足 [matcher]。
 *
 * Web 上字符串和图标资源靠 fetch 异步加载。waitUntil 会占住唯一的 JS 线程、让 fetch 永远完不成，
 * 所以这里每轮让出真实时间（Dispatchers.Default 在浏览器里走 setTimeout）再查一次。
 */
@OptIn(ExperimentalTestApi::class)
internal suspend fun ComposeUiTest.awaitNode(matcher: SemanticsMatcher) {
    repeat(MAX_POLLS) {
        waitForIdle()
        if (onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()) return
        withContext(Dispatchers.Default) { delay(POLL_INTERVAL_MS) }
    }
    throw AssertionError("${MAX_POLLS * POLL_INTERVAL_MS} ms 内没有出现：${matcher.description}")
}
