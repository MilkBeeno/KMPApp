package com.hlc.kmpapp.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ProfileSetupScreenUiTest : UiTestBase() {
    private var state by mutableStateOf(ProfileSetupUiState(nickname = "trader_01", initialNickname = "trader_01"))
    private val clicks = mutableListOf<String>()

    private suspend fun ComposeUiTest.show() {
        setContent {
            AppTheme {
                ProfileSetupScreen(
                    state = state,
                    onNicknameChange = { state = state.copy(nickname = it) },
                    onRefreshNickname = { clicks += "refresh" },
                    onPickAvatar = { clicks += "avatar" },
                    onContinue = { clicks += "continue" },
                    onSkip = { clicks += "skip" },
                )
            }
        }
        awaitNode(hasText("Welcome to Followme"))
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC3")
    fun tooShortNameShowsTheLengthErrorAndBlocksContinue() = runComposeUiTest {
        show()
        onNodeWithTag(AuthTestTags.PROFILE_CONTINUE).assertIsNotEnabled()

        onNodeWithTag(AuthTestTags.PROFILE_USERNAME).performTextReplacement("ab")

        awaitNode(hasText("Username must have between 3 and 30 characters"))
        onNodeWithTag(AuthTestTags.PROFILE_CONTINUE).assertIsNotEnabled()
    }

    @Test
    fun invalidCharactersShowTheirOwnErrorAndAValidNameClearsIt() = runComposeUiTest {
        show()

        onNodeWithTag(AuthTestTags.PROFILE_USERNAME).performTextReplacement("bad name!")
        awaitNode(hasText("Username can only contain letters, numbers, -, and _."))

        onNodeWithTag(AuthTestTags.PROFILE_USERNAME).performTextReplacement("good_name")
        awaitNoNode(hasText("Username can only contain letters, numbers, -, and _."))
        onNodeWithTag(AuthTestTags.PROFILE_CONTINUE).assertIsEnabled()
    }

    @Test
    fun everyControlReportsItsOwnAction() = runComposeUiTest {
        state = state.copy(nickname = "good_name")
        show()

        onNodeWithTag(AuthTestTags.PROFILE_AVATAR).performScrollTo().performClick()
        onNodeWithTag(AuthTestTags.PROFILE_REFRESH).performScrollTo().performClick()
        onNodeWithTag(AuthTestTags.PROFILE_CONTINUE).performScrollTo().performClick()
        onNodeWithTag(AuthTestTags.PROFILE_SKIP).performScrollTo().performClick()

        assertEquals(listOf("avatar", "refresh", "continue", "skip"), clicks)
    }
}
