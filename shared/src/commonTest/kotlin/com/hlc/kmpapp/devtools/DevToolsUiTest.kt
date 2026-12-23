package com.hlc.kmpapp.devtools

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.hlc.kmpapp.auth.ui.AuthTestTags
import com.hlc.kmpapp.designsystem.theme.KmpThemeMode
import com.hlc.kmpapp.devtools.ui.DevToolsTestTags
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.runAppTest
import com.hlc.kmpapp.testing.testSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DevToolsUiTest : UiTestBase() {
    private fun backend(signedIn: Boolean = false) = FakeBackend(
        savedSession = if (signedIn) testSession() else null,
        devTools = true,
        apiHosts = TEST_HOSTS,
    ) { replySignedIn(it) }

    private suspend fun ComposeUiTest.openTools() {
        // Web 上文案是异步加载的：等悬浮球的读屏文案出来再点，否则换页会打断加载
        awaitNode(hasTestTag(DevToolsTestTags.BALL) and hasContentDescription("Developer tools"))
        onNodeWithTag(DevToolsTestTags.BALL).performClick()
        awaitNode(hasText("Developer tools"))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC1", "REQ-APP-DEVTOOLS-ENTRY/AC3")
    fun ballOpensTheToolsAndBackReturnsToThePreviousPage() = runAppTest(backend()) { backend ->
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).performScrollTo().performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))

        openTools()

        // 工具页上不再盖着悬浮球
        onNodeWithTag(DevToolsTestTags.BALL).assertDoesNotExist()
        assertEquals(
            listOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.DevTools),
            backend.container.navigator.routes,
        )
        onNodeWithContentDescription("Back").performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
        onNodeWithTag(DevToolsTestTags.BALL).assertExists()
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC2")
    fun noBallWithoutTheBuildSwitch() = runAppTest(FakeBackend(apiHosts = TEST_HOSTS)) {
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))

        onNodeWithTag(DevToolsTestTags.BALL).assertDoesNotExist()
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC2")
    fun toolsPageClosesItselfWithoutTheBuildSwitch() = runAppTest(FakeBackend()) { backend ->
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))

        backend.container.navigator.push(AppRoute.DevTools)

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        onNodeWithText("Developer tools").assertDoesNotExist()
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC4")
    fun draggingMovesTheBallWithoutOpeningTheToolsAndKeepsItOnScreen() = runAppTest(backend()) { backend ->
        awaitNode(hasTestTag(DevToolsTestTags.BALL))
        val ball = onNodeWithTag(DevToolsTestTags.BALL)
        val before = ball.getUnclippedBoundsInRoot()

        ball.performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(-DRAG_STEP, -DRAG_STEP)) }
            up()
        }
        waitForIdle()

        val moved = ball.getUnclippedBoundsInRoot()
        assertTrue(moved.left < before.left && moved.top < before.top, "拖动后位置应改变：$before -> $moved")
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)

        // 进出工具页后球还在拖到的位置
        openTools()
        onNodeWithContentDescription("Back").performClick()
        awaitNode(hasTestTag(DevToolsTestTags.BALL))
        assertEquals(moved, ball.getUnclippedBoundsInRoot())

        // 往右下拖出屏幕很远，松手后仍完整地在屏幕里
        ball.performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(FAR_STEP, FAR_STEP)) }
            up()
        }
        waitForIdle()
        val root = onRoot().getUnclippedBoundsInRoot()
        val clamped = ball.getUnclippedBoundsInRoot()
        assertTrue(clamped.right <= root.right && clamped.bottom <= root.bottom, "应留在屏幕内：$clamped / $root")
        assertTrue(clamped.left > moved.left && clamped.top > moved.top)
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC5")
    fun designSystemOpensFromTheToolsAndReturnsToThem() = runAppTest(backend()) { backend ->
        openTools()

        onNodeWithTag(DevToolsTestTags.DESIGN_SYSTEM).performClick()

        awaitNoNode(hasTestTag(DevToolsTestTags.DESIGN_SYSTEM))
        assertEquals(
            listOf(AppRoute.Welcome, AppRoute.DevTools, AppRoute.DesignSystem),
            backend.container.navigator.routes,
        )
        awaitNode(hasContentDescription("Back"))
        onNodeWithContentDescription("Back").performClick()
        awaitNode(hasTestTag(DevToolsTestTags.DESIGN_SYSTEM))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-THEME/AC4")
    fun designSystemPreviewSharesTheThemeWithTheTools() = runAppTest(backend()) { backend ->
        val tools = assertNotNull(backend.container.devTools)
        tools.setThemeMode(KmpThemeMode.Light)
        openTools()
        // 等这一页的文案加载完再走，原因同 openTools
        awaitNode(hasTestTag(DevToolsTestTags.THEME) and hasText("Light"))
        onNodeWithTag(DevToolsTestTags.DESIGN_SYSTEM).performClick()

        // 预览页右上角显示的就是应用的主题，点一下换到下一个
        awaitNode(hasText("Light") and hasClickAction())
        onNode(hasText("Light") and hasClickAction()).performClick()

        awaitNode(hasText("Dark") and hasClickAction())
        assertEquals(KmpThemeMode.Dark, tools.themeMode.value)
        onNodeWithContentDescription("Back").performClick()
        awaitNode(hasTestTag(DevToolsTestTags.THEME) and hasText("Dark"))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC2")
    fun designSystemPreviewClosesItselfWithoutTheBuildSwitch() = runAppTest(FakeBackend()) { backend ->
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))

        backend.container.navigator.push(AppRoute.DesignSystem)

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-THEME/AC1", "REQ-APP-DEVTOOLS-THEME/AC2")
    fun themeIsChosenInASheet() = runAppTest(backend()) { backend ->
        openTools()
        awaitNode(hasTestTag(DevToolsTestTags.THEME) and hasText("System"))
        onNodeWithTag(DevToolsTestTags.theme("Dark")).assertDoesNotExist()

        onNodeWithTag(DevToolsTestTags.THEME).performClick()

        awaitNode(hasTestTag(DevToolsTestTags.theme("Dark")) and hasText("Dark"))
        awaitNode(hasTestTag(DevToolsTestTags.theme("Light")) and hasText("Light"))
        onNodeWithTag(DevToolsTestTags.theme("System")).assertIsSelected()
        onNodeWithTag(DevToolsTestTags.theme("Dark")).assertIsNotSelected()

        onNodeWithTag(DevToolsTestTags.theme("Dark")).performSemanticsAction(SemanticsActions.OnClick)

        awaitNoNode(hasTestTag(DevToolsTestTags.theme("Dark")))
        awaitNode(hasTestTag(DevToolsTestTags.THEME) and hasText("Dark"))
        assertEquals("Dark", backend.preferences.get("devTools.themeMode"))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-THEME/AC2")
    fun closingTheThemeSheetChangesNothing() = runAppTest(backend()) { backend ->
        openTools()
        onNodeWithTag(DevToolsTestTags.THEME).performClick()
        awaitNode(hasTestTag(DevToolsTestTags.theme("Dark")))

        onNodeWithContentDescription("Close").performSemanticsAction(SemanticsActions.OnClick)

        awaitNoNode(hasTestTag(DevToolsTestTags.theme("Dark")))
        awaitNode(hasTestTag(DevToolsTestTags.THEME) and hasText("System"))
        assertNull(backend.preferences.get("devTools.themeMode"))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC1", "REQ-APP-DEVTOOLS-HOST/AC4")
    fun hostSheetListsNamesAddressesAndTheCurrentOne() = runAppTest(backend()) {
        openTools()
        awaitNode(hasTestTag(DevToolsTestTags.HOST) and hasText("https://api.test"))
        onNodeWithTag(DevToolsTestTags.host(0)).assertDoesNotExist()

        onNodeWithTag(DevToolsTestTags.HOST).performClick()

        awaitNode(hasTestTag(DevToolsTestTags.host(1)) and hasText("Other") and hasText("https://other.test"))
        awaitNode(hasTestTag(DevToolsTestTags.host(2)) and hasText("Plain"))
        onNodeWithTag(DevToolsTestTags.host(0)).assertIsSelected()
        onNodeWithTag(DevToolsTestTags.host(1)).assertIsNotSelected()
        // 列表里已经有构建默认的那一套，不再重复给一行
        onNodeWithTag(DevToolsTestTags.DEFAULT_HOST).assertDoesNotExist()
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC2")
    fun switchingHostSignsOutAndSendsLaterRequestsThere() = runAppTest(backend(signedIn = true)) { backend ->
        openTools()
        onNodeWithTag(DevToolsTestTags.HOST).performClick()
        awaitNode(hasTestTag(DevToolsTestTags.host(1)))

        onNodeWithTag(DevToolsTestTags.host(1)).performSemanticsAction(SemanticsActions.OnClick)

        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        awaitNode(hasText("Switched to Other. Please sign in again."))
        assertEquals(listOf(AppRoute.Welcome), backend.container.navigator.routes)
        assertNull(backend.sessionStore.load())

        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).performScrollTo().performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_EMAIL).performTextInput("a@b.com")
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_PASSWORD).performTextInput("abcd1234")
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_SUBMIT) and isEnabled())
        val before = backend.requests.size
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_SUBMIT).performScrollTo().performClick()
        awaitNoNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_SUBMIT))

        val sent = backend.requests.drop(before)
        assertTrue(sent.isNotEmpty())
        sent.forEach { request ->
            assertTrue(request.headers["Authorization"] != "Bearer token-1", "旧环境的凭证不能发到新地址")
            assertEquals("other.test", request.url.host)
            assertEquals("uat", request.headers["env"])
        }
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC5")
    fun choosingTheCurrentHostOnlyClosesTheSheet() = runAppTest(backend(signedIn = true)) { backend ->
        openTools()
        onNodeWithTag(DevToolsTestTags.HOST).performClick()
        awaitNode(hasTestTag(DevToolsTestTags.host(0)))

        onNodeWithTag(DevToolsTestTags.host(0)).performSemanticsAction(SemanticsActions.OnClick)

        awaitNoNode(hasTestTag(DevToolsTestTags.host(0)))
        onNodeWithTag(DevToolsTestTags.HOST).assertExists()
        assertEquals(AppRoute.DevTools, backend.container.navigator.routes.last())
        assertNotNull(backend.sessionStore.load())
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC4")
    fun buildDefaultRowAppearsWhenTheListLacksItAndRestoresIt() = runAppTest(
        FakeBackend(devTools = true, apiHosts = "Other=https://other.test|uat") { replySignedIn(it) },
    ) { backend ->
        val tools = assertNotNull(backend.container.devTools)
        tools.select(tools.hostOptions[0])
        awaitNode(hasText("Switched to Other. Please sign in again."))
        openTools()
        awaitNode(hasTestTag(DevToolsTestTags.HOST) and hasText("https://other.test"))
        onNodeWithTag(DevToolsTestTags.HOST).performClick()
        awaitNode(hasTestTag(DevToolsTestTags.DEFAULT_HOST) and hasText("Use build default") and hasText("https://api.test"))
        onNodeWithTag(DevToolsTestTags.DEFAULT_HOST).assertIsNotSelected()

        onNodeWithTag(DevToolsTestTags.DEFAULT_HOST).performSemanticsAction(SemanticsActions.OnClick)

        awaitNode(hasText("Switched to build default. Please sign in again."))
        assertEquals("https://api.test", tools.endpoint.value.baseUrl)
        assertNull(backend.preferences.get("devTools.apiBaseUrl"))
    }

    private companion object {
        const val DRAG_STEPS = 10
        const val DRAG_STEP = 12f
        const val FAR_STEP = 400f
    }
}
