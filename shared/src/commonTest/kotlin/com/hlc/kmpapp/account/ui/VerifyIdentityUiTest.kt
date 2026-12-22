package com.hlc.kmpapp.account.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.UserProfile
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.BIND_CONTACT_PATH
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.signedInProfile
import kotlin.test.Test
import kotlin.test.assertEquals

/** 从账号信息页出发，把换绑的几页连起来走。 */
@OptIn(ExperimentalTestApi::class)
class VerifyIdentityUiTest : UiTestBase() {
    /** 资料以本地会话为准：冷启动的同步请求得到的是同一份。 */
    private fun backend(user: UserProfile) = FakeBackend(Session("token-1", user)) { request ->
        if (request.url.encodedPath.endsWith("signinStatusV1")) error("offline") else replyRegistration(request)
    }

    private suspend fun ComposeUiTest.tap(tag: String) {
        awaitNode(hasTestTag(tag) and isEnabled())
        onNodeWithTag(tag).performScrollTo().performClick()
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC1")
    fun nothingBoundOpensTheNewContactPageDirectly() = runAppTest(backend(UserProfile(id = 7))) { backend ->
        tap(AccountTestTags.EMAIL)

        awaitNode(hasText("Add E-mail address"))
        assertEquals(listOf(AppRoute.Account, AppRoute.ContactInput), backend.container.navigator.routes)
    }

    @Test
    fun addingTheFirstContactBindsItAndShowsItOnTheAccount() = runAppTest(backend(UserProfile(id = 7))) { backend ->
        tap(AccountTestTags.EMAIL)
        awaitNode(hasTestTag(AccountTestTags.INPUT_EMAIL))
        onNodeWithTag(AccountTestTags.INPUT_EMAIL).performTextInput("first@b.com")
        tap(AccountTestTags.INPUT_NEXT)
        awaitNode(hasTestTag(AccountTestTags.CODE_TARGET) and hasText("first@b.com", substring = true))
        onNodeWithTag(AccountTestTags.CODE_FIELD).performTextInput("1234")

        // followme 在这种情况下不调用绑定接口，绑不上；这里要真的绑上
        awaitNode(hasTestTag(AccountTestTags.EMAIL) and hasText("first@b.com"))
        assertEquals(1, backend.requestsTo(BIND_CONTACT_PATH).size)
        assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC2")
    fun onlyEmailBoundVerifiesByEmailWithoutASwitch() =
        runAppTest(backend(UserProfile(id = 7, email = "a@b.com"))) {
            tap(AccountTestTags.PHONE)

            awaitNode(hasText("Verify Your Email"))
            awaitNode(hasTestTag(AccountTestTags.IDENTITY_CONTACT) and hasText("a@b.com"))
            onNodeWithTag(AccountTestTags.IDENTITY_SWITCH).assertDoesNotExist()
        }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC3")
    fun bothBoundDefaultsToTheTappedKindAndCanSwitch() = runAppTest(backend(signedInProfile)) {
        tap(AccountTestTags.PHONE)
        awaitNode(hasText("Verify Your Phone"))
        awaitNode(hasTestTag(AccountTestTags.IDENTITY_CONTACT) and hasText("+65 81234567"))
        awaitNode(hasTestTag(AccountTestTags.IDENTITY_SWITCH) and hasText("Verify E-mail"))

        tap(AccountTestTags.IDENTITY_SWITCH)

        awaitNode(hasText("Verify Your Email"))
        awaitNode(hasTestTag(AccountTestTags.IDENTITY_CONTACT) and hasText("a@b.com"))
        awaitNode(hasTestTag(AccountTestTags.IDENTITY_SWITCH) and hasText("Verify phone"))
    }

    @Test
    fun changingThePhoneEndToEndShowsTheNewNumberOnTheAccount() = runAppTest(backend(signedInProfile)) { backend ->
        tap(AccountTestTags.PHONE)
        tap(AccountTestTags.IDENTITY_NEXT)
        awaitNode(hasTestTag(AccountTestTags.CODE_TARGET) and hasText("+65 81234567", substring = true))
        onNodeWithTag(AccountTestTags.CODE_FIELD).performTextInput("1234")

        awaitNode(hasText("Add phone number"))
        assertEquals(listOf(AppRoute.Account, AppRoute.ContactInput), backend.container.navigator.routes)
        onNodeWithTag(AccountTestTags.INPUT_PHONE).performTextInput("90001111")
        tap(AccountTestTags.INPUT_NEXT)
        awaitNode(hasTestTag(AccountTestTags.CODE_TARGET) and hasText("+65 90001111", substring = true))
        onNodeWithTag(AccountTestTags.CODE_FIELD).performTextInput("1234")

        awaitNode(hasTestTag(AccountTestTags.PHONE) and hasText("+65 90001111"))
        assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
    }
}
