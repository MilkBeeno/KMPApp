package com.hlc.kmpapp.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNoNode
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test

/** 点区号 → 面板 → 选中 → 页面上的区号，两处用到手机号输入的页面各走一遍。 */
@OptIn(ExperimentalTestApi::class)
class PhoneFieldUiTest : UiTestBase() {
    private suspend fun ComposeUiTest.pickSingapore(dialCodeTag: String) {
        awaitNode(hasTestTag(dialCodeTag) and hasContentDescription("Country/Region code, +1"))
        onNodeWithTag(dialCodeTag).performClick()
        awaitNode(hasText("Select Country/Region"))
        onNodeWithTag(AuthTestTags.AREA_SEARCH).performTextInput("singapore")
        awaitNode(hasTestTag(AuthTestTags.areaRow("SG")))
        // 面板在单独的窗口里，Android 的测试环境要用语义动作才点得到
        onNodeWithTag(AuthTestTags.areaRow("SG")).performSemanticsAction(SemanticsActions.OnClick)
        awaitNoNode(hasText("Select Country/Region"))
        onNodeWithTag(dialCodeTag).assertContentDescriptionEquals("Country/Region code, +65")
    }

    @Test
    @Verifies("REQ-APP-AUTH-AREA-PICKER/AC1", "REQ-APP-AUTH-AREA-PICKER/AC4")
    fun phoneLoginDialCodeOpensThePickerAndTakesTheChoice() = runComposeUiTest {
        var state by mutableStateOf(PhoneLoginUiState(dialCode = "1"))
        setContent {
            AppTheme {
                PhoneLoginScreen(state, { state = state.copy(dialCode = it) }, {}, {}, {}, {}, {})
            }
        }

        pickSingapore(AuthTestTags.PHONE_LOGIN_DIAL_CODE)
    }

    @Test
    fun resetPasswordDialCodeOpensThePickerAndTakesTheChoice() = runComposeUiTest {
        var state by mutableStateOf(ResetPasswordUiState(viaPhone = true, dialCode = "1"))
        val actions = ResetPasswordActions(onDialCodeChange = { state = state.copy(dialCode = it) })
        setContent { AppTheme { ResetPasswordScreen(state, actions, onBack = {}) } }

        pickSingapore(AuthTestTags.RESET_DIAL_CODE)
    }

    @Test
    fun methodCannotBeSwitchedWhileARequestIsRunning() = runComposeUiTest {
        setContent {
            AppTheme { ResetPasswordScreen(ResetPasswordUiState(sending = true), ResetPasswordActions(), onBack = {}) }
        }

        awaitNode(hasText("Via Phone"))
        onNodeWithTag(AuthTestTags.RESET_SWITCH).assertIsNotEnabled()
    }
}
