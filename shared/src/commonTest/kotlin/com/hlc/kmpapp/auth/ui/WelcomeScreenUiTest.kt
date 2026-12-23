package com.hlc.kmpapp.auth.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WelcomeScreenUiTest : UiTestBase() {
    @Test
    @Verifies("REQ-APP-AUTH-WELCOME/AC1")
    fun showsTitleSubtitleAndBothButtons() = runComposeUiTest {
        setContent { AppTheme { WelcomeScreen(onSignIn = {}, onGetStarted = {}, onBack = null) } }

        awaitNode(hasText("Followme Trading Community"))
        onNodeWithText("Over a million real traders worldwide").assertExists()
        onNodeWithText("Get Started").assertHasClickAction()
        onNodeWithText("Sign In").assertHasClickAction()
    }

    @Test
    @Verifies("REQ-APP-STARTUP-GALLERY/AC1")
    fun designSystemActionIsAboveTheTitleAndOnTheRight() = runComposeUiTest {
        var opened = 0
        setContent {
            AppTheme {
                WelcomeScreen(onSignIn = {}, onGetStarted = null, onBack = null, onOpenDesignSystem = { opened++ })
            }
        }
        awaitNode(hasText("Design system"))
        val action = onNodeWithTag(AuthTestTags.WELCOME_DESIGN_SYSTEM)
        val bounds = action.getUnclippedBoundsInRoot()
        val root = onRoot().getUnclippedBoundsInRoot()
        val title = onNodeWithText("Followme Trading Community").getUnclippedBoundsInRoot()
        assertTrue(bounds.left > root.left + (root.right - root.left) / 2)
        assertTrue(bounds.right <= root.right)
        assertTrue(bounds.bottom <= title.top)
        action.performClick()
        assertEquals(1, opened)
    }

    @Test
    fun getStartedIsHiddenUntilRegistrationExists() = runComposeUiTest {
        setContent { AppTheme { WelcomeScreen(onSignIn = {}, onGetStarted = null, onBack = null) } }

        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).assertExists()
        onNodeWithTag(AuthTestTags.WELCOME_GET_STARTED).assertDoesNotExist()
    }
}
