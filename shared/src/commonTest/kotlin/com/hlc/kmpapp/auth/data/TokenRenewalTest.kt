package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.ApiRequest
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.signInStateJson
import com.hlc.kmpapp.testing.testSession
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TokenRenewalTest {
    private var issued: String? = null
    private val ping = ApiRequest(HttpMethod.Get, "/ping")

    private fun backend(savedSession: Session? = testSession()) =
        FakeBackend(savedSession) { reply(cookie = issued) }

    private suspend fun FakeBackend.pingIssuing(token: String) {
        issued = "USER_TOKEN=$token; Path=/"
        api.requestIgnoringData(ping)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC6")
    fun firstTokenAndTokenAfterTwoHoursAreAdopted() = runTest {
        val backend = backend()

        backend.pingIssuing("token-2")
        assertEquals("token-2", backend.sessions.session.value?.token)

        backend.now += TWO_HOURS_MS
        backend.pingIssuing("token-3")
        assertEquals("token-3", backend.sessions.session.value?.token)
        assertEquals("token-3", backend.sessionStore.load()?.token)

        backend.pingIssuing("token-3")
        assertEquals("Bearer token-3", backend.requests.last().headers["Authorization"])
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC7")
    fun tokenWithinTwoHoursOfTheLastRenewalIsIgnored() = runTest {
        val backend = backend()
        backend.pingIssuing("token-2")

        backend.now += TWO_HOURS_MS - ONE_MINUTE_MS
        backend.pingIssuing("token-3")

        assertEquals("token-2", backend.sessions.session.value?.token)
        assertEquals("token-2", backend.sessionStore.load()?.token)
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC8")
    fun anonymousTokenDoesNotCreateASession() = runTest {
        val backend = backend(savedSession = null)

        backend.pingIssuing("anonymous")

        assertNull(backend.sessions.session.value)
        assertNull(backend.sessionStore.load())
    }

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC9")
    fun tokenInSignInStateIgnoresTheTwoHourLimit() = runTest {
        val backend = FakeBackend(testSession()) { reply(signInStateJson(token = "from-state"), cookie = issued) }
        backend.pingIssuing("token-2")

        backend.now += ONE_MINUTE_MS
        backend.repository.syncSession()

        assertEquals("from-state", backend.sessions.session.value?.token)
    }

    @Test
    fun tokenIsFoundAmongCookiesJoinedByCommas() = runTest {
        val backend = backend()
        issued = "lang=en; Expires=Wed, 09 Jun 2027 10:18:14 GMT, OLD_USER_TOKEN=no, USER_TOKEN=joined; Path=/"

        backend.api.requestIgnoringData(ping)

        assertEquals("joined", backend.sessions.session.value?.token)
    }

    private companion object {
        const val ONE_MINUTE_MS = 60_000L
        const val TWO_HOURS_MS = 120 * ONE_MINUTE_MS
    }
}
