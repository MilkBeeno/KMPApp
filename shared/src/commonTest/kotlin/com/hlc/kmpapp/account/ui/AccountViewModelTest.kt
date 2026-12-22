package com.hlc.kmpapp.account.ui

import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGOUT_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.testing.testSession
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountViewModelTest {
    private fun ViewModelTracker.create(backend: FakeBackend) =
        track(AccountViewModel(backend.sessions.session, backend.repository))

    @Test
    @Verifies("REQ-APP-ACCOUNT-OVERVIEW/AC1")
    fun phoneIsShownWithItsDialCode() = runViewModelTest { viewModels ->
        for (dialCode in listOf("65", "+65")) {
            val session = Session("t", signedInProfile.copy(dialCode = dialCode))
            assertEquals("+65 81234567", viewModels.create(FakeBackend(session)).state.value.phone)
        }
    }

    @Test
    fun blankContactsAreUnbound() = runViewModelTest { viewModels ->
        val state = viewModels.create(FakeBackend(testSession())).state.value
        assertNull(state.phone)
        assertNull(state.email)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-OVERVIEW/AC3")
    fun stateFollowsTheSession() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession(nickname = "old"))
        val viewModel = viewModels.create(backend)
        assertEquals("old", viewModel.state.value.nickname)

        backend.sessions.refresh(backend.sessions.snapshot().version, token = null, signedInProfile)

        assertEquals("a@b.com", viewModel.state.first { it.nickname == "new" }.email)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-LOGOUT/AC3")
    fun confirmingNotifiesTheServerAndClearsTheSession() = runViewModelTest { viewModels ->
        val notified = CompletableDeferred<HttpRequestData>()
        val backend = FakeBackend(testSession("token-1")) { notified.complete(it); reply() }
        val viewModel = viewModels.create(backend)
        viewModel.askSignOut()
        assertTrue(viewModel.state.first { it.confirmingSignOut }.confirmingSignOut)

        viewModel.confirmSignOut()

        assertEquals(SessionChange.SignedOut, backend.sessions.changes.first())
        assertNull(backend.sessions.session.value)
        assertNull(backend.sessionStore.load())
        val request = notified.await()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("Bearer token-1", request.headers["Authorization"])
        assertEquals(1, backend.requestsTo(LOGOUT_PATH).size)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-LOGOUT/AC4")
    fun signOutWorksOffline() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession()) { error("offline") }

        val viewModel = viewModels.create(backend)
        viewModel.askSignOut()
        viewModel.confirmSignOut()

        assertEquals(SessionChange.SignedOut, backend.sessions.changes.first())
        assertNull(backend.sessionStore.load())
    }

    @Test
    fun secondConfirmDoesNotSignOutAgain() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession())
        val viewModel = viewModels.create(backend)
        viewModel.askSignOut()

        viewModel.confirmSignOut()
        viewModel.confirmSignOut()

        assertEquals(SessionChange.SignedOut, backend.sessions.changes.first())
        // 用真实时间等：第二次退出如果发生，是在后台线程上
        val second = withContext(Dispatchers.Default) { withTimeoutOrNull(300) { backend.sessions.changes.first() } }
        assertNull(second)
    }

    @Test
    fun cancellingKeepsTheSession() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession())
        val viewModel = viewModels.create(backend)
        viewModel.askSignOut()
        viewModel.state.first { it.confirmingSignOut }

        viewModel.cancelSignOut()

        assertFalse(viewModel.state.first { !it.confirmingSignOut }.confirmingSignOut)
        assertEquals(testSession(), backend.sessions.session.value)
        assertTrue(backend.requests.isEmpty())
    }
}
