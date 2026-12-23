package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.crypto.CodeRequestCipher
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_request_failed
import com.hlc.kmpapp.resources.register_email_used
import com.hlc.kmpapp.testing.EXISTS_PATH
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.SEND_CODE_PATH
import com.hlc.kmpapp.testing.VERIFY_CODE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.string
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

class RegisterViewModelTest {
    private fun ViewModelTracker.create(backend: FakeBackend) = track(
        EmailRegisterViewModel(
            backend.repository,
            backend.container.messages,
            backend.container.navigator,
            backend.container.verifiedContact,
            backend.container.clock,
        ),
    )

    private suspend fun FakeBackend.message() = container.messages.pending.filterNotNull().first()

    private suspend fun EmailRegisterViewModel.sendAndAwait(): EmailRegisterUiState {
        sendCode()
        return state.first { !it.sending }
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-EMAIL/AC1")
    fun unusedEmailGetsARegisterCodeAndStartsTheCountdown() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replyRegistration(it) }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val state = viewModel.sendAndAwait()

        assertEquals(KmpCodeSendState.Counting(60), state.sendState)
        assertFalse(state.canSend)
        assertEquals("a@b.com", backend.requestsTo(EXISTS_PATH).single().json().string("email"))
        val request = backend.requestsTo(SEND_CODE_PATH).single()
        val body = request.json()
        assertEquals("a@b.com", request.url.parameters["m"])
        assertEquals("register", body.string("a"))
        assertEquals("text", body.string("t"))
        assertEquals("androidapp", body.string("s"))
        assertEquals("", body.string("x"))
        assertEquals("device-1", body.string("w"))
        assertEquals("1700000000000", body.string("u"))
        // 密文要能用同一个随机串和请求头的值算出来，服务端才解得开
        val expected = CodeRequestCipher("testkey2")
            .encrypt("a@b.com", request.headers["x-app-info"].orEmpty(), "1700000000000", body.string("v").orEmpty())
        assertEquals(expected, body.string("z"))
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-EMAIL/AC2")
    fun usedEmailGetsNoCodeAndNoCountdown() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply("""{"flag":true}""") }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val state = viewModel.sendAndAwait()

        assertEquals(Res.string.register_email_used, assertIs<UiMessage.Resource>(backend.message()).value)
        assertEquals(KmpCodeSendState.Ready, state.sendState)
        assertTrue(backend.requestsTo(SEND_CODE_PATH).isEmpty())
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-EMAIL/AC4")
    fun failedCheckGetsNoCodeAndShowsTheReason() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 500, message = "Service busy.") }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val state = viewModel.sendAndAwait()

        assertEquals("Service busy.", assertIs<UiMessage.Text>(backend.message()).value)
        assertEquals(KmpCodeSendState.Ready, state.sendState)
        assertTrue(backend.requestsTo(SEND_CODE_PATH).isEmpty())
    }

    @Test
    @Verifies("REQ-APP-AUTH-REGISTER-EMAIL/AC3")
    fun verifiedCodeOpensSetPasswordWithTheTicket() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replyRegistration(it) }
        backend.container.navigator.resetTo(listOf(AppRoute.Welcome, AppRoute.RegisterEntry, AppRoute.EmailRegister))
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.onCodeChange("123")
        assertFalse(viewModel.state.value.canVerify)
        viewModel.onCodeChange("1234")

        viewModel.verify()
        backend.container.navigator.stack.first { it.last().route == AppRoute.SetPassword }

        val pending = backend.container.verifiedContact.value
        assertEquals(Contact.Email("a@b.com"), pending?.contact)
        assertEquals(PasswordSetupPurpose.Register, pending?.purpose)
        assertEquals("ticket-1", pending?.ticket)
        val request = backend.requestsTo(VERIFY_CODE_PATH).single()
        assertEquals("a@b.com", request.url.parameters["m"])
        assertEquals(
            mapOf("email" to "a@b.com", "mobile" to "", "nation" to "0", "code" to "1234"),
            request.json().mapValues { it.value.toString().trim('"') },
        )
    }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC4")
    fun wrongCodeIsClearedAndTheReasonShown() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 2_010_021, message = "Incorrect email code.") }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.onCodeChange("1234")

        viewModel.verify()

        assertEquals("Incorrect email code.", assertIs<UiMessage.Text>(backend.message()).value)
        val state = viewModel.state.first { !it.verifying }
        assertEquals("", state.code)
        assertEquals("a@b.com", state.email)
        assertNull(backend.container.verifiedContact.value)
    }

    @Test
    fun networkErrorKeepsTheCodeSoItNeedNotBeRetyped() = runViewModelTest { viewModels ->
        val backend = FakeBackend { error("offline") }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.onCodeChange("1234")

        viewModel.verify()

        assertIs<UiMessage.Resource>(backend.message())
        assertEquals("1234", viewModel.state.first { !it.verifying }.code)
    }

    @Test
    fun codeIsNotSentToAnEmailThatWasChangedDuringTheCheck() = runViewModelTest { viewModels ->
        val checking = CompletableDeferred<Unit>()
        val answer = CompletableDeferred<Unit>()
        val backend = FakeBackend {
            checking.complete(Unit)
            answer.await()
            reply("""{"flag":false}""")
        }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        viewModel.sendCode()
        checking.await()
        viewModel.onEmailChange("a@b")
        answer.complete(Unit)

        val state = viewModel.state.first { !it.sending }
        assertEquals(KmpCodeSendState.Ready, state.sendState)
        assertTrue(backend.requestsTo(SEND_CODE_PATH).isEmpty())
    }

    @Test
    fun emailAndCodeNeverAppearInToString() {
        val text = EmailRegisterUiState(email = "a@b.com", code = "1234").toString()
        assertFalse("a@b.com" in text || "1234" in text)
    }

    @Test
    fun verificationWithoutATicketIsAFailure() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply("""{"flag":true}""") }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.onCodeChange("1234")

        viewModel.verify()

        assertEquals(Res.string.common_request_failed, assertIs<UiMessage.Resource>(backend.message()).value)
        assertNull(backend.container.verifiedContact.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC5")
    fun failedSendStopsTheCountdownAndCanBeRetried() = runViewModelTest { viewModels ->
        val backend = FakeBackend {
            if (it.url.encodedPath == EXISTS_PATH) reply("""{"flag":false}""")
            else reply(code = 2_010_025, message = "Daily code limit reached.")
        }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val state = viewModel.sendAndAwait()

        assertEquals("Daily code limit reached.", assertIs<UiMessage.Text>(backend.message()).value)
        assertEquals(KmpCodeSendState.Resend, state.sendState)
        assertTrue(state.canSend)
    }

    @Test
    fun sendReportedAsNotOkIsAFailure() = runViewModelTest { viewModels ->
        val backend = FakeBackend {
            if (it.url.encodedPath == EXISTS_PATH) reply("""{"flag":false}""") else reply("""{"isOk":false}""")
        }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")

        val state = viewModel.sendAndAwait()

        assertEquals(KmpCodeSendState.Resend, state.sendState)
        assertIs<UiMessage.Resource>(backend.message())
    }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC3")
    fun invalidEmailStopsTheCountdownUntilItIsValidAgain() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replyRegistration(it) }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.sendAndAwait()

        viewModel.onEmailChange("a@b")

        assertEquals(KmpCodeSendState.Resend, viewModel.state.value.sendState)
        assertFalse(viewModel.state.value.canSend)

        viewModel.onEmailChange("a@b.com")

        assertEquals(KmpCodeSendState.Resend, viewModel.state.value.sendState)
        assertTrue(viewModel.state.value.canSend)
    }

    @Test
    @Verifies("REQ-APP-AUTH-VERIFY-CODE/AC7")
    fun anotherValidEmailKeepsTheCountdownAndTheCode() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replyRegistration(it) }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.sendAndAwait()
        viewModel.onCodeChange("1234")

        viewModel.onEmailChange("c@d.com")

        assertEquals(KmpCodeSendState.Counting(60), viewModel.state.value.sendState)
        assertEquals("1234", viewModel.state.value.code)
        assertFalse(viewModel.state.value.canSend)
    }

    @Test
    fun shownSecondsFollowTheClockAndEndInResend() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replyRegistration(it) }
        val viewModel = viewModels.create(backend)
        viewModel.onEmailChange("a@b.com")
        viewModel.sendAndAwait()

        backend.now += 15_000
        viewModel.state.first { it.sendState == KmpCodeSendState.Counting(45) }
        backend.now += 45_000

        assertTrue(viewModel.state.first { it.sendState == KmpCodeSendState.Resend }.canSend)
    }
}
