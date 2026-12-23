package com.hlc.kmpapp.account.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ContactCodeScreenUiTest : UiTestBase() {
    private var state by mutableStateOf(ContactCodeUiState(Contact.Phone("65", "81234567")))
    private val codes = mutableListOf<String>()
    private var resends = 0

    private suspend fun ComposeUiTest.show() {
        setContent {
            AppTheme {
                ContactCodeScreen(
                    state = state,
                    onCodeChange = { codes += it; state = state.copy(code = it) },
                    onResend = { resends++ },
                    onBack = {},
                )
            }
        }
        awaitNode(hasText("Please enter the confirmation code."))
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC4")
    fun saysWhereTheCodeWasSentAndCountsDown() = runComposeUiTest {
        state = state.copy(sendState = KmpCodeSendState.Counting(60))
        show()

        onNodeWithTag(AccountTestTags.CODE_TARGET)
            .assertTextEquals("We've sent a text message with your confirmation code to +65 81234567.")
        onNodeWithTag(AccountTestTags.CODE_RESEND).assertTextEquals("Resend (60s)").assertIsNotEnabled()

        state = ContactCodeUiState(Contact.Email("a@b.com"), sendState = KmpCodeSendState.Resend)

        awaitNode(hasText("We've sent an email with your confirmation code to a@b.com."))
        onNodeWithTag(AccountTestTags.CODE_RESEND).assertTextEquals("Resend").assertIsEnabled()
            .performScrollTo().performClick()
        assertEquals(1, resends)
    }

    @Test
    fun codeFieldKeepsOnlyFourDigits() = runComposeUiTest {
        show()

        onNodeWithTag(AccountTestTags.CODE_FIELD).performTextInput("12a345")

        assertEquals("1234", codes.last())
    }

    @Test
    fun usedContactShowsItsErrorOnTheInputPage() = runComposeUiTest {
        setContent {
            AppTheme {
                ContactInputScreen(
                    ContactInputUiState(com.hlc.kmpapp.auth.domain.ContactType.Email, email = "used@b.com", exists = true),
                    ContactInputActions(),
                    onBack = {},
                )
            }
        }

        awaitNode(hasText("The account already exists, please re-enter!"))
        onNodeWithText("Add E-mail address").assertExists()
    }
}
