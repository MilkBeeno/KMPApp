package com.hlc.kmpapp.account.ui

import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.auth.data.UserProfile
import com.hlc.kmpapp.auth.data.VerifyPurpose
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.auth.domain.ContactType
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_request_failed
import com.hlc.kmpapp.testing.EXISTS_PATH
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.REGION_PATH
import com.hlc.kmpapp.testing.SEND_CODE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.signedInProfile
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

class ContactInputViewModelTest {
    private val emailOnly = UserProfile(id = 7, email = "a@b.com")

    private fun backend(user: UserProfile = signedInProfile, exists: String = """{"flag":false}""") =
        FakeBackend(Session("token-1", user)) {
            when (it.url.encodedPath) {
                EXISTS_PATH -> reply(exists)
                REGION_PATH -> reply("""{"nation":"44"}""")
                else -> reply()
            }
        }.also { it.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.ContactInput)) }

    /** 按账号现有的联系方式开始一次换绑，再创建页面。 */
    private suspend fun ViewModelTracker.create(backend: FakeBackend, type: ContactType): ContactInputViewModel {
        val user = backend.sessions.session.value!!.user
        backend.container.contactChange.start(type, user)
        val viewModel = track(
            ContactInputViewModel(
                type,
                ContactChangeFlow.boundDialCode(user),
                backend.repository,
                backend.container.messages,
                backend.container.navigator,
                backend.container.contactChange,
            ),
        )
        viewModel.settle()
        return viewModel
    }

    private suspend fun ContactInputViewModel.nextAndAwait(): ContactInputUiState {
        next()
        return state.first { !it.checking }
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC1")
    fun invalidInputCannotContinue() = runViewModelTest { viewModels ->
        val email = viewModels.create(backend(), ContactType.Email)
        assertFalse(email.state.value.canContinue)
        email.onEmailChange("has@at")
        assertFalse(email.state.value.canContinue, "只含 @ 不够，要符合统一的邮箱规则")
        email.onEmailChange("new@b.com")
        assertTrue(email.state.value.canContinue)

        val phone = viewModels.create(backend(), ContactType.Phone)
        assertFalse(phone.state.value.canContinue)
        phone.onPhoneChange("+86 138-0000-0000")
        assertEquals("8613800000000", phone.state.value.phone)
        assertTrue(phone.state.value.canContinue)
        phone.onDialCodeChange("")
        assertFalse(phone.state.value.canContinue)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC2")
    fun usedContactStaysOnThePageWithoutSendingACode() = runViewModelTest { viewModels ->
        val backend = backend(exists = """{"flag":true}""")
        val viewModel = viewModels.create(backend, ContactType.Email)
        viewModel.onEmailChange("used@b.com")

        val state = viewModel.nextAndAwait()

        assertTrue(state.exists, "页面据此显示「The account already exists, please re-enter!」")
        assertEquals(listOf(AppRoute.Account, AppRoute.ContactInput), backend.container.navigator.routes)
        assertTrue(backend.requestsTo(SEND_CODE_PATH).isEmpty())
        assertNull(backend.container.messages.pending.value, "只有这一条提示，不再叠一条请求失败")

        viewModel.onEmailChange("other@b.com")
        assertFalse(viewModel.state.value.exists, "改了输入就收起错误")
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC3")
    fun unusedContactOpensTheCodePageWithThePurposeForAddingOrChanging() = runViewModelTest { viewModels ->
        // 账号只有邮箱：加手机是新增，换邮箱是更换
        val adding = backend(emailOnly)
        val addPhone = viewModels.create(adding, ContactType.Phone)
        addPhone.onPhoneChange("13800000000")
        addPhone.onDialCodeChange("86")
        addPhone.next()
        adding.container.navigator.stack.first { it.last().route == AppRoute.ContactCode }

        val added = adding.container.contactChange.codeStep
        assertEquals(Contact.Phone("86", "13800000000"), added?.contact)
        assertEquals(VerifyPurpose.BindContact, added?.purpose)
        assertEquals(
            Json.parseToJsonElement("""{"mobile":"13800000000","nation":"86"}"""),
            adding.requestsTo(EXISTS_PATH).single().json(),
        )

        val changing = backend(emailOnly)
        val changeEmail = viewModels.create(changing, ContactType.Email)
        changeEmail.onEmailChange("new@b.com")
        changeEmail.next()
        changing.container.navigator.stack.first { it.last().route == AppRoute.ContactCode }

        assertEquals(VerifyPurpose.ChangeContact, changing.container.contactChange.codeStep?.purpose)
        assertEquals(Json.parseToJsonElement("""{"email":"new@b.com"}"""), changing.requestsTo(EXISTS_PATH).single().json())
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC6")
    fun failedCheckSaysRequestFailedAndSendsNoCode() = runViewModelTest { viewModels ->
        val backend = FakeBackend(Session("token-1", signedInProfile)) { error("offline") }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.ContactInput))
        val viewModel = viewModels.create(backend, ContactType.Email)
        viewModel.onEmailChange("new@b.com")

        val state = viewModel.nextAndAwait()

        val message = assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        assertEquals(Res.string.common_request_failed, message.value)
        assertFalse(state.exists, "不能同时说账号已存在")
        assertEquals(listOf(AppRoute.Account, AppRoute.ContactInput), backend.container.navigator.routes)
        assertTrue(backend.requestsTo(SEND_CODE_PATH).isEmpty())
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-BIND-CONTACT/AC7")
    fun dialCodeIsTheAccountsOwnOrTheSignInDefault() = runViewModelTest { viewModels ->
        val withPhone = backend()
        assertEquals("65", viewModels.create(withPhone, ContactType.Phone).state.value.dialCode)
        assertTrue(withPhone.requestsTo(REGION_PATH).isEmpty())

        val remembered = backend(emailOnly).apply { preferences.set("lastLoginDialCode", "86") }
        assertEquals("86", viewModels.create(remembered, ContactType.Phone).state.value.dialCode)

        assertEquals("44", viewModels.create(backend(emailOnly), ContactType.Phone).state.value.dialCode)

        // 会话里的区号可能带加号；没绑手机时即使有区号也不算
        val plus = backend(signedInProfile.copy(dialCode = "+86"))
        assertEquals("86", viewModels.create(plus, ContactType.Phone).state.value.dialCode)
        assertNull(ContactChangeFlow.boundDialCode(UserProfile(id = 7, dialCode = "65")))
    }
}
