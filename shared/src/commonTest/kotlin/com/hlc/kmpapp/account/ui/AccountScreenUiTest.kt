package com.hlc.kmpapp.account.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.testing.testSession
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AccountScreenUiTest : UiTestBase() {
    /** 离线：冷启动同步失败，显示的就是本地会话。 */
    private fun backend(session: Session) = FakeBackend(session) { error("offline") }

    private suspend fun ComposeUiTest.openAccount() {
        awaitNode(hasText("Account Info"))
    }

    private suspend fun ComposeUiTest.openSignOutDialog() {
        openAccount()
        onNodeWithTag(AccountTestTags.SIGN_OUT).performScrollTo().performClick()
        awaitNode(hasText(DIALOG_MESSAGE))
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-OVERVIEW/AC1")
    fun signedInStartupShowsTheProfileOfTheSession() = runAppTest(backend(Session("t", signedInProfile))) {
        openAccount()

        onNodeWithTag(AccountTestTags.NICKNAME).assertTextEquals("Nick Name", "new")
        onNodeWithTag(AccountTestTags.PHONE).assertTextEquals("Phone", "+65 81234567")
        onNodeWithTag(AccountTestTags.EMAIL).assertTextEquals("E-mail", "a@b.com")
        // 读屏用的描述：名称和内容之间有停顿
        onNodeWithTag(AccountTestTags.PHONE).assertContentDescriptionEquals("Phone, +65 81234567")
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-OVERVIEW/AC2")
    fun unboundContactsShowAdd() = runAppTest(backend(testSession())) {
        openAccount()

        onNodeWithTag(AccountTestTags.PHONE).assertTextEquals("Phone", "Add")
        onNodeWithTag(AccountTestTags.EMAIL).assertTextEquals("E-mail", "Add")
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-LOGOUT/AC1", "REQ-APP-ACCOUNT-LOGOUT/AC2")
    fun cancelClosesTheDialogAndKeepsTheAccountPage() = runAppTest(backend(testSession())) { backend ->
        openSignOutDialog()
        onNodeWithText("Confirm").assertExists()

        onNodeWithText("Cancel").performClick()

        awaitNoNode(hasText(DIALOG_MESSAGE))
        onNodeWithTag(AccountTestTags.SIGN_OUT).assertExists()
        assertEquals(testSession(), backend.sessions.session.value)
    }

    private companion object {
        const val DIALOG_MESSAGE = "Are you sure to log out of Followme?"
    }
}
