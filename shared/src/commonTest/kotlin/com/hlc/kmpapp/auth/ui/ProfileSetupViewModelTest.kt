package com.hlc.kmpapp.auth.ui

import com.hlc.kmpapp.auth.data.Session
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.NICKNAME_PATH
import com.hlc.kmpapp.testing.SIGN_IN_STATE_PATH
import com.hlc.kmpapp.testing.UPDATE_PROFILE_PATH
import com.hlc.kmpapp.testing.UPLOAD_AVATAR_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.ViewModelTracker
import com.hlc.kmpapp.testing.formText
import com.hlc.kmpapp.testing.json
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.runViewModelTest
import com.hlc.kmpapp.testing.settle
import com.hlc.kmpapp.testing.signInStateJson
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.ui.UiMessage
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.encodedPath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileSetupViewModelTest {
    private val avatar = byteArrayOf(1, 2, 3)
    private var generated = 0

    /** 默认全部成功；[override] 返回非空时用它的结果。 */
    private fun backend(
        override: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData? = { null },
    ): FakeBackend {
        val backend = FakeBackend(Session("token-1", signedInProfile)) { request ->
            override(request) ?: when (request.url.encodedPath) {
                SIGN_IN_STATE_PATH -> reply(signInStateJson())
                NICKNAME_PATH -> reply("\"generated_${++generated}\"")
                // 与 Beta 后端一致：字段首字母大写，还带着存储服务的原始结果
                UPLOAD_AVATAR_PATH -> reply(
                    """{"Result":{"ETag":"E","Url":"https://img.test/uploaded.jpg"},"Url":"https://img.test/uploaded.jpg"}""",
                )
                else -> reply()
            }
        }
        backend.container.navigator.resetTo(listOf(AppRoute.Account, AppRoute.ProfileSetup))
        return backend
    }

    /** 创建后等进入页面时的那次登录状态请求结束。 */
    private suspend fun ViewModelTracker.create(backend: FakeBackend): ProfileSetupViewModel {
        val viewModel = track(
            ProfileSetupViewModel(
                backend.sessions.session,
                backend.repository,
                backend.container.profileRepository,
                backend.container.messages,
                backend.container.navigator,
            ),
        )
        viewModel.settle()
        return viewModel
    }

    private suspend fun FakeBackend.message() = container.messages.pending.filterNotNull().first()

    private suspend fun FakeBackend.awaitRoutes(expected: List<AppRoute>) =
        container.navigator.stack.first { stack -> stack.map { it.route } == expected }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC1")
    fun startsWithTheNameAndAvatarOfTheSession() = runViewModelTest { viewModels ->
        val backend = backend()

        val state = viewModels.create(backend).state.value

        assertEquals("new", state.nickname)
        assertEquals("https://img.test/a.png", state.avatarUrl)
        assertFalse(state.canContinue)
        assertEquals(1, backend.requestsTo(SIGN_IN_STATE_PATH).size)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC2")
    fun refreshReplacesTheNameWithTheLatestGeneratedOne() = runViewModelTest { viewModels ->
        val backend = backend()
        val viewModel = viewModels.create(backend)

        viewModel.refreshNickname()
        viewModel.state.first { it.nickname == "generated_1" && !it.refreshing }
        viewModel.refreshNickname()

        assertTrue(viewModel.state.first { it.nickname == "generated_2" }.canContinue)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC5")
    fun renamingKeepsTheAvatarAndUpdatesTheSession() = runViewModelTest { viewModels ->
        val backend = backend()
        val viewModel = viewModels.create(backend)
        viewModel.onNicknameChange("trader_01")

        viewModel.submit()
        backend.awaitRoutes(listOf(AppRoute.Account))

        assertTrue(backend.requestsTo(UPLOAD_AVATAR_PATH).isEmpty())
        val expected = """{"avatarUrl":"https://img.test/a.png","nickName":"trader_01","introduction":"","coverUrl":""}"""
        assertEquals(Json.parseToJsonElement(expected), backend.requestsTo(UPDATE_PROFILE_PATH).single().json())
        assertEquals(signedInProfile.copy(nickname = "trader_01"), backend.sessions.session.value?.user)
        assertEquals("trader_01", backend.sessionStore.load()?.user?.nickname)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC6")
    fun newAvatarIsUploadedBeforeTheProfileIsUpdated() = runViewModelTest { viewModels ->
        val backend = backend()
        val viewModel = viewModels.create(backend)
        viewModel.onAvatarPicked(avatar)

        viewModel.submit()
        backend.awaitRoutes(listOf(AppRoute.Account))

        val sent = backend.requests.map { it.url.encodedPath }.filter { it != SIGN_IN_STATE_PATH }
        assertEquals(listOf(UPLOAD_AVATAR_PATH, UPDATE_PROFILE_PATH), sent)
        val form = backend.requestsTo(UPLOAD_AVATAR_PATH).single().formText()
        assertTrue("name=file;" in form || "name=\"file\"" in form, form)
        assertTrue("filename=\"avatarImg-1700000000000.jpg\"" in form, form)
        assertTrue("Content-Type: image/jpeg" in form, form)
        val update = backend.requestsTo(UPDATE_PROFILE_PATH).single().json()
        assertEquals("\"https://img.test/uploaded.jpg\"", update["avatarUrl"].toString())
        assertEquals("\"new\"", update["nickName"].toString())
        assertEquals("https://img.test/uploaded.jpg", backend.sessions.session.value?.user?.avatar)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC7")
    fun failedUploadSendsNoUpdateAndKeepsTheInput() = runViewModelTest { viewModels ->
        val backend = backend { if (it.url.encodedPath == UPLOAD_AVATAR_PATH) reply(code = 1, message = "Too large.") else null }
        val viewModel = viewModels.create(backend)
        viewModel.onNicknameChange("trader_01")
        viewModel.onAvatarPicked(avatar)

        viewModel.submit()

        assertEquals("Too large.", assertIs<UiMessage.Text>(backend.message()).value)
        val state = viewModel.state.first { !it.saving }
        assertEquals("trader_01", state.nickname)
        assertContentEquals(avatar, state.pickedAvatar)
        assertTrue(backend.requestsTo(UPDATE_PROFILE_PATH).isEmpty())
        assertEquals(listOf(AppRoute.Account, AppRoute.ProfileSetup), backend.container.navigator.routes)
        assertEquals(signedInProfile, backend.sessions.session.value?.user)
    }

    @Test
    fun failedUpdateKeepsThePageAndTheSession() = runViewModelTest { viewModels ->
        val backend = backend { if (it.url.encodedPath == UPDATE_PROFILE_PATH) error("offline") else null }
        val viewModel = viewModels.create(backend)
        viewModel.onNicknameChange("trader_01")

        viewModel.submit()

        assertIs<UiMessage.Resource>(backend.message())
        assertTrue(viewModel.state.first { !it.saving }.canContinue)
        assertEquals(signedInProfile, backend.sessions.session.value?.user)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC8")
    fun skipSubmitsNothingAndShowsTheAccount() = runViewModelTest { viewModels ->
        val backend = backend()
        val viewModel = viewModels.create(backend)
        viewModel.onNicknameChange("trader_01")
        viewModel.onAvatarPicked(avatar)

        viewModel.skip()

        assertEquals(listOf(AppRoute.Account), backend.container.navigator.routes)
        viewModel.settle()
        assertEquals(listOf(SIGN_IN_STATE_PATH), backend.requests.map { it.url.encodedPath })
        assertEquals(signedInProfile, backend.sessions.session.value?.user)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC9")
    fun continueNeedsAValidChange() = runViewModelTest { viewModels ->
        val unchanged = viewModels.create(backend())
        assertFalse(unchanged.state.value.canContinue)

        val renamed = viewModels.create(backend()).apply { onNicknameChange("trader_01") }
        assertTrue(renamed.state.value.canContinue)
        renamed.onNicknameChange("new")
        assertFalse(renamed.state.value.canContinue, "改回原名等于没改")

        val refreshed = viewModels.create(backend()).apply { refreshNickname() }
        assertTrue(refreshed.state.first { !it.refreshing && it.nickname != "new" }.canContinue)

        val withAvatar = viewModels.create(backend()).apply { onAvatarPicked(avatar) }
        assertTrue(withAvatar.state.value.canContinue)
        withAvatar.onNicknameChange("ab")
        assertFalse(withAvatar.state.value.canContinue, "用户名不合规时选了头像也不能继续")
        withAvatar.onNicknameChange("bad name!")
        assertFalse(withAvatar.state.value.canContinue)
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC10")
    fun failedRequestsKeepTheContentAndSayWhy() = runViewModelTest { viewModels ->
        val offline = backend { if (it.url.encodedPath == SIGN_IN_STATE_PATH) reply(code = 500, message = "Busy.") else null }
        val first = viewModels.create(offline)
        assertEquals("Busy.", assertIs<UiMessage.Text>(offline.message()).value)
        assertEquals("new", first.state.value.nickname)

        val noName = backend { if (it.url.encodedPath == NICKNAME_PATH) reply(code = 500, message = "No name.") else null }
        val second = viewModels.create(noName)
        assertNull(noName.container.messages.pending.value)
        second.refreshNickname()

        assertEquals("No name.", assertIs<UiMessage.Text>(noName.message()).value)
        assertEquals("new", second.state.first { !it.refreshing }.nickname)
    }

    @Test
    fun latestSignInStateFillsTheNameUnlessTheUserAlreadyTyped() = runViewModelTest { viewModels ->
        val backend = backend { if (it.url.encodedPath == SIGN_IN_STATE_PATH) reply(signInStateJson(nickname = "server")) else null }

        val viewModel = viewModels.create(backend)

        assertEquals("server", viewModel.state.value.nickname)
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun lateSignInStateDoesNotOverwriteWhatTheUserTyped() = runViewModelTest { viewModels ->
        val answer = CompletableDeferred<Unit>()
        val backend = backend {
            if (it.url.encodedPath == SIGN_IN_STATE_PATH) {
                answer.await()
                reply(signInStateJson(nickname = "server"))
            } else {
                null
            }
        }
        val viewModel = viewModels.track(
            ProfileSetupViewModel(
                backend.sessions.session,
                backend.repository,
                backend.container.profileRepository,
                backend.container.messages,
                backend.container.navigator,
            ),
        )
        viewModel.onNicknameChange("typed_name")

        answer.complete(Unit)
        viewModel.settle()

        assertEquals("typed_name", viewModel.state.value.nickname)
        assertTrue(viewModel.state.value.canContinue)
    }
}
