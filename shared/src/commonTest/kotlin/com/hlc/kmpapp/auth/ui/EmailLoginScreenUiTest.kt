package com.hlc.kmpapp.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EmailLoginScreenUiTest : UiTestBase() {
    private var state by mutableStateOf(EmailLoginUiState())
    private var submits = 0

    private fun ComposeUiTest.show() = setContent {
        AppTheme {
            EmailLoginScreen(
                state = state,
                onEmailChange = { state = state.copy(email = it) },
                onPasswordChange = { state = state.copy(password = it) },
                onSubmit = { submits++ },
                onBack = {},
            )
        }
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC1")
    fun submitFollowsTheValidityOfTheInput() = runComposeUiTest {
        show()
        val submit = onNodeWithTag(AuthTestTags.EMAIL_LOGIN_SUBMIT)
        submit.assertIsNotEnabled()

        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_EMAIL).assertIsFocused().performTextInput("a@b.com")
        submit.assertIsNotEnabled()
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_PASSWORD).performTextInput("abcd1234")

        submit.assertIsEnabled().performClick()
        assertEquals(1, submits)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-GOOGLE/AC4")
    fun googleButtonAppearsOnlyWhenAvailableAndTheDividerOnlyWithAnotherWayIn() = runComposeUiTest {
        var links by mutableStateOf(EmailLoginLinks(onPhone = {}, onSignUp = {}, onForgotPassword = {}))
        var taps = 0
        setContent { AppTheme { EmailLoginScreen(state, {}, {}, {}, {}, links = links) } }
        awaitNode(hasText("Continue with Phone Number"))
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_GOOGLE).assertDoesNotExist()
        // 还有手机登录这一种，所以「or」在
        awaitNode(hasText("or"))

        links = EmailLoginLinks()
        awaitNoNode(hasText("or"))

        links = EmailLoginLinks(onGoogle = { taps++ })

        awaitNode(hasText("or"))
        awaitNode(hasTestTag(AuthTestTags.EMAIL_LOGIN_GOOGLE) and hasText("Continue with Google"))
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_GOOGLE).performScrollTo().performClick()
        assertEquals(1, taps)
    }

    @Test
    fun keyboardDoneSubmits() = runComposeUiTest {
        state = EmailLoginUiState("a@b.com", "abcd1234")
        show()

        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_PASSWORD).performImeAction()

        assertEquals(1, submits)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC5")
    fun loadingIsShownAndBlocksSubmit() = runComposeUiTest {
        state = EmailLoginUiState("a@b.com", "abcd1234", loading = true)
        show()

        awaitNode(hasContentDescription("Loading"))
        onNodeWithTag(AuthTestTags.EMAIL_LOGIN_SUBMIT).assertIsNotEnabled()
    }
}
