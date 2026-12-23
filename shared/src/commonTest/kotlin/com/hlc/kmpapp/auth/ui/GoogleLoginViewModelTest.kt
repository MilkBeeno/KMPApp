package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.data.GoogleAuthorization
import com.hlc.kmpapp.auth.data.GoogleAuthorizer
import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.navigation.SessionNavigation
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_request_failed
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.GOOGLE_LOGIN_PATH
import com.hlc.kmpapp.testing.SIGN_IN_STATE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.signInStateJson
import com.hlc.kmpapp.testing.signedInProfile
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoogleLoginViewModelTest {
    private val granted = GoogleAuthorization.Granted(idToken = "google-id-token", displayName = "Ada L")

    private fun ViewModelTracker.create(backend: FakeBackend, authorizer: GoogleAuthorizer) =
        track(GoogleLoginViewModel(authorizer, backend.repository, backend.container.messages))

    private fun signedInBackend() = FakeBackend {
        if (it.url.encodedPath == GOOGLE_LOGIN_PATH) reply("""{"user":{"id":7},"isNext":false}""", cookie = "USER_TOKEN=fresh")
        else reply(signInStateJson())
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-GOOGLE/AC1")
    fun grantedAuthorizationSignsInAndSkipsProfileSetup() = runViewModelTest { viewModels ->
        val backend = signedInBackend()
        val viewModel = viewModels.create(backend) { granted }

        viewModel.start()

        // 是登录而不是注册：直接进账号信息页，不经过完善资料
        assertEquals(SessionChange.SignedIn, backend.sessions.changes.first())
        assertEquals(listOf(AppRoute.Account), SessionNavigation().after(SessionChange.SignedIn))
        assertEquals(signedInProfile, backend.sessionStore.load()?.user)
        assertEquals(
            Json.parseToJsonElement("""{"token":"google-id-token","nickName":"Ada L","platform":"google"}"""),
            backend.requestsTo(GOOGLE_LOGIN_PATH).single().json(),
        )
        assertEquals("Bearer fresh", backend.requestsTo(SIGN_IN_STATE_PATH).single().headers["Authorization"])
        viewModel.settle()
        assertTrue(viewModel.loading.value, "离开页面前不能再点")
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-GOOGLE/AC2")
    fun cancellingSendsNothingAndSaysNothing() = runViewModelTest { viewModels ->
        val backend = FakeBackend()
        val viewModel = viewModels.create(backend) { GoogleAuthorization.Cancelled }

        viewModel.start()
        viewModel.settle()

        assertFalse(viewModel.loading.value)
        assertTrue(backend.requests.isEmpty())
        assertNull(backend.container.messages.pending.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-GOOGLE/AC3")
    fun serverRejectionShowsItsReason() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 2_010_029, message = "Account is disabled.") }
        val viewModel = viewModels.create(backend) { granted }

        viewModel.start()

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Account is disabled.", message.value)
        viewModel.settle()
        assertFalse(viewModel.loading.value)
        assertNull(backend.sessions.session.value)
    }

    @Test
    fun failedAuthorizationSaysRequestFailedWithoutCallingTheServer() = runViewModelTest { viewModels ->
        val backend = FakeBackend()
        val viewModel = viewModels.create(backend) { GoogleAuthorization.Failed }

        viewModel.start()

        val message = assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        assertEquals(Res.string.common_request_failed, message.value)
        assertTrue(backend.requests.isEmpty())
    }

    @Test
    fun authorizerThatThrowsCountsAsFailed() = runViewModelTest { viewModels ->
        val backend = FakeBackend()
        val viewModel = viewModels.create(backend) { error("no Google services") }

        viewModel.start()

        assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        viewModel.settle()
        assertFalse(viewModel.loading.value)
    }

    @Test
    fun secondTapWhileAuthorizingIsIgnored() = runViewModelTest { viewModels ->
        var opened = 0
        val answer = CompletableDeferred<GoogleAuthorization>()
        val viewModel = viewModels.create(FakeBackend()) {
            opened++
            answer.await()
        }

        viewModel.start()
        viewModel.start()
        answer.complete(GoogleAuthorization.Cancelled)
        viewModel.settle()

        assertEquals(1, opened)
    }
}
