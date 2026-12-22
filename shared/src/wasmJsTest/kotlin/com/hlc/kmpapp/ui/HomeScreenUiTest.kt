package com.hlc.kmpapp.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.App
import com.hlc.kmpapp.counter.CounterTestTags
import com.hlc.kmpapp.testing.Verifies
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// runComposeUiTest 在 Web 上返回 JS Promise，需要额外的 Wasm 互操作 opt-in
@OptIn(ExperimentalTestApi::class, ExperimentalWasmJsInterop::class)
class HomeScreenUiTest {
    @Test
    @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")
    fun clickingCounterShowsOneClick() = runComposeUiTest {
        setContent { App() }
        val counter = onNodeWithTag(CounterTestTags.INCREMENT_BUTTON)

        awaitCounterText("Clicked 0 times")
        counter.performClick()

        counter.assertTextEquals("Clicked 1 times")
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC1")
    fun resetReturnsCountToZero() = runComposeUiTest {
        setContent { App() }
        val counter = onNodeWithTag(CounterTestTags.INCREMENT_BUTTON)
        awaitCounterText("Clicked 0 times")
        repeat(3) { counter.performClick() }
        counter.assertTextEquals("Clicked 3 times")

        onNodeWithTag(CounterTestTags.RESET_BUTTON).performClick()

        counter.assertTextEquals("Clicked 0 times")
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC2")
    fun resetIsDisabledAtZero() = runComposeUiTest {
        setContent { App() }

        onNodeWithTag(CounterTestTags.RESET_BUTTON).assertIsNotEnabled()
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC3")
    fun resetBecomesEnabledAfterCounting() = runComposeUiTest {
        setContent { App() }

        onNodeWithTag(CounterTestTags.INCREMENT_BUTTON).performClick()

        onNodeWithTag(CounterTestTags.RESET_BUTTON).assertIsEnabled()
    }

    /**
     * Web 上字符串资源靠 fetch 异步加载。waitUntil 会占住唯一的 JS 线程、让 fetch 永远完不成，
     * 所以这里每轮让出真实时间（Dispatchers.Default 在浏览器里走 setTimeout）再查一次。
     */
    private suspend fun ComposeUiTest.awaitCounterText(text: String) {
        repeat(MAX_POLLS) {
            awaitIdle()
            val shown = onAllNodes(hasTestTag(CounterTestTags.INCREMENT_BUTTON) and hasText(text))
                .fetchSemanticsNodes()
                .isNotEmpty()
            if (shown) return
            withContext(Dispatchers.Default) { delay(POLL_INTERVAL_MS) }
        }
        throw AssertionError("计数按钮在 ${MAX_POLLS * POLL_INTERVAL_MS} ms 内没有显示「$text」")
    }

    private companion object {
        const val MAX_POLLS = 100
        const val POLL_INTERVAL_MS = 50L
    }
}
