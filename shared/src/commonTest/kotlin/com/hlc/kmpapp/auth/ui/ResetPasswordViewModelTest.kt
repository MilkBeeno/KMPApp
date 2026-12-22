package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.EXISTS_PATH
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.REGION_PATH
import com.hlc.kmpapp.testing.SEND_CODE_PATH
import com.hlc.kmpapp.testing.VERIFY_CODE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.string
import com.hlc.kmpapp.ui.UiMessage
import io.ktor.http.encodedPath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ResetPasswordViewModelTest {
    private fun ViewModelTracker.create(backend: FakeBackend) = track(
        ResetPasswordViewModel(
            backend.repository,
            backend.container.messages,
            backend.container.navigator,
            backend.container.verifiedContact,
            backend.container.clock,
        ),
    )

    private fun located() = FakeBackend {
        if (it.url.encodedPath == REGION_PATH) reply("""{"nation":"65"}""") else replyRegistration(it)
    }

    private suspend fun ResetPasswordViewModel.sendAndAwait(): ResetPasswordUiState {
        sendCode()
        return state.first { !it.sending }
    }

    @Test
    fun startsWithEmail() = runViewModelTest { viewModels ->
        val state = viewModels.create(FakeBackend()).state.value
        assertFalse(state.viaPhone)
        assertFalse(state.canSend)
    }

    @Test
    @Verifies("REQ-APP-AUTH-RESET-PASSWORD/AC2")
    fun switchingClearsInputCodeAndCountdown() = runViewModelTest { viewModels ->
        val backend = located()
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.sendAndAwait()
        viewModel.onCodeChange("1234")
        assertEquals(KmpCodeSendState.Counting(60), viewModel.state.value.sendState)

        viewModel.switchMethod()
        viewModel.settle()

        assertEquals(ResetPasswordUiState(viaPhone = true, dialCode = "65"), viewModel.state.value)

        viewModel.onPhoneChange("81234567")
        viewModel.switchMethod()

        assertEquals(ResetPasswordUiState(viaPhone = false, dialCode = "65"), viewModel.state.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-RESET-PASSWORD/AC3")
    fun sendsAResetCodeWithoutCheckingWhetherTheAccountExists() = runViewModelTest { viewModels ->
        val backend = located()
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val state = viewModel.sendAndAwait()

        assertEquals(KmpCodeSendState.Counting(60), state.sendState)
        assertTrue(backend.requestsTo(EXISTS_PATH).isEmpty())
        val request = backend.requestsTo(SEND_CODE_PATH).single()
        assertEquals("a@b.com", request.url.parameters["m"])
        assertEquals("reset", request.json().string("a"))
        assertEquals("", request.json().string("x"))
    }

    @Test
    fun phoneCodeCarriesTheDialCode() = runViewModelTest { viewModels ->
        val backend = located()
        val viewModel = viewModels.create(backend)
        viewModel.switchMethod()
        viewModel.settle()
        viewModel.onPhoneChange("81234567")

        viewModel.sendAndAwait()

        val request = backend.requestsTo(SEND_CODE_PATH).single()
        assertEquals("81234567", request.url.parameters["m"])
        assertEquals("65", request.json().string("x"))
        assertEquals("reset", request.json().string("a"))
    }

    @Test
    @Verifies("REQ-APP-AUTH-RESET-PASSWORD/AC4")
    fun verifiedCodeOpensSetPasswordWithTheTicket() = runViewModelTest { viewModels ->
        val backend = located()
        backend.container.navigator.resetTo(listOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.ResetPassword))
        val viewModel = viewModels.create(backend)
        viewModel.switchMethod()
        viewModel.settle()
        viewModel.onPhoneChange("81234567")
        viewModel.onCodeChange("1234")

        viewModel.verify()
        backend.container.navigator.stack.first { it.last().route == AppRoute.SetPassword }

        val verified = backend.container.verifiedContact.value
        assertEquals(Contact.Phone("65", "81234567"), verified?.contact)
        assertEquals("ticket-1", verified?.ticket)
        assertEquals(PasswordSetupPurpose.Reset, verified?.purpose)
        val request = backend.requestsTo(VERIFY_CODE_PATH).single()
        assertEquals("81234567", request.url.parameters["m"])
        // nation 是数字，其余是字符串
        assertEquals(
            Json.parseToJsonElement("""{"email":"","mobile":"81234567","nation":65,"code":"1234"}"""), request.json(),
        )
    }

    @Test
    @Verifies("REQ-APP-AUTH-RESET-PASSWORD/AC5")
    fun phoneDialCodeFollowsTheSameRuleAsPhoneSignIn() = runViewModelTest { viewModels ->
        val remembered = located().apply { preferences.set("lastLoginDialCode", "86") }
        val first = viewModels.create(remembered).apply { switchMethod() }
        first.settle()
        assertEquals("86", first.state.value.dialCode)
        assertTrue(remembered.requestsTo(REGION_PATH).isEmpty())

        val byRegion = viewModels.create(located()).apply { switchMethod() }
        byRegion.settle()
        assertEquals("65", byRegion.state.value.dialCode)

        val unknown = viewModels.create(FakeBackend { error("offline") }).apply { switchMethod() }
        unknown.settle()
        unknown.onPhoneChange("81234567")
        assertEquals("", unknown.state.value.dialCode)
        assertFalse(unknown.state.value.canSend)
    }

    @Test
    fun wrongCodeIsClearedAndFailedSendCanBeRetried() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 2_010_021, message = "Incorrect email code.") }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val afterSend = viewModel.sendAndAwait()
        assertEquals(KmpCodeSendState.Resend, afterSend.sendState)
        assertTrue(afterSend.canSend)

        viewModel.onCodeChange("1234")
        viewModel.verify()

        assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("", viewModel.state.first { !it.verifying && it.code.isEmpty() }.code)
    }

    @Test
    fun phoneKeepsOnlyDigitsAndLateRegionDoesNotOverwriteTheChoice() = runViewModelTest { viewModels ->
        val answer = CompletableDeferred<Unit>()
        val backend = FakeBackend { answer.await(); reply("""{"nation":"65"}""") }
        val viewModel = viewModels.create(backend)
        viewModel.switchMethod()
        viewModel.onDialCodeChange("44")
        viewModel.onPhoneChange("(81) 234-567")

        answer.complete(Unit)
        viewModel.settle()

        assertEquals("44", viewModel.state.value.dialCode)
        assertEquals("81234567", viewModel.state.value.phone)
    }

    @Test
    fun invalidContactStopsTheCountdown() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(located())
        viewModel.onEmailChange("a@b.com")
        viewModel.sendAndAwait()

        viewModel.onEmailChange("a@b")

        assertEquals(KmpCodeSendState.Resend, viewModel.state.value.sendState)
        assertFalse(viewModel.state.value.canSend)
    }

    @Test
    fun accountAndCodeNeverAppearInToString() {
        val text = ResetPasswordUiState(email = "a@b.com", phone = "81234567", code = "1234").toString()
        assertFalse("a@b.com" in text || "81234567" in text || "1234" in text)
    }
}
