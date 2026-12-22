package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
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
class AreaPickerUiTest : UiTestBase() {
    private var dialCode by mutableStateOf("1")
    private var open by mutableStateOf(true)

    /** 只放面板里的内容，不经过弹出动画。 */
    private fun ComposeUiTest.showContent() = setContent {
        AppTheme { Column(Modifier.fillMaxSize()) { AreaPickerContent(dialCode) { dialCode = it.dialCode } } }
    }

    private fun ComposeUiTest.scrollTo(countryCode: String) =
        onNodeWithTag(AuthTestTags.AREA_LIST).performScrollToNode(hasTestTag(AuthTestTags.areaRow(countryCode)))

    @Test
    @Verifies("REQ-APP-AUTH-AREA-PICKER/AC1")
    fun sheetShowsGroupsAndMarksEveryRowWithTheCurrentDialCode() = runComposeUiTest {
        setContent {
            AppTheme { if (open) AreaPickerSheet(dialCode, { dialCode = it.dialCode }, { open = false }) }
        }
        awaitNode(hasText("Select Country/Region"))
        onNodeWithTag(AuthTestTags.areaGroup('A')).assertIsDisplayed()
        onNodeWithTag(AuthTestTags.areaRow("AF")).assertIsDisplayed().assertIsNotSelected()
            .assertTextEquals("Afghanistan", "+93")

        scrollTo("CA")
        onNodeWithTag(AuthTestTags.areaRow("CA")).assertIsSelected()
        scrollTo("US")
        onNodeWithTag(AuthTestTags.areaRow("US")).assertIsSelected()
    }

    @Test
    @Verifies("REQ-APP-AUTH-AREA-PICKER/AC3")
    fun nonsenseSearchShowsTheEmptyMessage() = runComposeUiTest {
        showContent()

        onNodeWithTag(AuthTestTags.AREA_SEARCH).performTextInput("zzzz")

        awaitNode(hasText("No results related to zzzz"))
        onNodeWithTag(AuthTestTags.AREA_LIST).assertDoesNotExist()
    }

    @Test
    fun searchStartsFromTheTopAndHidesTheLetterIndex() = runComposeUiTest {
        showContent()
        awaitNode(hasText("Afghanistan"))
        onNodeWithTag(AuthTestTags.areaIndex('S')).performClick()
        awaitNode(hasTestTag(AuthTestTags.areaGroup('S')))

        onNodeWithTag(AuthTestTags.AREA_SEARCH).performTextInput("an")

        awaitNode(hasTestTag(AuthTestTags.areaRow("AF")))
        onNodeWithTag(AuthTestTags.areaIndex('S')).assertDoesNotExist()
    }

    @Test
    @Verifies("REQ-APP-AUTH-AREA-PICKER/AC4")
    fun choosingSingaporeClosesTheSheetAndSetsTheDialCode() = runComposeUiTest {
        setContent {
            AppTheme { if (open) AreaPickerSheet(dialCode, { dialCode = it.dialCode }, { open = false }) }
        }
        awaitNode(hasText("Select Country/Region"))
        onNodeWithTag(AuthTestTags.AREA_SEARCH).performTextInput("sing")
        awaitNoNode(hasText("Afghanistan"))

        // 面板在单独的窗口里，Android 的测试环境要用语义动作才点得到
        onNodeWithTag(AuthTestTags.areaRow("SG")).performSemanticsAction(SemanticsActions.OnClick)

        awaitNoNode(hasText("Select Country/Region"))
        assertEquals("65", dialCode)
        assertEquals(false, open)
    }

    @Test
    @Verifies("REQ-APP-AUTH-AREA-PICKER/AC5")
    fun indexLetterScrollsToItsGroup() = runComposeUiTest {
        showContent()
        awaitNode(hasText("Afghanistan"))
        onNodeWithTag(AuthTestTags.areaGroup('S')).assertDoesNotExist()

        onNodeWithTag(AuthTestTags.areaIndex('S')).performClick()

        awaitNode(hasTestTag(AuthTestTags.areaGroup('S')))
        onNodeWithTag(AuthTestTags.areaGroup('S')).assertIsDisplayed()
        onNodeWithText("Afghanistan").assertDoesNotExist()
    }
}
