package com.hlc.kmpapp.navigation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.App
import com.hlc.kmpapp.auth.ui.AuthTestTags
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.testing.testSession
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 返回栈的保存与恢复。只有 Android 会销毁并重建界面，所以只在 Android 上测：
 * 换一个新的容器模拟进程被系统回收，沿用同一个容器模拟旋转屏幕。
 */
@OptIn(ExperimentalTestApi::class)
class NavigationRestorationTest : UiTestBase() {
    // 故意不是 Compose 状态：换容器不能触发重组，只在界面重建时才读到新值，和真实的进程重启一样
    private var backend = FakeBackend()

    @Test
    @Verifies("REQ-APP-STARTUP-CLEAN/AC3")
    fun stackIsRestoredAfterProcessDeath() = runComposeUiTest {
        val restoration = StateRestorationTester(this)
        restoration.setContent { App(backend.container) }
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).performScrollTo().performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))

        backend = FakeBackend()
        restoration.emulateSaveAndRestore()

        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), backend.container.navigator.routes)
    }

    @Test
    fun restoredStackIsDroppedWhenItNoLongerMatchesTheSession() = runComposeUiTest {
        val restoration = StateRestorationTester(this)
        restoration.setContent { App(backend.container) }
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).performScrollTo().performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))

        backend = FakeBackend(testSession()) { error("offline") }
        restoration.emulateSaveAndRestore()

        waitForIdle()
        assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
    }

    @Test
    fun rotationKeepsTheLiveStack() = runComposeUiTest {
        val restoration = StateRestorationTester(this)
        restoration.setContent { App(backend.container) }
        awaitNode(hasTestTag(AuthTestTags.WELCOME_SIGN_IN))
        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).performScrollTo().performClick()
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
        val entries = backend.container.navigator.stack.value

        restoration.emulateSaveAndRestore()

        // 进程还在：返回栈就是原来那一份，页面的 ViewModel 也没被换掉
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_EMAIL))
        assertEquals(entries, backend.container.navigator.stack.value)
    }
}
