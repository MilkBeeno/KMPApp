package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGIN_PATH
import com.hlc.kmpapp.testing.REGION_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.testing.testSession
import com.hlc.kmpapp.ui.UiMessage
import io.ktor.http.encodedPath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhoneLoginViewModelTest {
    private val region = """{"country":"Singapore","nation":"65"}"""

    /** 创建后等默认区号取完。 */
    private suspend fun ViewModelTracker.create(backend: FakeBackend): PhoneLoginViewModel =
        track(PhoneLoginViewModel(backend.repository, backend.container.messages)).also { it.settle() }

    private fun FakeBackend.rememberDialCode(dialCode: String) = preferences.set("lastLoginDialCode", dialCode)

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-PHONE/AC1")
    fun startsWithTheDialCodeOfTheLastPhoneSignIn() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(region) }
        backend.rememberDialCode("86")

        val viewModel = viewModels.create(backend)

        assertEquals("86", viewModel.state.value.dialCode)
        assertTrue(backend.requestsTo(REGION_PATH).isEmpty())
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-PHONE/AC2")
    fun withoutARecordTheRegionDecidesAndFailureLeavesItEmpty() = runViewModelTest { viewModels ->
        val located = viewModels.create(FakeBackend { reply(region) })
        assertEquals("65", located.state.value.dialCode)

        val unknown = viewModels.create(FakeBackend { error("offline") })
        unknown.onPhoneChange("81234567")
        unknown.onPasswordChange("abcd1234")
        assertEquals("", unknown.state.value.dialCode)
        assertFalse(unknown.state.value.canSubmit)

        unknown.onDialCodeChange("65")
        assertTrue(unknown.state.value.canSubmit)
    }

    @Test
    fun lateRegionDoesNotOverwriteTheUsersChoice() = runViewModelTest { viewModels ->
        val answer = CompletableDeferred<Unit>()
        val backend = FakeBackend { answer.await(); reply(region) }
        val viewModel = viewModels.track(PhoneLoginViewModel(backend.repository, backend.container.messages))
        viewModel.onDialCodeChange("44")

        answer.complete(Unit)
        viewModel.settle()

        assertEquals("44", viewModel.state.value.dialCode)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-PHONE/AC3")
    fun successSavesTheSessionAndTheDialCode() = runViewModelTest { viewModels ->
        val backend = FakeBackend { if (it.url.encodedPath == REGION_PATH) reply(region) else replySignedIn(it) }
        val viewModel = viewModels.create(backend)
        viewModel.onDialCodeChange("86")
        viewModel.onPhoneChange("13800000000")
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        assertEquals(SessionChange.SignedIn, backend.sessions.changes.first())
        assertEquals(signedInProfile, backend.sessionStore.load()?.user)
        viewModel.settle()
        assertEquals("86", backend.preferences.get("lastLoginDialCode"))
        val body = backend.requestsTo(LOGIN_PATH).single().json()
        assertEquals("\"13800000000\"", body["account"].toString())
        assertEquals("86", body["nation"].toString())
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-PHONE/AC4")
    fun failureKeepsTheInputAndTheRememberedDialCode() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 2_010_028, message = "Incorrect account or password.") }
        backend.rememberDialCode("65")
        val viewModel = viewModels.create(backend)
        viewModel.onDialCodeChange("86")
        viewModel.onPhoneChange("13800000000")
        viewModel.onPasswordChange("wrong-pass")

        viewModel.submit()

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Incorrect account or password.", message.value)
        assertEquals(PhoneLoginUiState("86", "13800000000", "wrong-pass"), viewModel.state.first { !it.loading })
        assertEquals("65", backend.preferences.get("lastLoginDialCode"))
        assertNull(backend.sessions.session.value)
    }

    @Test
    fun phoneKeepsOnlyDigits() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend { reply(region) })

        viewModel.onPhoneChange("+65 8123-4567 ")

        assertEquals("6581234567", viewModel.state.value.phone)
    }

    @Test
    fun regionWithAnythingButDigitsIsIgnored() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend { reply("""{"nation":"+65"}""") })

        assertEquals("", viewModel.state.value.dialCode)
    }

    @Test
    fun dialCodeSurvivesSignOut() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession()) { reply(region) }
        backend.rememberDialCode("86")

        backend.sessions.end(SessionChange.SignedOut)

        assertEquals("86", viewModels.create(backend).state.value.dialCode)
    }

    @Test
    fun nothingSensitiveAppearsInToString() {
        val text = PhoneLoginUiState("65", "81234567", "abcd1234").toString()
        assertFalse("81234567" in text || "abcd1234" in text)
        assertFalse("81234567" in Contact.Phone("65", "81234567").toString())
        assertFalse("a@b.com" in Contact.Email("a@b.com").toString())
    }
}
