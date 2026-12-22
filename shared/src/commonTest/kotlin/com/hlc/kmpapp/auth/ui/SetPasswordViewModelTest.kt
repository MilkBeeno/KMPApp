package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.navigation.SessionNavigation
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.register_done_sign_in
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGIN_PATH
import com.hlc.kmpapp.testing.REGISTER_PATH
import com.hlc.kmpapp.testing.RESET_PASSWORD_PATH
import com.hlc.kmpapp.testing.SIGN_IN_STATE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.signInStateJson
import com.hlc.kmpapp.testing.testSession
import com.hlc.kmpapp.ui.UiMessage
import io.ktor.client.engine.mock.respond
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
    private fun ViewModelTracker.create(
        backend: FakeBackend,
        verified: VerifiedContact = VerifiedContact(Contact.Email("a@b.com"), "ticket-1", PasswordSetupPurpose.Register),
    ) = track(
        SetPasswordViewModel(
            backend.repository,
            backend.container.messages,
            backend.container.navigator,
            backend.container.verifiedContact,
            verified,
        ),
    )

    private fun reset(contact: Contact) = VerifiedContact(contact, "ticket-9", PasswordSetupPurpose.Reset)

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
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC4")
    fun resetEndsTheSessionAndLeadsToWelcome() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession()) { reply("""{"flag":true}""") }
        val viewModel = viewModels.create(backend, reset(Contact.Phone("65", "81234567")))
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        assertEquals(SessionChange.PasswordReset, backend.sessions.changes.first())
        assertNull(backend.sessions.session.value)
        assertNull(backend.sessionStore.load())
        assertEquals(listOf(AppRoute.Welcome), SessionNavigation().after(SessionChange.PasswordReset))
        // 期望密文由 openssl 用测试密钥算出
        val expected = """{"account":"81234567","password":"igUM8hTc00lm2YmNzMGqXw==","type":"mobile","ticket":"ticket-9","nation":65}"""
        assertEquals(Json.parseToJsonElement(expected), backend.requestsTo(RESET_PASSWORD_PATH).single().json())
        viewModel.settle()
        assertNull(backend.container.verifiedContact.value, "凭证用完就丢")
    }

    @Test
    fun resetByEmailSendsTheEmailAsTheAccount() = runViewModelTest { viewModels ->
        val backend = FakeBackend { reply("""{"flag":true}""") }
        val viewModel = viewModels.create(backend, reset(Contact.Email("a@b.com")))
        viewModel.onPasswordChange("abcd1234")

        viewModel.submit()

        assertEquals(SessionChange.PasswordReset, backend.sessions.changes.first())
        val body = backend.requestsTo(RESET_PASSWORD_PATH).single().json()
        assertEquals(listOf("\"a@b.com\"", "\"email\"", "0"), listOf("account", "type", "nation").map { body[it].toString() })
    }

    @Test
    fun rejectedResetKeepsThePageAndTheSession() = runViewModelTest { viewModels ->
        val rejections = listOf("""{"code":0,"message":"","data":{"flag":false}}""", """{"code":5,"message":"Ticket expired.","data":null}""")
        for (body in rejections) {
            val backend = FakeBackend(testSession()) { respond(body) }
            val viewModel = viewModels.create(backend, reset(Contact.Email("a@b.com")))
            viewModel.onPasswordChange("abcd1234")

            viewModel.submit()

            backend.container.messages.pending.filterNotNull().first()
            assertEquals("abcd1234", viewModel.state.first { !it.loading }.password)
            assertEquals(testSession(), backend.sessions.session.value)
        }
    }

    @Test
    fun passwordNeverAppearsInToString() {
        assertFalse("abcd1234" in SetPasswordUiState("abcd1234").toString())
    }
}
