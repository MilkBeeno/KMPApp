package com.hlc.kmpapp.core.network

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.testSession
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.serialization.builtins.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CaptchaInterceptorTest {
    private val request = ApiRequest(HttpMethod.Post, "/code", body = """{"a":"1"}""")
    private val failed = ApiResult.Failure(NEED_CAPTCHA, message = null)

    @Test
    @Verifies("REQ-APP-AUTH-CAPTCHA/AC1", "REQ-APP-AUTH-CAPTCHA/AC2")
    fun completedCaptchaResendsOnceWithTicket() = runTest {
        var prompts = 0
        val backend = FakeBackend(captcha = { prompts++; "ticket-1" }) {
            if (it.headers.contains(TICKET_HEADER)) reply("\"sent\"") else reply(code = NEED_CAPTCHA)
        }

        val result = backend.api.request(request, String.serializer())

        assertEquals(ApiResult.Success("sent"), result)
        assertEquals(1, prompts)
        assertEquals(listOf(null, "ticket-1"), backend.requests.map { it.headers[TICKET_HEADER] })
        backend.requests.forEach {
            assertEquals(HttpMethod.Post, it.method)
            assertEquals("/code", it.url.encodedPath)
            assertEquals(request.body, (it.body as TextContent).text)
        }
    }

    @Test
    @Verifies("REQ-APP-AUTH-CAPTCHA/AC3")
    fun closedCaptchaFailsWithoutResending() = runTest {
        val backend = FakeBackend(captcha = { null }) { reply(code = NEED_CAPTCHA, message = "Captcha ticket required.") }

        assertEquals(failed, backend.api.request(request, String.serializer()))
        assertEquals(1, backend.requests.size)
    }

    @Test
    @Verifies("REQ-APP-AUTH-CAPTCHA/AC4")
    fun secondCaptchaDemandIsNotPromptedAgain() = runTest {
        var prompts = 0
        val backend = FakeBackend(captcha = { prompts++; "ticket-1" }) {
            reply(code = NEED_CAPTCHA, message = "Captcha ticket required.")
        }

        assertEquals(failed, backend.api.request(request, String.serializer()))
        assertEquals(1, prompts)
        assertEquals(2, backend.requests.size)
    }

    @Test
    fun closingOneCaptchaAlsoClosesTheQueuedOnes() = runTest {
        var prompts = 0
        val gate = CaptchaGate { prompts++; yield(); null }

        val tickets = List(3) { async { gate.requestTicket() } }.awaitAll()

        assertEquals(listOf(null, null, null), tickets)
        assertEquals(1, prompts)
    }

    @Test
    fun requestIsNotResentAfterTheSessionEnded() = runTest {
        lateinit var backend: FakeBackend
        backend = FakeBackend(
            savedSession = testSession(),
            captcha = { backend.sessions.end(SessionChange.SignedOut); "ticket-1" },
        ) { reply(code = NEED_CAPTCHA) }

        assertEquals(failed, backend.api.request(request, String.serializer()))
        assertEquals(1, backend.requests.size)
        assertNull(backend.sessions.session.value)
    }

    private companion object {
        const val NEED_CAPTCHA = 2_000_024
        const val TICKET_HEADER = "x-tianyu-ticket"
    }
}
