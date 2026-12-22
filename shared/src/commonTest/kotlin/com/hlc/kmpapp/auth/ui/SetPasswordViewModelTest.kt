package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.register_done_sign_in
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGIN_PATH
import com.hlc.kmpapp.testing.REGISTER_PATH
import com.hlc.kmpapp.testing.SIGN_IN_STATE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.signInStateJson
import com.hlc.kmpapp.ui.UiMessage
import io.ktor.http.encodedPath
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SetPasswordViewModelTest {
    private fun ViewModelTracker.create(backend: FakeBackend) = track(
        SetPasswordViewModel(
            backend.repository,
            backend.container.messages,
            backend.container.navigator,
            backend.container.pendingRegistration,
            PendingRegistration("a@b.com", "ticket-1"),
        ),
    )

    @Test
    fun rulesFollowTheInput() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend())

        viewModel.onPasswordChange("abc123")
        assertFalse(viewModel.state.value.lengthValid)
        assertTrue(viewModel.state.value.charactersValid)
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onPasswordChange("abcdefgh")
        assertTrue(viewModel.state.value.lengthValid)
        assertFalse(viewModel.state.value.canSubmit, "长度够但只有一类字符")

        viewModel.onPasswordChange("abcd1234")
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC3")
    fun registrationSavesTheSessionAndReportsRegistered() = runViewModelTest { viewModels ->
        val backend = FakeBackend { replyRegistration(it) }
        val viewModel = viewModels.create(backend)
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        assertEquals(SessionChange.Registered, backend.sessions.changes.first())
        assertEquals("fresh", backend.sessionStore.load()?.token)
        // 期望密文由 openssl 用测试密钥算出
        val expected = """{"email":"a@b.com","password":"igUM8hTc00lm2YmNzMGqXw==","ticket":"ticket-1","platform":"android",""" +
            """"source":"3","nickName":""}"""
        assertEquals(Json.parseToJsonElement(expected), backend.requestsTo(REGISTER_PATH).single().json())
        assertEquals("Bearer fresh", backend.requestsTo(SIGN_IN_STATE_PATH).single().headers["Authorization"])
        assertTrue(backend.requestsTo(LOGIN_PATH).isEmpty())
    }

    @Test
    fun withoutATokenFromRegistrationItSignsInWithTheNewPassword() = runViewModelTest { viewModels ->
        val backend = FakeBackend(canSendCookie = false) {
            when (it.url.encodedPath) {
                REGISTER_PATH -> reply()
                LOGIN_PATH -> reply("""{"user":{"id":7,"token":"from-login"}}""")
                else -> reply(signInStateJson())
            }
        }
        val viewModel = viewModels.create(backend)
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        assertEquals(SessionChange.Registered, backend.sessions.changes.first())
        assertEquals("from-login", backend.sessions.session.value?.token)
        assertEquals(backend.requestsTo(REGISTER_PATH).single().json()["password"], backend.requestsTo(LOGIN_PATH).single().json()["password"])
    }

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC5")
    fun failureStaysOnThePageAndShowsTheReason() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply(code = 23_003, message = "Email already exists.") }
        val viewModel = viewModels.create(backend)
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Email already exists.", message.value)
        val state = viewModel.state.first { !it.loading }
        assertEquals("abcd1234", state.password)
        assertNull(backend.sessions.session.value)
    }

    @Test
    fun registeredButNotSignedInSendsTheUserToSignIn() = runViewModelTest { viewModels ->
        val backend = FakeBackend {
            if (it.url.encodedPath == REGISTER_PATH) reply(cookie = "USER_TOKEN=fresh") else error("offline")
        }
        val viewModel = viewModels.create(backend)
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        // 账号已经建好，再点一次只会报邮箱已存在，所以直接带去登录
        val message = assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        assertEquals(Res.string.register_done_sign_in, message.value)
        backend.container.navigator.stack.first { it.last().route == AppRoute.EmailLogin }
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), backend.container.navigator.routes)
        assertNull(backend.sessions.session.value)
        assertEquals(1, backend.requestsTo(REGISTER_PATH).size)
    }

    @Test
    fun passwordNeverAppearsInToString() {
        assertFalse("abcd1234" in SetPasswordUiState("abcd1234").toString())
    }
}
