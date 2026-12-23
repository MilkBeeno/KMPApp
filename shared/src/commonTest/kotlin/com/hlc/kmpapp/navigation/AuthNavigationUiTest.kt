package com.hlc.kmpapp.navigation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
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
import com.hlc.kmpapp.auth.data.GoogleAuthorization
import com.hlc.kmpapp.auth.data.GoogleAuthorizer
import com.hlc.kmpapp.testing.FakeWebPage
import com.hlc.kmpapp.testing.GOOGLE_LOGIN_PATH
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import com.hlc.kmpapp.testing.LOGIN_PATH
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.ui.WEB_PAGE_TAG
import com.hlc.kmpapp.testing.RESET_PASSWORD_PATH
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.testSession
import io.ktor.http.encodedPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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

    private suspend fun ComposeUiTest.tap(tag: String) {
        awaitNode(hasTestTag(tag) and isEnabled())
        onNodeWithTag(tag).performScrollTo().performClick()
    }

    /** 从欢迎页一路填到设置密码页。 */
    private suspend fun ComposeUiTest.verifyEmailForRegistration() {
        tap(AuthTestTags.WELCOME_GET_STARTED)
        tap(AuthTestTags.REGISTER_ENTRY_EMAIL)
        awaitNode(hasTestTag(AuthTestTags.EMAIL_REGISTER_EMAIL))
        onNodeWithTag(AuthTestTags.EMAIL_REGISTER_EMAIL).performTextInput("a@b.com")
        tap(AuthTestTags.EMAIL_REGISTER_SEND)
        awaitNode(hasTestTag(AuthTestTags.EMAIL_REGISTER_SEND) and hasText("s", substring = true) and !isEnabled())
        onNodeWithTag(AuthTestTags.EMAIL_REGISTER_CODE).performTextInput("1234")
        tap(AuthTestTags.EMAIL_REGISTER_SUBMIT)
        awaitNode(hasTestTag(AuthTestTags.SET_PASSWORD_FIELD))
    }

    @Test
    @Verifies("REQ-APP-AUTH-WELCOME/AC2", "REQ-APP-AUTH-REGISTER-ENTRY/AC1")
    fun getStartedLeadsToRegisterEntryAndThenEmailRegister() = runAppTest(FakeBackend()) { backend ->
        tap(AuthTestTags.WELCOME_GET_STARTED)
        awaitNode(hasTestTag(AuthTestTags.REGISTER_ENTRY_EMAIL))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), backend.container.navigator.routes)

        tap(AuthTestTags.REGISTER_ENTRY_EMAIL)

        awaitNode(hasTestTag(AuthTestTags.EMAIL_REGISTER_EMAIL))
        assertEquals(
            listOf(AppRoute.Welcome, AppRoute.RegisterEntry, AppRoute.EmailRegister),
            backend.container.navigator.routes,
        )
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-ENTRY/AC4", "REQ-APP-AUTH-REGISTER-ENTRY/AC5")
    fun registerEntryAndEmailLoginSwapAndBothReturnToWelcome() = runAppTest(FakeBackend()) { backend ->
        tap(AuthTestTags.WELCOME_GET_STARTED)
        tap(AuthTestTags.REGISTER_ENTRY_SIGN_IN)
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), backend.container.navigator.routes)

        tap(AuthTestTags.EMAIL_LOGIN_SIGN_UP)
        awaitNode(hasTestTag(AuthTestTags.REGISTER_ENTRY_EMAIL))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), backend.container.navigator.routes)

        onNodeWithContentDescription("Back").performClick()

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC6")
    fun backFromSetPasswordSkipsTheCodePage() = runAppTest(FakeBackend { replyRegistration(it) }) { backend ->
        verifyEmailForRegistration()

        onNodeWithContentDescription("Back").performClick()

        awaitNode(hasTestTag(AuthTestTags.REGISTER_ENTRY_EMAIL))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC7")
    fun emailLoginLeadsToPhoneLoginRegisterEntryAndResetPassword() = runAppTest(FakeBackend()) { backend ->
        openEmailLogin()
        tap(AuthTestTags.EMAIL_LOGIN_PHONE)
        awaitNode(hasTestTag(AuthTestTags.PHONE_LOGIN_PHONE))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.PhoneLogin), backend.container.navigator.routes)
        onNodeWithContentDescription("Back").performClick()

        tap(AuthTestTags.EMAIL_LOGIN_FORGOT)
        awaitNode(hasTestTag(AuthTestTags.RESET_EMAIL))
        assertEquals(
            listOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.ResetPassword), backend.container.navigator.routes,
        )
        onNodeWithContentDescription("Back").performClick()

        tap(AuthTestTags.EMAIL_LOGIN_SIGN_UP)
        awaitNode(hasTestTag(AuthTestTags.REGISTER_ENTRY_EMAIL))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC6")
    fun backFromSetPasswordAfterResetReturnsToEmailLogin() =
        runAppTest(FakeBackend { replyRegistration(it) }) { backend ->
            openEmailLogin()
            tap(AuthTestTags.EMAIL_LOGIN_PHONE)
            tap(AuthTestTags.PHONE_LOGIN_FORGOT)
            awaitNode(hasTestTag(AuthTestTags.RESET_EMAIL))
            onNodeWithTag(AuthTestTags.RESET_EMAIL).performTextInput("a@b.com")
            onNodeWithTag(AuthTestTags.RESET_CODE).performTextInput("1234")
            tap(AuthTestTags.RESET_SUBMIT)
            awaitNode(hasTestTag(AuthTestTags.SET_PASSWORD_FIELD))

            onNodeWithContentDescription("Back").performClick()

            // 即使是从手机登录页进的找回密码，也回到邮箱登录页
            awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
            assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), backend.container.navigator.routes)
        }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC6", "REQ-APP-AUTH-SET-PASSWORD/AC6")
    fun changePasswordLeadsToResetPasswordAndBackAgain() =
        runAppTest(FakeBackend(testSession()) { replySignedIn(it) }) { backend ->
            tap(AccountTestTags.PASSWORD)
            tap(AccountTestTags.PASSWORD_FORGOT)
            awaitNode(hasTestTag(AuthTestTags.RESET_EMAIL))
            val reset = listOf(AppRoute.Account, AppRoute.ChangePassword, AppRoute.ResetPassword)
            assertEquals(reset, backend.container.navigator.routes)

            onNodeWithContentDescription("Back").performClick()

            awaitNode(hasTestTag(AccountTestTags.PASSWORD_SAVE))
            assertEquals(listOf(AppRoute.Account, AppRoute.ChangePassword), backend.container.navigator.routes)

            // 从修改密码页进的找回密码，设置密码页返回时也回到修改密码页
            backend.container.navigator.resetTo(reset + AppRoute.SetPassword)
            backend.container.navigator.back()
            assertEquals(listOf(AppRoute.Account, AppRoute.ChangePassword), backend.container.navigator.routes)
        }

    private val googleAuthorizer = GoogleAuthorizer { GoogleAuthorization.Granted("google-id-token", "Ada") }
    private val googleRespond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { request ->
        if (request.url.encodedPath == GOOGLE_LOGIN_PATH) reply("""{"user":{"id":7}}""", cookie = "USER_TOKEN=fresh")
        else replySignedIn(request)
    }

    @Test
    fun googleButtonSignsInOnlyWhenAnAuthorizerIsInstalled() =
        runAppTest(FakeBackend(google = googleAuthorizer, respond = googleRespond)) { backend ->
            openEmailLogin()
            tap(AuthTestTags.EMAIL_LOGIN_GOOGLE)

            awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
            assertEquals(1, backend.requestsTo(GOOGLE_LOGIN_PATH).size)
        }

    @Test
    fun withoutAnAuthorizerNeitherPageOffersGoogle() = runAppTest(FakeBackend()) {
        openEmailLogin()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_PHONE))
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_GOOGLE).assertDoesNotExist()

        tap(AuthTestTags.EMAIL_LOGIN_SIGN_UP)
        awaitNode(hasTestTag(AuthTestTags.REGISTER_ENTRY_EMAIL))
        onNodeWithTag(AuthTestTags.REGISTER_ENTRY_GOOGLE).assertDoesNotExist()
    }

    /** 第一次登录被要求人机验证；带着 ticket-9 重发才成功。 */
    private fun captchaBackend() = FakeBackend(captcha = null, captchaUrl = "https://captcha.test/slide") { request ->
        val verified = request.headers["x-tianyu-ticket"] == "ticket-9"
        if (request.url.encodedPath == LOGIN_PATH && !verified) reply(code = 2_000_024) else replySignedIn(request)
    }

    @Test
    @Verifies("REQ-APP-AUTH-CAPTCHA/AC1", "REQ-APP-AUTH-CAPTCHA/AC2")
    fun captchaPageAppearsAndItsTicketLetsTheSameRequestThrough() = runAppTest(captchaBackend()) { backend ->
        openEmailLogin()
        submitLogin()

        awaitNode(hasTestTag(WEB_PAGE_TAG))
        assertEquals("https://captcha.test/slide", backend.webPage.url)
        assertNull(backend.webPage.sessionToken)
        backend.webPage.notify(FakeWebPage.CAPTCHA_TICKET, """{"ticket":"ticket-9"}""")

        // 用户不用重新填写：同一个登录请求带着凭证重发
        awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
        awaitNoNode(hasTestTag(WEB_PAGE_TAG))
        val logins = backend.requestsTo(LOGIN_PATH)
        assertEquals(listOf(null, "ticket-9"), logins.map { it.headers["x-tianyu-ticket"] })
        assertEquals(logins[0].json(), logins[1].json())
    }

    @Test
    @Verifies("REQ-APP-AUTH-CAPTCHA/AC3")
    fun closingTheCaptchaPageFailsTheRequestAndKeepsTheInput() = runAppTest(captchaBackend()) { backend ->
        openEmailLogin()
        submitLogin()
        awaitNode(hasTestTag(WEB_PAGE_TAG))

        backend.webPage.askToClose()

        awaitNode(hasText("Request failed, please try again"))
        awaitNoNode(hasTestTag(WEB_PAGE_TAG))
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL) and hasContentDescription("Email, a@b.com"))
        assertEquals(1, backend.requestsTo(LOGIN_PATH).size)
    }

    @Test
    fun resetPasswordEndsOnWelcome() = runAppTest(
        FakeBackend { if (it.url.encodedPath == RESET_PASSWORD_PATH) reply("""{"flag":true}""") else replyRegistration(it) },
    ) { backend ->
        openEmailLogin()
        tap(AuthTestTags.EMAIL_LOGIN_FORGOT)
        awaitNode(hasTestTag(AuthTestTags.RESET_EMAIL))
        onNodeWithTag(AuthTestTags.RESET_EMAIL).performTextInput("a@b.com")
        onNodeWithTag(AuthTestTags.RESET_CODE).performTextInput("1234")
        tap(AuthTestTags.RESET_SUBMIT)
        awaitNode(hasTestTag(AuthTestTags.SET_PASSWORD_FIELD))
        onNodeWithTag(AuthTestTags.SET_PASSWORD_FIELD).performTextInput("abcd1234")
        tap(AuthTestTags.SET_PASSWORD_SUBMIT)

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    fun registrationEndsOnProfileSetupAndSkipShowsTheAccount() =
        runAppTest(FakeBackend { replyRegistration(it) }) { backend ->
            verifyEmailForRegistration()
            onNodeWithTag(AuthTestTags.SET_PASSWORD_FIELD).performTextInput("abcd1234")
            tap(AuthTestTags.SET_PASSWORD_SUBMIT)

            awaitNode(hasTestTag(AuthTestTags.PROFILE_SKIP))
            assertEquals(listOf(AppRoute.Account, AppRoute.ProfileSetup), backend.container.navigator.routes)
            awaitNode(hasTestTag(AuthTestTags.PROFILE_USERNAME) and hasContentDescription("Username, new"))

            tap(AuthTestTags.PROFILE_SKIP)

            awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
            assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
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
