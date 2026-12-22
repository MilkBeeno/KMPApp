package com.hlc.kmpapp.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ResetPasswordScreenUiTest : UiTestBase() {
    private var state by mutableStateOf(ResetPasswordUiState())

    private suspend fun ComposeUiTest.show() {
        val actions = ResetPasswordActions(
            onSwitchMethod = { state = ResetPasswordUiState(viaPhone = !state.viaPhone, dialCode = "65") },
        )
        setContent { AppTheme { ResetPasswordScreen(state, actions, onBack = {}) } }
        awaitNode(hasText("Reset Password"))
    }

    @Test
    @Verifies("REQ-APP-AUTH-RESET-PASSWORD/AC1")
    fun startsWithEmailVerification() = runComposeUiTest {
        show()

        onNodeWithText("Secure your account with email verification").assertExists()
        onNodeWithTag(AuthTestTags.RESET_SWITCH).assertTextEquals("Via Phone")
        onNodeWithTag(AuthTestTags.RESET_EMAIL).assertExists()
        onNodeWithTag(AuthTestTags.RESET_PHONE).assertDoesNotExist()
        onNodeWithText("Continue").assertExists()
    }

    @Test
    @Verifies("REQ-APP-AUTH-RESET-PASSWORD/AC2")
    fun switchingShowsThePhoneInputAndItsWording() = runComposeUiTest {
        show()

        onNodeWithTag(AuthTestTags.RESET_SWITCH).performScrollTo().performClick()

        awaitNode(hasText("Secure your account with phone verification"))
        onNodeWithTag(AuthTestTags.RESET_SWITCH).assertTextEquals("Via email")
        onNodeWithTag(AuthTestTags.RESET_PHONE).assertExists()
        onNodeWithTag(AuthTestTags.RESET_DIAL_CODE).assertContentDescriptionEquals("Country/Region code, +65")
        onNodeWithTag(AuthTestTags.RESET_EMAIL).assertDoesNotExist()
    }
}
