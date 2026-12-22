package com.hlc.kmpapp.account.ui

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.domain.PasswordError
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.change_password_failed
import com.hlc.kmpapp.resources.change_password_updated
import com.hlc.kmpapp.testing.CHANGE_PASSWORD_PATH
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGOUT_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.testSession
import com.hlc.kmpapp.ui.UiMessage
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChangePasswordViewModelTest {
    private fun ViewModelTracker.create(backend: FakeBackend) =
        track(ChangePasswordViewModel(backend.container.accountRepository, backend.container.messages))

    private fun ChangePasswordViewModel.fill(current: String = "oldpass12", new: String = "abcd1234", confirm: String = new) {
        onCurrentChange(current)
        onNewChange(new)
        onConfirmChange(confirm)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC1")
    fun saveNeedsAllThreeConditions() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend(testSession()))

        viewModel.fill()
        assertTrue(viewModel.state.value.canSave)

        viewModel.fill(current = "")
        assertFalse(viewModel.state.value.canSave, "旧密码为空")
        viewModel.fill(new = "abcdefgh")
        assertFalse(viewModel.state.value.canSave, "新密码不合规")
        viewModel.fill(confirm = "abcd12345")
        assertFalse(viewModel.state.value.canSave, "两次输入不同")
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC2")
    fun mismatchShowsImmediatelyAndClearsWhenEqual() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend(testSession()))
        viewModel.onNewChange("abcd1234")
        assertFalse(viewModel.state.value.confirmMismatch, "还没输入确认密码时不报错")

        viewModel.onConfirmChange("abcd")
        assertTrue(viewModel.state.value.confirmMismatch)

        viewModel.onConfirmChange("abcd1234")
        assertFalse(viewModel.state.value.confirmMismatch)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC3")
    fun newPasswordErrorAppearsOnBlurAndHidesWhileTyping() = runViewModelTest { viewModels ->
        val viewModel = viewModels.create(FakeBackend(testSession()))
        val cases = mapOf(
            "abcd123" to PasswordError.TooShort,
            "a1".repeat(17).take(33) to PasswordError.TooLong,
            "abcdefgh" to PasswordError.Characters,
            "abcd 1234" to PasswordError.Characters,
            "abcd1234" to null,
        )
        for ((password, error) in cases) {
            viewModel.onNewChange(password)
            assertNull(viewModel.state.value.newPasswordError, "输入时不报错：$password")

            viewModel.onNewFocusLost()

            assertEquals(error, viewModel.state.value.newPasswordError, password)
        }
        viewModel.onNewChange("")
        viewModel.onNewFocusLost()
        assertNull(viewModel.state.value.newPasswordError, "没填不算错")
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC4")
    fun successSaysSoAndEndsTheSession() = runViewModelTest { viewModels ->
        val backend = FakeBackend(testSession()) { reply("""{"flag":true}""") }
        val viewModel = viewModels.create(backend)
        viewModel.fill()

        viewModel.save()

        assertEquals(SessionChange.PasswordChanged, backend.sessions.changes.first())
        assertNull(backend.sessions.session.value)
        assertNull(backend.sessionStore.load())
        val message = assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
        assertEquals(Res.string.change_password_updated, message.value)
        // 与 followme 一样：旧密码放在 NewPassword，新密码放在 OldPassword。期望密文由 openssl 用测试密钥算出
        val expected = """{"NewPassword":"7BBMi2YIN+YwqvJvKd5opg==","OldPassword":"igUM8hTc00lm2YmNzMGqXw=="}"""
        assertEquals(Json.parseToJsonElement(expected), backend.requestsTo(CHANGE_PASSWORD_PATH).single().json())
        // 和退出一样，用原来的 token 通知服务端
        viewModel.settle()
        assertEquals("Bearer token-1", backend.requestsTo(LOGOUT_PATH).single().headers["Authorization"])
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC5")
    fun failureKeepsTheInputAndShowsTheReasonOrTheFallback() = runViewModelTest { viewModels ->
        val withReason = FakeBackend(testSession()) { reply(code = 5, message = "Old password is incorrect.") }
        val first = viewModels.create(withReason).apply { fill() }
        first.save()
        val reason = assertIs<UiMessage.Text>(withReason.container.messages.pending.filterNotNull().first())
        assertEquals("Old password is incorrect.", reason.value)
        assertEquals(ChangePasswordUiState("oldpass12", "abcd1234", "abcd1234"), first.state.first { !it.loading })
        assertEquals(testSession(), withReason.sessions.session.value)

        val failures = listOf<FakeBackend>(
            FakeBackend(testSession()) { error("offline") },
            FakeBackend(testSession()) { reply(code = 5) },
            FakeBackend(testSession()) { reply("""{"flag":false}""") },
        )
        for (backend in failures) {
            val viewModel = viewModels.create(backend).apply { fill() }
            viewModel.save()
            val fallback = assertIs<UiMessage.Resource>(backend.container.messages.pending.filterNotNull().first())
            assertEquals(Res.string.change_password_failed, fallback.value)
            assertEquals(testSession(), backend.sessions.session.value)
        }
    }

    @Test
    fun passwordsNeverAppearInToString() {
        val text = ChangePasswordUiState("oldpass12", "abcd1234", "abcd1234").toString()
        assertFalse("oldpass12" in text || "abcd1234" in text)
    }
}
