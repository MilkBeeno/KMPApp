package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_request_failed
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGIN_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.ui.UiMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EmailLoginViewModelTest {
    private fun ViewModelTracker.create(backend: FakeBackend) =
        track(EmailLoginViewModel(backend.repository, backend.container.messages))

    private fun EmailLoginViewModel.fill() {
        onEmailChange("a@b.com")
        onPasswordChange("abcd1234")
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC1")
    fun submitNeedsAValidEmailAndAPassword() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend())
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onEmailChange("a@b.com")
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onPasswordChange("1")
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onEmailChange("a@b")
        assertFalse(viewModel.state.value.canSubmit)
    }

    @Test
    fun invalidInputSendsNothing() = runViewModelTest { viewModels ->
        val backend = FakeBackend()
        val viewModel = viewModels.create(backend)

        viewModel.submit()

        assertFalse(viewModel.state.value.loading)
        assertTrue(backend.requests.isEmpty())
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC2")
    fun successSavesTheSessionAndReportsSignIn() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replySignedIn(it) }
        val viewModel = viewModels.create(backend)
        viewModel.fill()

        viewModel.submit()

        assertEquals(SessionChange.SignedIn, backend.sessions.changes.first())
        assertEquals(signedInProfile, backend.sessionStore.load()?.user)
        // 等提交的协程走完再看状态
        withContext(Dispatchers.Main) {}
        assertTrue(viewModel.state.value.loading, "离开页面前不能再次提交")
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC3")
    fun serverReasonIsShownAndInputIsKept() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 2_010_028, message = "Incorrect account or password.") }
        val viewModel = viewModels.create(backend)
        viewModel.fill()

        viewModel.submit()

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Incorrect account or password.", message.value)
        assertEquals(EmailLoginUiState("a@b.com", "abcd1234", loading = false), viewModel.state.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC4")
    fun networkErrorShowsTheGenericMessage() = runViewModelTest { viewModels ->
        val backend = FakeBackend { error("offline") }
        val viewModel = viewModels.create(backend)
        viewModel.fill()

        viewModel.submit()

        val message = assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        assertEquals(Res.string.common_request_failed, message.value)
        assertEquals(EmailLoginUiState("a@b.com", "abcd1234", loading = false), viewModel.state.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC5")
    fun secondSubmitWhileLoadingIsIgnored() = runViewModelTest { viewModels ->
        val answer = CompletableDeferred<Unit>()
        val backend = FakeBackend { answer.await(); reply(code = 1, message = "no") }
        val viewModel = viewModels.create(backend)
        viewModel.fill()

        viewModel.submit()
        assertTrue(viewModel.state.value.loading)
        viewModel.submit()
        answer.complete(Unit)

        viewModel.state.first { !it.loading }
        assertEquals(1, backend.requestsTo(LOGIN_PATH).size)
    }

    @Test
    fun passwordNeverAppearsInToString() {
        assertFalse("abcd1234" in EmailLoginUiState("a@b.com", "abcd1234").toString())
    }
}
