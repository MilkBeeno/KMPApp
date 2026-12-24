package com.hlc.kmpapp.account.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.hlc.kmpapp.auth.domain.DeletionDate
import com.hlc.kmpapp.auth.ui.AuthTestTags
import com.hlc.kmpapp.core.platform.utcOffsetMillis
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.FakeWebPage
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.testSession
import com.hlc.kmpapp.ui.WEB_PAGE_TAG
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AccountDeletionUiTest : UiTestBase() {
    /** 离线：显示的就是本地会话。注销网页和接口在同一个站点。 */
    private fun backend(deleteAccountUrl: String = "https://api.test/delete") =
        FakeBackend(testSession("token-1"), deleteAccountUrl = deleteAccountUrl) { error("offline") }

    private suspend fun ComposeUiTest.openDeletionPage() {
        awaitNode(hasTestTag(AccountTestTags.DELETE))
        onNodeWithTag(AccountTestTags.DELETE).performScrollTo().performClick()
        awaitNode(hasTestTag(WEB_PAGE_TAG))
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-DELETE/AC4")
    fun closingTheDonePageShowsWelcomeWithoutAnExpiryNotice() = runAppTest(backend()) { backend ->
        openDeletionPage()
        assertEquals("https://api.test/delete", backend.webPage.url)
        assertEquals("token-1", backend.webPage.sessionToken, "同一个站点的注销网页要认得当前账号")
        assertEquals("Bearer token-1", backend.webPage.identity?.headers?.get("Authorization"))
        // 真网页一打开就来要登录信息，拿不到就一直停在加载中
        val reply = backend.webPage.notify(FakeWebPage.OFFLINE_INFO).orEmpty()
        assertTrue(reply.startsWith("window.__fm_native_callback__") && """"USER_TOKEN":"Bearer token-1"""" in reply, reply)

        val submittedAt = backend.now
        backend.webPage.notify(FakeWebPage.DELETION_SUBMITTED)

        awaitNode(hasText("The deletion application had submitted"))
        val date = DeletionDate.format(submittedAt, utcOffsetMillis(submittedAt))
        awaitNode(
            hasTestTag(AccountTestTags.DELETION_DETAIL) and hasText(
                "After being reviewed, your account will be deleted after 15 days ($date). " +
                    "Before that, you can revoke the deletion by logging in again.",
            ),
        )
        assertNull(backend.sessions.session.value)
        assertEquals(listOf(AppRoute.DeletionDone), backend.container.navigator.routes)
        // 日期按提交那一刻算，过几天再看这一页也不变
        backend.now += 3 * 86_400_000L
        assertEquals(submittedAt, backend.container.deletionSubmittedAt)

        onNodeWithTag(AccountTestTags.DELETION_CLOSE).performScrollTo().performClick()

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
        assertNull(backend.container.messages.pending.value, "不能提示登录已过期")
    }

    @Test
    fun leavingThePageWithoutSubmittingKeepsTheAccount() = runAppTest(backend()) { backend ->
        openDeletionPage()

        backend.webPage.askToClose()

        awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))
        assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
        assertEquals(testSession("token-1"), backend.sessions.session.value)
    }

    @Test
    fun pageOnAnotherSiteGetsNoSessionAndUnknownNoticesAreIgnored() =
        runAppTest(backend("https://elsewhere.test/delete")) { backend ->
            openDeletionPage()
            assertNull(backend.webPage.sessionToken)
            assertNull(backend.webPage.identity, "别的站点的网页连设备信息也不给")
            assertNull(backend.webPage.notify(FakeWebPage.OFFLINE_INFO))

            backend.webPage.notify(code = 1_159_001_009)
            backend.webPage.notify(FakeWebPage.CAPTCHA_TICKET, """{"ticket":"t"}""")

            waitForIdle()
            assertEquals(listOf(AppRoute.Account, AppRoute.DeleteAccount), backend.container.navigator.routes)
            assertEquals(testSession("token-1"), backend.sessions.session.value)
        }

    @Test
    fun entryIsHiddenWhileTheAddressIsNotConfigured() = runAppTest(backend(deleteAccountUrl = "")) {
        awaitNode(hasTestTag(AccountTestTags.SIGN_OUT))

        onNodeWithTag(AccountTestTags.DELETE).assertDoesNotExist()
    }
}
