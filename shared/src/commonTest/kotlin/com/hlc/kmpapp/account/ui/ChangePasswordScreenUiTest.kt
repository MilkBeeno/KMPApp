package com.hlc.kmpapp.account.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test

/** 用真正的状态逻辑驱动页面：这里测的是「失去焦点」和文案有没有接对。 */
@OptIn(ExperimentalTestApi::class)
class ChangePasswordScreenUiTest : UiTestBase() {
    private var state by mutableStateOf(ChangePasswordUiState())

    private suspend fun ComposeUiTest.show() {
        val actions = ChangePasswordActions(
            onCurrentChange = { state = state.copy(current = it) },
            onNewChange = { state = state.copy(new = it, newPasswordChecked = false) },
            onConfirmChange = { state = state.copy(confirm = it) },
            onNewFocusLost = { state = state.copy(newPasswordChecked = true) },
        )
        setContent { AppTheme { ChangePasswordScreen(state, actions, onBack = {}) } }
        awaitNode(hasText("Change Password"))
    }

    private suspend fun ComposeUiTest.typeNewThenLeave(password: String) {
        onNodeWithTag(AccountTestTags.PASSWORD_NEW).performTextReplacement(password)
        onNodeWithTag(AccountTestTags.PASSWORD_CONFIRM).requestFocus()
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC3")
    fun leavingTheNewPasswordFieldShowsWhatIsWrongAndTypingHidesIt() = runComposeUiTest {
        show()
        onNodeWithTag(AccountTestTags.PASSWORD_NEW).performTextInput("abcd123")
        onNodeWithText(TOO_SHORT).assertDoesNotExist()

        onNodeWithTag(AccountTestTags.PASSWORD_CONFIRM).requestFocus()
        awaitNode(hasText(TOO_SHORT))

        onNodeWithTag(AccountTestTags.PASSWORD_NEW).performTextInput("4")
        awaitNoNode(hasText(TOO_SHORT))

        typeNewThenLeave("a1".repeat(17).take(33))
        awaitNode(hasText("Password must be shorter than 32 characters."))

        typeNewThenLeave("abcdefgh")
        awaitNode(hasText("Password requires letters, symbols and numbers, at least two of them"))

        typeNewThenLeave("abcd1234")
        awaitNoNode(hasText("Password requires letters, symbols and numbers, at least two of them"))
    }

    @Test
    fun showingThePasswordDoesNotCountAsLeavingTheField() = runComposeUiTest {
        show()
        onNodeWithTag(AccountTestTags.PASSWORD_NEW).performTextInput("abcd123")

        // 三个输入框各有一个眼睛按钮，第二个是新密码的
        awaitNode(hasContentDescription("Show password"))
        onAllNodesWithContentDescription("Show password")[1].performClick()

        awaitNode(hasContentDescription("Hide password"))
        // 多等几帧：如果点眼睛被当成了离开，错误这时已经出来了
        repeat(3) { waitForIdle() }
        onNodeWithText(TOO_SHORT).assertDoesNotExist()
        onNodeWithTag(AccountTestTags.PASSWORD_NEW).assertIsFocused()
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC1", "REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC2")
    fun mismatchIsShownAtOnceAndSaveFollowsTheThreeConditions() = runComposeUiTest {
        show()
        val save = onNodeWithTag(AccountTestTags.PASSWORD_SAVE)
        onNodeWithTag(AccountTestTags.PASSWORD_CURRENT).performTextInput("oldpass12")
        onNodeWithTag(AccountTestTags.PASSWORD_NEW).performTextInput("abcd1234")
        onNodeWithTag(AccountTestTags.PASSWORD_CONFIRM).performTextInput("abcd")

        awaitNode(hasText("Passwords do not match."))
        save.assertIsNotEnabled()

        onNodeWithTag(AccountTestTags.PASSWORD_CONFIRM).performTextInput("1234")

        awaitNoNode(hasText("Passwords do not match."))
        save.assertIsEnabled()
    }

    private companion object {
        const val TOO_SHORT = "Password cannot be less than 8 characters"
    }
}
