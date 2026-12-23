package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.LOGIN_PATH
import com.hlc.kmpapp.testing.SIGN_IN_STATE_PATH
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.signInStateJson
import com.hlc.kmpapp.testing.signedInProfile
import com.hlc.kmpapp.testing.testSession
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionManagerTest {
    private val ping = ApiRequest(HttpMethod.Get, "/ping")

    @Test
    fun loginBuildsTheSessionFromSignInState() = runTest {
        val backend = FakeBackend {
            when (it.url.encodedPath) {
                LOGIN_PATH -> reply("""{"user":{"id":7}}""", cookie = "USER_TOKEN=fresh; Path=/; HttpOnly")
                else -> reply(signInStateJson())
            }
        }

        assertEquals(ApiResult.Success(Unit), backend.repository.signIn("a@b.com", "abcd1234"))

        assertEquals("Bearer fresh", backend.requests[1].headers["Authorization"])
        assertEquals(Session("fresh", signedInProfile), backend.sessions.session.value)
        // 期望密文由 openssl 用测试密钥算出
        val expected = """{"account":"a@b.com","password":"igUM8hTc00lm2YmNzMGqXw==","platform":"android","nation":0,"remember":true}"""
        val body = (backend.requests[0].body as TextContent).text
        assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(body))
        assertEquals(listOf(SessionChange.SignedIn), changesOf(backend))
    }

    @Test
    fun loginFallsBackToTheTokenInTheBody() = runTest {
        val backend = FakeBackend(canSendCookie = false) {
            if (it.url.encodedPath == LOGIN_PATH) reply("""{"user":{"id":7,"token":"body-token"}}""")
            else reply(signInStateJson())
        }

        backend.repository.signIn("a@b.com", "abcd1234")

        assertEquals("body-token", backend.sessions.session.value?.token)
    }

    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC8")
    fun loginWithoutSignInStateLeavesNoSession() = runTest {
        val backend = FakeBackend {
            if (it.url.encodedPath == LOGIN_PATH) reply("""{"user":{"id":7}}""", cookie = "USER_TOKEN=fresh")
            else reply(code = 500, message = "busy")
        }

        assertEquals(ApiResult.Failure(500, "busy"), backend.repository.signIn("a@b.com", "abcd1234"))
        assertNull(backend.sessions.session.value)
        assertNull(backend.sessionStore.load())
    }

    @Test
    fun loginIsRejectedWhenSignInStateSaysSignedOut() = runTest {
        val backend = FakeBackend {
            if (it.url.encodedPath == LOGIN_PATH) reply("""{"user":{"id":7}}""", cookie = "USER_TOKEN=fresh")
            else reply(signInStateJson(isLogin = false))
        }

        assertEquals(ApiResult.Failure(null, null), backend.repository.signIn("a@b.com", "abcd1234"))
        assertNull(backend.sessions.session.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC2")
    fun coldStartRefreshesTheProfileOnce() = runTest {
        val backend = FakeBackend(testSession(nickname = "old")) { reply(signInStateJson(nickname = "new")) }

        backend.repository.syncSession()

        assertEquals(listOf(SIGN_IN_STATE_PATH), backend.requests.map { it.url.encodedPath })
        assertEquals(signedInProfile, backend.sessions.session.value?.user)
        assertEquals(signedInProfile, backend.sessionStore.load()?.user)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC3")
    fun coldStartKeepsTheSessionWhenOffline() = runTest {
        val backend = FakeBackend(testSession()) { error("offline") }

        backend.repository.syncSession()

        assertEquals(testSession(), backend.sessions.session.value)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC4")
    fun everyFormOfExpiryEndsTheSession() = runTest {
        val expiries = listOf(
            FakeBackend(testSession()) { reply(status = HttpStatusCode.Unauthorized) },
            FakeBackend(testSession()) { reply(code = 2_010_013, message = "Token is invalid.") },
            FakeBackend(testSession()) { reply(signInStateJson(isLogin = false)) },
        )
        for (backend in expiries) {
            backend.repository.syncSession()

            assertNull(backend.sessions.session.value)
            assertNull(backend.sessionStore.load())
            assertEquals(listOf(SessionChange.Expired), changesOf(backend))
        }
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC5")
    fun concurrentExpiriesAreReportedOnce() = runTest {
        val allSent = CompletableDeferred<Unit>()
        lateinit var backend: FakeBackend
        backend = FakeBackend(testSession()) {
            if (backend.requests.size == 5) allSent.complete(Unit)
            allSent.await()
            reply(status = HttpStatusCode.Unauthorized)
        }

        List(5) { async { backend.api.request(ping, String.serializer()) } }.awaitAll()

        assertEquals(5, backend.requests.size)
        assertEquals(listOf(SessionChange.Expired), changesOf(backend))
    }

    @Test
    fun lateExpiryOfAnOldSessionDoesNotEndTheNewOne() = runTest {
        lateinit var backend: FakeBackend
        backend = FakeBackend(testSession("old")) {
            backend.sessions.establish(testSession("new"), SessionChange.SignedIn)
            reply(status = HttpStatusCode.Unauthorized)
        }

        backend.api.request(ping, String.serializer())

        assertEquals("new", backend.sessions.session.value?.token)
    }

    @Test
    fun lateRepliesOfAnOldSessionDoNotChangeTheNewOne() = runTest {
        lateinit var backend: FakeBackend
        backend = FakeBackend(testSession("old")) {
            backend.sessions.establish(testSession("new"), SessionChange.SignedIn)
            reply(signInStateJson(token = "stale", nickname = "stale"), cookie = "USER_TOKEN=stale")
        }

        backend.repository.syncSession()

        assertEquals(testSession("new"), backend.sessions.session.value)
    }

    @Test
    fun replyToARequestWithItsOwnTokenDoesNotTouchTheSession() = runTest {
        val replies = mutableListOf(HttpStatusCode.Unauthorized, HttpStatusCode.OK)
        val backend = FakeBackend(testSession()) { reply(status = replies.removeAt(0), cookie = "USER_TOKEN=other") }

        repeat(2) { backend.api.requestIgnoringData(ApiRequest(HttpMethod.Post, "/logout", tokenOverride = "old")) }

        assertEquals("Bearer old", backend.requests.last().headers["Authorization"])
        assertEquals(testSession(), backend.sessions.session.value)
    }

    @Test
    fun loginWithoutNetworkForSignInStateLeavesNoSession() = runTest {
        val backend = FakeBackend {
            if (it.url.encodedPath == LOGIN_PATH) reply("""{"user":{"id":7}}""", cookie = "USER_TOKEN=fresh")
            else error("offline")
        }

        assertEquals(ApiResult.NetworkError, backend.repository.signIn("a@b.com", "abcd1234"))
        assertNull(backend.sessions.session.value)
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-REUSE/AC3")
    fun incompleteSignInStateKeepsTheSession() = runTest {
        for (data in listOf("""{"id":7}""", """{"isLogin":true}""")) {
            val backend = FakeBackend(testSession()) { reply(data) }
            backend.repository.syncSession()
            assertEquals(testSession(), backend.sessions.session.value, data)
        }
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-REUSE/AC3")
    fun numericDialCodeIsAccepted() = runTest {
        val backend = FakeBackend(testSession()) { reply("""{"id":7,"isLogin":true,"nation":65}""") }
        backend.repository.syncSession()
        assertEquals("65", backend.sessions.session.value?.user?.dialCode)
    }

    /** 目前为止已发出的变更。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.changesOf(backend: FakeBackend): List<SessionChange> {
        val seen = mutableListOf<SessionChange>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { backend.sessions.changes.toList(seen) }
        return seen
    }
}
