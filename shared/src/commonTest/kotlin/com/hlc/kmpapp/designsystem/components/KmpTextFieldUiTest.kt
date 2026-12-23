package com.hlc.kmpapp.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KmpTextFieldUiTest : UiTestBase() {
    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC6")
    fun eyeIconTogglesBetweenDotsAndPlainText() = runComposeUiTest {
        setContent { KmpTheme { KmpTextField("abc123", {}, label = "Password", password = true, fieldTestTag = FIELD) } }
        awaitNode(hasContentDescription("Show password"))
        assertEquals("••••••", shownText())

        onNodeWithContentDescription("Show password").performClick()
        awaitNode(hasContentDescription("Hide password"))
        assertEquals("abc123", shownText())

        onNodeWithContentDescription("Hide password").performClick()
        awaitNode(hasContentDescription("Show password"))
        assertEquals("••••••", shownText())
    }

    @Test
    fun inputLongerThanMaxLengthIsCut() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent { KmpTheme { KmpTextField(value, { value = it }, label = "Name", maxLength = 3, fieldTestTag = FIELD) } }

        onNodeWithTag(FIELD).performTextInput("abcdef")

        assertEquals("abc", value)
    }

    @Test
    fun limitInputKeepsExistingCharactersWhenFull() {
        assertEquals("1234", limitInput(current = "1234", input = "91234", maxLength = 4))
        assertEquals("1234", limitInput(current = "1234", input = "12934", maxLength = 4))
        assertEquals("5678", limitInput(current = "1234", input = "567890", maxLength = 4))
        assertEquals("1239", limitInput(current = "12", input = "12399", maxLength = 4))
    }

    @Test
    fun clearButtonEmptiesTheField() = runComposeUiTest {
        var value by mutableStateOf("a@b.com")
        setContent { KmpTheme { KmpTextField(value, { value = it }, label = "Email", clearable = true, fieldTestTag = FIELD) } }
        awaitNode(hasContentDescription("Clear"))

        onNodeWithContentDescription("Clear").performClick()

        assertEquals("", value)
        onNodeWithTag(FIELD).assertIsFocused()
    }

    @Test
    fun errorTextIsShownAndAnnounced() = runComposeUiTest {
        setContent { KmpTheme { KmpTextField("ab", {}, label = "Name", errorText = "Too short", fieldTestTag = FIELD) } }

        onNodeWithText("Too short").assertIsDisplayed()
        assertEquals("Too short", onNodeWithTag(FIELD).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error))
    }

    @Test
    fun screenReaderHearsNameAndContentButNotPasswords() = runComposeUiTest {
        var password by mutableStateOf(false)
        setContent { KmpTheme { KmpTextField("ab", {}, label = "Name", password = password, fieldTestTag = FIELD) } }

        onNodeWithTag(FIELD).assertContentDescriptionEquals("Name, ab")
        password = true
        onNodeWithTag(FIELD).assertContentDescriptionEquals("Name")
    }

    private fun ComposeUiTest.shownText(): String? =
        onNodeWithTag(FIELD).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text

    private companion object {
        const val FIELD = "test.field.input"
    }
}
