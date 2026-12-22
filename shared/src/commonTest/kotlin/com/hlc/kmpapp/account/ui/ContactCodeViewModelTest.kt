package com.hlc.kmpapp.account.ui

import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.VerifyPurpose
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.auth.domain.ContactType
import com.hlc.kmpapp.designsystem.components.KmpCodeSendState
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.BIND_CONTACT_PATH
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.SEND_CODE_PATH
import com.hlc.kmpapp.testing.VERIFY_CODE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.replyRegistration
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.testing.string
import com.hlc.kmpapp.ui.UiMessage
import io.ktor.http.encodedPath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContactCodeViewModelTest {
    private val boundEmail = Contact.Email("a@b.com")
    private val newPhone = Contact.Phone("86", "13800000000")
    private val session = Session("token-1", signedInProfile)

    /** 创建后等进入页面时自动发的那次验证码结束。 */
    private suspend fun ViewModelTracker.create(backend: FakeBackend, step: CodeStep): ContactCodeViewModel {
        val container = backend.container
        val viewModel = track(
            ContactCodeViewModel(
                step, backend.repository, container.accountRepository, container.messages, container.navigator,
                container.contactChange, container.clock,
            ),
        )
        viewModel.state.first { !it.sending }
        return viewModel
    }

    private suspend fun FakeBackend.awaitRoutes(expected: List<AppRoute>) =
        container.navigator.stack.first { stack -> stack.map { it.route } == expected }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC4")
    fun sendsExactlyOneIdentityCodeOnEntry() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) { replyRegistration(it) }

        val viewModel = viewModels.create(backend, CodeStep(boundEmail, VerifyPurpose.VerifyIdentity))

        val request = backend.requestsTo(SEND_CODE_PATH).single()
        assertEquals("a@b.com", request.url.parameters["m"])
        assertEquals("verify", request.json().string("a"))
        assertEquals(KmpCodeSendState.Counting(60), viewModel.state.value.sendState)
        assertEquals(boundEmail, viewModel.state.value.contact)
    }

    @Test
    fun failedSendShowsTheReasonAndAllowsResend() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) { reply(code = 2_010_011, message = "Too frequent, try again in one minute.") }

        val viewModel = viewModels.create(backend, CodeStep(boundEmail, VerifyPurpose.VerifyIdentity))

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Too frequent, try again in one minute.", message.value)
        assertTrue(viewModel.state.value.canResend)

        viewModel.sendCode()
        viewModel.state.first { !it.sending }
        assertEquals(2, backend.requestsTo(SEND_CODE_PATH).size)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC5")
    fun fourthDigitSubmitsOnceAndIdentityLeadsToTheNewContactPage() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) { replyRegistration(it) }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.VerifyIdentity, AppRoute.ContactCode))
        val viewModel = viewModels.create(backend, CodeStep(boundEmail, VerifyPurpose.VerifyIdentity))

        viewModel.onCodeChange("123")
        assertTrue(backend.requestsTo(VERIFY_CODE_PATH).isEmpty())
        viewModel.onCodeChange("1234")

        backend.awaitRoutes(listOf(AppRoute.Account, AppRoute.ContactInput))
        assertEquals(1, backend.requestsTo(VERIFY_CODE_PATH).size)
        assertTrue(backend.requestsTo(BIND_CONTACT_PATH).isEmpty(), "核实本人不绑定任何东西")
    }

    @Test
    fun nothingMoreIsSubmittedWhileOneCheckIsRunning() = runViewModelTest { viewModels ->
        val checking = CompletableDeferred<Unit>()
        val answer = CompletableDeferred<Unit>()
        val backend = FakeBackend(session) {
            if (it.url.encodedPath == VERIFY_CODE_PATH) {
                checking.complete(Unit)
                answer.await()
            }
            replyRegistration(it)
        }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.VerifyIdentity, AppRoute.ContactCode))
        val viewModel = viewModels.create(backend, CodeStep(boundEmail, VerifyPurpose.VerifyIdentity))

        viewModel.onCodeChange("1234")
        checking.await()
        // 校验还没回来：同样的值、另一个 4 位、键盘的完成键，都不再发请求
        viewModel.onCodeChange("1234")
        viewModel.onCodeChange("5678")
        viewModel.submit()
        answer.complete(Unit)

        backend.awaitRoutes(listOf(AppRoute.Account, AppRoute.ContactInput))
        assertEquals(1, backend.requestsTo(VERIFY_CODE_PATH).size)
    }

    @Test
    fun networkErrorKeepsTheCodeAndDoneSubmitsItAgain() = runViewModelTest { viewModels ->
        var online = false
        val backend = FakeBackend(session) {
            if (it.url.encodedPath == VERIFY_CODE_PATH && !online) error("offline") else replyRegistration(it)
        }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.VerifyIdentity, AppRoute.ContactCode))
        val viewModel = viewModels.create(backend, CodeStep(boundEmail, VerifyPurpose.VerifyIdentity))

        viewModel.onCodeChange("1234")
        assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("1234", viewModel.state.first { !it.verifying }.code)

        online = true
        viewModel.submit()

        backend.awaitRoutes(listOf(AppRoute.Account, AppRoute.ContactInput))
    }

    @Test
    fun bindingThatCouldNotConnectIsRetriedWithoutCheckingTheCodeAgain() = runViewModelTest { viewModels ->
        var online = false
        val backend = FakeBackend(session) {
            if (it.url.encodedPath == BIND_CONTACT_PATH && !online) error("offline") else replyRegistration(it)
        }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.ContactInput, AppRoute.ContactCode))
        val viewModel = viewModels.create(backend, CodeStep(newPhone, VerifyPurpose.ChangeContact))

        viewModel.onCodeChange("1234")
        assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        viewModel.state.first { !it.verifying }

        online = true
        viewModel.submit()

        backend.awaitRoutes(listOf(AppRoute.Account))
        assertEquals(1, backend.requestsTo(VERIFY_CODE_PATH).size, "验证码只验一次，凭证留着重用")
        assertEquals(2, backend.requestsTo(BIND_CONTACT_PATH).size)
        assertEquals("13800000000", backend.sessions.session.value?.user?.mobile)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC6")
    fun wrongCodeIsClearedAndTheReasonShown() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) {
            if (it.url.encodedPath == VERIFY_CODE_PATH) reply(code = 2_010_021, message = "Incorrect email code.")
            else replyRegistration(it)
        }
        val routes = listOf(AppRoute.Account, AppRoute.VerifyIdentity, AppRoute.ContactCode)
        backend.container.navigator.resetTo(routes)
        val viewModel = viewModels.create(backend, CodeStep(boundEmail, VerifyPurpose.VerifyIdentity))

        viewModel.onCodeChange("9999")

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Incorrect email code.", message.value)
        assertEquals("", viewModel.state.first { !it.verifying }.code)
        assertEquals(routes, backend.container.navigator.routes)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC4")
    fun verifiedNewContactIsBoundAndShownOnTheAccount() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) { replyRegistration(it) }
        backend.container.contactChange.start(ContactType.Phone, signedInProfile)
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.ContactInput, AppRoute.ContactCode))
        val viewModel = viewModels.create(backend, CodeStep(newPhone, VerifyPurpose.ChangeContact))
        assertEquals("update", backend.requestsTo(SEND_CODE_PATH).single().json().string("a"))

        viewModel.onCodeChange("1234")

        backend.awaitRoutes(listOf(AppRoute.Account))
        val expected = """{"account":"13800000000","type":"Mobile","nation":"86","ticket":"ticket-1"}"""
        assertEquals(Json.parseToJsonElement(expected), backend.requestsTo(BIND_CONTACT_PATH).single().json())
        val user = backend.sessions.session.value?.user
        assertEquals(signedInProfile.copy(mobile = "13800000000", dialCode = "86"), user)
        assertEquals(user, backend.sessionStore.load()?.user)
        assertNull(backend.container.contactChange.plan, "换绑结束后不留进度")
    }

    @Test
    fun boundEmailUsesTheEmailTypeAndZeroDialCode() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) { replyRegistration(it) }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.ContactInput, AppRoute.ContactCode))
        val viewModel = viewModels.create(backend, CodeStep(Contact.Email("new@b.com"), VerifyPurpose.BindContact))
        assertEquals("tobind", backend.requestsTo(SEND_CODE_PATH).single().json().string("a"))

        viewModel.onCodeChange("1234")

        backend.awaitRoutes(listOf(AppRoute.Account))
        val expected = """{"account":"new@b.com","type":"Email","nation":"0","ticket":"ticket-1"}"""
        assertEquals(Json.parseToJsonElement(expected), backend.requestsTo(BIND_CONTACT_PATH).single().json())
        assertEquals("new@b.com", backend.sessions.session.value?.user?.email)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC5")
    fun failedBindingKeepsThePageAndTheAccount() = runViewModelTest { viewModels ->
        val backend = FakeBackend(session) {
            if (it.url.encodedPath == BIND_CONTACT_PATH) reply(code = 2_010_031, message = "Phone number already exists.")
            else replyRegistration(it)
        }
        val routes = listOf(AppRoute.Account, AppRoute.ContactInput, AppRoute.ContactCode)
        backend.container.navigator.resetTo(routes)
        val viewModel = viewModels.create(backend, CodeStep(newPhone, VerifyPurpose.ChangeContact))

        viewModel.onCodeChange("1234")

        val message = assertIs<UiMessage.Text>(backend.container.messages.pending.filterNotNull().first())
        assertEquals("Phone number already exists.", message.value)
        viewModel.state.first { !it.verifying }
        assertEquals(routes, backend.container.navigator.routes)
        assertEquals(signedInProfile, backend.sessions.session.value?.user)
    }
}
