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
    if (!poll { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }) {
        throw AssertionError("${MAX_POLLS * POLL_INTERVAL_MS} ms 内没有出现：${matcher.description}")
    }
}

/** 等到没有节点满足 [matcher]。状态在别的线程上更新时，只等界面空闲是不够的。 */
@OptIn(ExperimentalTestApi::class)
internal suspend fun ComposeUiTest.awaitNoNode(matcher: SemanticsMatcher) {
    if (!poll { onAllNodes(matcher).fetchSemanticsNodes().isEmpty() }) {
        throw AssertionError("${MAX_POLLS * POLL_INTERVAL_MS} ms 后仍然存在：${matcher.description}")
    }
}

@OptIn(ExperimentalTestApi::class)
private suspend fun ComposeUiTest.poll(condition: () -> Boolean): Boolean {
    repeat(MAX_POLLS) {
        waitForIdle()
        if (condition()) return true
        withContext(Dispatchers.Default) { delay(POLL_INTERVAL_MS) }
    }
    return false
}
