package com.hlc.kmpapp.navigation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.hlc.kmpapp.account.ui.AccountTestTags
import com.hlc.kmpapp.auth.ui.AuthTestTags
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.testSession
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AuthNavigationUiTest : UiTestBase() {
    private suspend fun ComposeUiTest.openEmailLogin() {
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).performScrollTo().performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
    }

    private suspend fun ComposeUiTest.submitLogin() {
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_EMAIL).performTextInput("a@b.com")
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_PASSWORD).performTextInput("abcd1234")
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_SUBMIT) and isEnabled())
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_SUBMIT).performScrollTo().performClick()
    }

    @Test
    @Verifies("REQ-APP-AUTH-WELCOME/AC3")
    fun signInOpensEmailLogin() = runAppTest(FakeBackend()) { backend ->
        openEmailLogin()

        awaitNoNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC9")
    fun backFromEmailLoginShowsWelcome() = runAppTest(FakeBackend()) { backend ->
        openEmailLogin()

        onNodeWithContentDescription("Back").performClick()

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC2")
    fun signingInShowsAccountWithNothingBehindIt() = runAppTest(FakeBackend { replySignedIn(it) }) { backend ->
        openEmailLogin()
        submitLogin()

        awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
        assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
    }

    @Test
    fun rejectedSignInStaysOnThePageAndShowsTheReason() =
        runAppTest(FakeBackend { reply(code = 1, message = "Incorrect account or password.") }) {
            openEmailLogin()
            submitLogin()

            awaitNode(hasText("Incorrect account or password."))
            onNodeWithTag(AuthTestTags.EMAIL_LOGIN_SUBMIT).assertExists()
        }

    @Test
    @Verifies("REQ-APP-ACCOUNT-LOGOUT/AC3")
    fun signingOutShowsWelcomeWithNothingBehindIt() = runAppTest(FakeBackend(testSession()) { replySignedIn(it) }) { backend ->
        awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
        awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
        onNodeWithTag(AccountTestTags.SIGN_OUT).performScrollTo().performClick()
        awaitNode(hasText("Confirm"))
        onNodeWithText("Confirm").performClick()

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC4")
    fun expiredSessionShowsWelcomeAndSaysWhy() = runAppTest(FakeBackend(testSession()) { reply(code = 2_010_013, message = "Token is invalid.") }) { backend ->
        awaitNode(hasText("Login expired, please login again"))

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-STARTUP-GALLERY/AC1", "REQ-APP-STARTUP-GALLERY/AC2", "REQ-APP-STARTUP-CLEAN/AC1")
    fun welcomeOpensGalleryAndReturnsWithoutLosingSignIn() = runAppTest(FakeBackend()) { backend ->
        awaitNode(hasTestTag(AuthTestTags.WELCOME_DESIGN_SYSTEM))
        onNodeWithText("Clicked 0 times").assertDoesNotExist()
        onNodeWithTag(AuthTestTags.WELCOME_DESIGN_SYSTEM).performClick()
        awaitNode(hasText("Design system"))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.DesignSystem), backend.container.navigator.routes)
        onNodeWithText("Sign In").assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        openEmailLogin()
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), backend.container.navigator.routes)
    }
}
