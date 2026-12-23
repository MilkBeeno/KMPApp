package com.hlc.kmpapp.auth.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test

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
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC5")
    fun hasNoDesignSystemEntry() = runComposeUiTest {
        setContent { AppTheme { WelcomeScreen(onSignIn = {}, onGetStarted = {}, onBack = null) } }

        awaitNode(hasText("Sign In"))
        onNodeWithText("Design system").assertDoesNotExist()
    }

    @Test
    fun getStartedIsHiddenUntilRegistrationExists() = runComposeUiTest {
        setContent { AppTheme { WelcomeScreen(onSignIn = {}, onGetStarted = null, onBack = null) } }

        onNodeWithTag(AuthTestTags.WELCOME_SIGN_IN).assertExists()
        onNodeWithTag(AuthTestTags.WELCOME_GET_STARTED).assertDoesNotExist()
    }
}
