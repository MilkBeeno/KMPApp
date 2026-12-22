package com.hlc.kmpapp.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.App
import com.hlc.kmpapp.counter.CounterTestTags
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.testSession
import kotlin.test.Test

/**
 * 旋转屏幕只在 Android 上会销毁并重建界面，所以这条验收只在 Android 上测。
 * 用状态保存与恢复来模拟重建；iOS 与 Web 的测试环境不提供这套机制。
 */
@OptIn(ExperimentalTestApi::class)
class HomeScreenRestorationTest : UiTestBase() {
    @Test
    @Verifies("REQ-APP-COUNTER-INCREMENT/AC2")
    fun countSurvivesRecreation() = runComposeUiTest {
        val container = FakeBackend(testSession()) { replySignedIn(it) }.container
        val restoration = StateRestorationTester(this)
        restoration.setContent { App(container) }
        val counter = onNodeWithTag(CounterTestTags.INCREMENT_BUTTON)
        repeat(3) { counter.performClick() }
        counter.assertTextEquals("Clicked 3 times")

        restoration.emulateSaveAndRestore()

        onNodeWithTag(CounterTestTags.INCREMENT_BUTTON).assertTextEquals("Clicked 3 times")
    }
}
