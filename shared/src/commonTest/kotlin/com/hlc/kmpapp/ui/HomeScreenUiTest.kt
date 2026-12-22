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
import com.hlc.kmpapp.counter.CounterTestTags
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.testSession
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class HomeScreenUiTest : UiTestBase() {
    @Test
    @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")
    fun clickingCounterShowsOneClick() = runAppTest(signedIn()) {
        val counter = onNodeWithTag(CounterTestTags.INCREMENT_BUTTON)

        awaitCounterText("Clicked 0 times")
        counter.performClick()

        counter.assertTextEquals("Clicked 1 times")
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC1")
    fun resetReturnsCountToZero() = runAppTest(signedIn()) {
        val counter = onNodeWithTag(CounterTestTags.INCREMENT_BUTTON)
        awaitCounterText("Clicked 0 times")
        repeat(3) { counter.performClick() }
        counter.assertTextEquals("Clicked 3 times")

        onNodeWithTag(CounterTestTags.RESET_BUTTON).performClick()

        counter.assertTextEquals("Clicked 0 times")
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC2")
    fun resetIsDisabledAtZero() = runAppTest(signedIn()) {

        onNodeWithTag(CounterTestTags.RESET_BUTTON).assertIsNotEnabled()
    }

    @Test
    @Verifies("REQ-APP-COUNTER-RESET/AC3")
    fun resetBecomesEnabledAfterCounting() = runAppTest(signedIn()) {

        onNodeWithTag(CounterTestTags.INCREMENT_BUTTON).performClick()

        onNodeWithTag(CounterTestTags.RESET_BUTTON).assertIsEnabled()
    }

    private fun signedIn() = FakeBackend(testSession()) { replySignedIn(it) }

    private suspend fun ComposeUiTest.awaitCounterText(text: String) =
        awaitNode(hasTestTag(CounterTestTags.INCREMENT_BUTTON) and hasText(text))
}
