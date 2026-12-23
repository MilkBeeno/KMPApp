package com.hlc.kmpapp.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CodeFieldUiTest : UiTestBase() {
    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC2")
    fun resendStateShowsAnEnabledResendButton() = runComposeUiTest {
        var state by mutableStateOf<KmpCodeSendState>(KmpCodeSendState.Counting(1))
        var sends = 0
        setContent { KmpTheme { Field(state = state, onSend = { sends++ }) } }
        awaitNode(hasTestTag(SEND) and hasText("1s"))
        onNodeWithTag(SEND).assertIsNotEnabled()

        state = KmpCodeSendState.Resend

        awaitNode(hasTestTag(SEND) and hasText("Resend code"))
        onNodeWithTag(SEND).assertIsEnabled().performClick()
        assertEquals(1, sends)
    }

    @Test
    fun sendIsDisabledWhileTargetIsInvalid() = runComposeUiTest {
        setContent { KmpTheme { Field(state = KmpCodeSendState.Ready, sendEnabled = false) } }
        awaitNode(hasTestTag(SEND) and hasText("Send Code"))

        onNodeWithTag(SEND).assertIsNotEnabled()
    }

    @Test
    fun onlyTheFirstFourDigitsAreKept() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent { KmpTheme { Field(value = value, onValueChange = { value = it }) } }

        onNodeWithTag(CODE).performTextInput("1a2 345")

        assertEquals("1234", value)
    }

    @Test
    fun extraDigitsDoNotReportAgain() = runComposeUiTest {
        var value by mutableStateOf("")
        val reported = mutableListOf<String>()
        setContent { KmpTheme { Field(value = value, onValueChange = { value = it; reported += it }) } }

        onNodeWithTag(CODE).performTextInput("1234")
        onNodeWithTag(CODE).performTextInput("5")

        assertEquals(listOf("1234"), reported)
    }

    @Composable
    private fun Field(
        value: String = "",
        onValueChange: (String) -> Unit = {},
        state: KmpCodeSendState = KmpCodeSendState.Ready,
        sendEnabled: Boolean = true,
        onSend: () -> Unit = {},
    ) = KmpCodeField(
        value = value,
        onValueChange = onValueChange,
        label = "Code",
        sendState = state,
        sendEnabled = sendEnabled,
        onSend = onSend,
        fieldTestTag = CODE,
        sendTestTag = SEND,
    )

    private companion object {
        const val CODE = "test.code.input"
        const val SEND = "test.code.sendButton"
    }
}
