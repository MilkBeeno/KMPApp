package com.hlc.kmpapp.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SetPasswordScreenUiTest : UiTestBase() {
    private var state by mutableStateOf(SetPasswordUiState())

    private suspend fun ComposeUiTest.show() {
        setContent {
            AppTheme { SetPasswordScreen(state, { state = state.copy(password = it) }, {}, {}) }
        }
        awaitNode(hasText("Password must be 8-32 characters"))
    }

    private fun ComposeUiTest.assertRule(tag: String, state: String) =
        onNodeWithTag(tag).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC1")
    fun shortPasswordFailsOnlyTheLengthRule() = runComposeUiTest {
        show()

        onNodeWithTag(AuthTestTags.SET_PASSWORD_FIELD).performTextInput("abc123")

        awaitNode(hasTestTag(AuthTestTags.SET_PASSWORD_RULE_CHARACTERS) and hasState("Met"))
        assertRule(AuthTestTags.SET_PASSWORD_RULE_LENGTH, "Not met")
        onNodeWithTag(AuthTestTags.SET_PASSWORD_SUBMIT).assertIsNotEnabled()
    }

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC2")
    fun validPasswordMeetsBothRules() = runComposeUiTest {
        show()
        assertRule(AuthTestTags.SET_PASSWORD_RULE_LENGTH, "Not met")
        assertRule(AuthTestTags.SET_PASSWORD_RULE_CHARACTERS, "Not met")

        onNodeWithTag(AuthTestTags.SET_PASSWORD_FIELD).performTextReplacement("abcd1234")

        awaitNode(hasTestTag(AuthTestTags.SET_PASSWORD_RULE_LENGTH) and hasState("Met"))
        assertRule(AuthTestTags.SET_PASSWORD_RULE_CHARACTERS, "Met")
        onNodeWithTag(AuthTestTags.SET_PASSWORD_SUBMIT).assertIsEnabled()
    }

    private fun hasState(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)
}
