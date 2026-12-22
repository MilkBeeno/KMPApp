package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.testing.UiTestBase
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KmpFeedbackUiTest : UiTestBase() {
    @Test
    fun toastDisappearsAfterItsDuration() = runComposeUiTest {
        val state = KmpToastState()
        setContent { KmpTheme { KmpToastHost(state) } }
        mainClock.autoAdvance = false

        showNow(state, "Saved")
        mainClock.advanceTimeBy(KMP_TOAST_DURATION_MS - 500)
        waitForIdle()
        onNodeWithText("Saved").assertIsDisplayed()

        mainClock.advanceTimeBy(1_500)
        waitForIdle()
        onNodeWithText("Saved").assertDoesNotExist()
    }

    @Test
    fun newToastRestartsTheTimer() = runComposeUiTest {
        val state = KmpToastState()
        setContent { KmpTheme { KmpToastHost(state) } }
        mainClock.autoAdvance = false

        showNow(state, "First")
        mainClock.advanceTimeBy(KMP_TOAST_DURATION_MS - 500)
        waitForIdle()
        showNow(state, "Second")
        mainClock.advanceTimeBy(KMP_TOAST_DURATION_MS - 500)
        waitForIdle()

        onNodeWithText("First").assertDoesNotExist()
        onNodeWithText("Second").assertIsDisplayed()
    }

    @Test
    fun loadingOverlayBlocksClicksBelow() = runComposeUiTest {
        var loading by mutableStateOf(true)
        var clicks = 0
        setContent {
            KmpTheme {
                Box(Modifier.fillMaxSize()) {
                    KmpTextButton("Submit", onClick = { clicks++ })
                    KmpLoadingOverlay(visible = loading)
                }
            }
        }

        onNodeWithText("Submit").performTouchInput { click() }
        assertEquals(0, clicks)

        loading = false
        onNodeWithText("Submit").performTouchInput { click() }
        assertEquals(1, clicks)
    }

    @Test
    fun sheetReportsDismissOnceAfterClosing() = runComposeUiTest {
        var open by mutableStateOf(true)
        var dismissals = 0
        setContent {
            KmpTheme {
                if (open) {
                    KmpBottomSheet(title = "Region", onDismiss = { dismissals++; open = false }) { close ->
                        KmpTextButton("Singapore", onClick = close)
                    }
                }
            }
        }

        // 面板在独立窗口里，Robolectric 不会把触摸派发过去，所以直接触发点击语义
        onNodeWithText("Singapore").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        assertEquals(1, dismissals)
        onNodeWithText("Singapore").assertDoesNotExist()
    }

    @Test
    fun dialogButtonsReportTheChoice() = runComposeUiTest {
        val choices = mutableListOf<String>()
        setContent {
            KmpTheme {
                KmpDialog(
                    message = "Log out?",
                    confirmLabel = "Confirm",
                    dismissLabel = "Cancel",
                    onConfirm = { choices += "confirm" },
                    onDismiss = { choices += "dismiss" },
                )
            }
        }

        onNodeWithText("Confirm").performClick()
        onNodeWithText("Cancel").performClick()

        assertEquals(listOf("confirm", "dismiss"), choices)
    }

    /** 停掉自动时钟后，Android 要先走一帧并完成布局，提示才算显示出来。 */
    private fun ComposeUiTest.showNow(state: KmpToastState, message: String) {
        runOnIdle { state.show(message) }
        mainClock.advanceTimeByFrame()
        waitForIdle()
    }
}
