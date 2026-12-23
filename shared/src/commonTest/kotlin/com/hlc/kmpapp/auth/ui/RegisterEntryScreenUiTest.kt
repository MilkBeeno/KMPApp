package com.hlc.kmpapp.auth.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.awaitNode
import com.hlc.kmpapp.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RegisterEntryScreenUiTest : UiTestBase() {
    private val opened = mutableListOf<String>()
    private val uriHandler = object : UriHandler {
        override fun openUri(uri: String) {
            opened += uri
        }
    }

    private suspend fun ComposeUiTest.show(userAgreementUrl: String, privacyPolicyUrl: String): SemanticsNodeInteraction {
        setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                AppTheme { RegisterEntryScreen(userAgreementUrl, privacyPolicyUrl, {}, {}, {}) }
            }
        }
        awaitNode(hasTestTag(AuthTestTags.REGISTER_ENTRY_AGREEMENT) and hasText("User Agreement", substring = true))
        return onNodeWithTag(AuthTestTags.REGISTER_ENTRY_AGREEMENT).performScrollTo()
    }

    /** 协议名称在句子中间，测试里点不准，所以走读屏用的同一个入口。 */
    private fun SemanticsNodeInteraction.linkLabels(): List<String> =
        fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label }

    private fun SemanticsNodeInteraction.openLink(label: String) {
        fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == label }.action()
    }

    /** 句子里看得见的那个链接：取出它的点击处理并调用，等同于点中它。 */
    private fun SemanticsNodeInteraction.tapVisibleLink(label: String) {
        val text = fetchSemanticsNode().config[SemanticsProperties.Text].single()
        val start = text.text.indexOf(label)
        val link = text.getLinkAnnotations(start, start + label.length).single().item as LinkAnnotation.Clickable
        link.linkInteractionListener?.onClick(link)
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-ENTRY/AC2")
    fun agreementSentenceIsShownWordForWord() = runComposeUiTest {
        val agreement = show("https://example.test/agreement", "https://example.test/privacy")

        agreement.assertTextEquals(
            "By continuing, you agree to our User Agreement and acknowledge that you understand the Privacy Policy.",
        )
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-ENTRY/AC3")
    fun eachLinkOpensItsOwnPage() = runComposeUiTest {
        val agreement = show("https://example.test/agreement", "https://example.test/privacy")
        assertEquals(listOf("User Agreement", "Privacy Policy"), agreement.linkLabels())

        agreement.openLink("User Agreement")
        agreement.openLink("Privacy Policy")

        assertEquals(listOf("https://example.test/agreement", "https://example.test/privacy"), opened)

        opened.clear()
        agreement.tapVisibleLink("Privacy Policy")
        agreement.tapVisibleLink("User Agreement")

        assertEquals(listOf("https://example.test/privacy", "https://example.test/agreement"), opened)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-GOOGLE/AC4")
    fun googleButtonAndDividerAppearOnlyWhenGoogleSignInIsAvailable() = runComposeUiTest {
        var onGoogle by mutableStateOf<(() -> Unit)?>(null)
        var taps = 0
        setContent { AppTheme { RegisterEntryScreen("", "", {}, {}, {}, onGoogle = onGoogle) } }
        awaitNode(hasText("Sign up with Email"))
        onNodeWithTag(AuthTestTags.REGISTER_ENTRY_GOOGLE).assertDoesNotExist()
        onNodeWithText("or").assertDoesNotExist()

        onGoogle = { taps++ }

        awaitNode(hasText("or"))
        onNodeWithTag(AuthTestTags.REGISTER_ENTRY_GOOGLE).performScrollTo().performClick()
        assertEquals(1, taps)
    }

    @Test
    fun namesAreNotLinksWhileTheirAddressesAreMissing() = runComposeUiTest {
        val agreement = show(userAgreementUrl = "", privacyPolicyUrl = "https://example.test/privacy")

        assertEquals(listOf("Privacy Policy"), agreement.linkLabels())
        agreement.assertTextEquals(
            "By continuing, you agree to our User Agreement and acknowledge that you understand the Privacy Policy.",
        )
    }
}
