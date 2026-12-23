package com.hlc.kmpapp.core.network

import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.formText
import com.hlc.kmpapp.testing.reply
import com.hlc.kmpapp.testing.testSession
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiClientTest {
    private val request = ApiRequest(HttpMethod.Get, "/ping", query = mapOf("m" to "a+b@c.com"))

    @Test
    fun signedInRequestCarriesSessionAndClientHeaders() = runTest {
        val backend = FakeBackend(testSession()) { reply("\"ok\"") }

        assertEquals(ApiResult.Success("ok"), backend.api.request(request, String.serializer()))

        val sent = backend.requests.single()
        assertEquals("a+b@c.com", sent.url.parameters["m"])
        assertEquals("Bearer token-1", sent.headers["Authorization"])
        assertEquals("USER_TOKEN=token-1", sent.headers["Cookie"])
        assertEquals("1.0.0;3;device-1;Pixel 5;14;official", sent.headers["x-app-info"])
        assertEquals("beta", sent.headers["env"])
        assertEquals("SG", sent.headers["serviceArea"])
        assertNull(sent.headers["x-tianyu-ticket"])
    }

    @Test
    fun signedOutRequestHasNoCredentials() = runTest {
        val backend = FakeBackend { reply("\"ok\"") }

        backend.api.request(request, String.serializer())

        assertFalse(backend.requests.single().headers.contains("Authorization"))
        assertFalse(backend.requests.single().headers.contains("Cookie"))
    }

    @Test
    fun webNeverSetsTheCookieHeader() = runTest {
        val backend = FakeBackend(testSession(), canSendCookie = false) { reply("\"ok\"") }

        backend.api.request(request, String.serializer())

        assertTrue(backend.requests.single().headers.contains("Authorization"))
        assertFalse(backend.requests.single().headers.contains("Cookie"))
    }

    @Test
    fun businessFailureKeepsCodeAndReason() = runTest {
        val backend = FakeBackend { reply(code = 2_010_028, message = "Incorrect account or password.") }
        assertEquals(
            ApiResult.Failure(2_010_028, "Incorrect account or password."),
            backend.api.request(request, String.serializer()),
        )
    }

    @Test
    fun blankReasonBecomesNull() = runTest {
        val backend = FakeBackend { reply(code = 5, message = " ") }
        assertEquals(ApiResult.Failure(5, null), backend.api.request(request, String.serializer()))
    }

    @Test
    fun unreadableResponsesAreFailuresWithoutReason() = runTest {
        val bodies = listOf("<html>bad gateway</html>", """{"code":0,"data":null}""", """{"code":0,"data":{"a":1}}""")
        for (body in bodies) {
            val backend = FakeBackend { respond(body, HttpStatusCode.OK) }
            assertEquals(ApiResult.Failure(null, null), backend.api.request(request, String.serializer()), body)
        }
    }

    @Test
    fun missingDataIsFineWhenTheCallerIgnoresIt() = runTest {
        val backend = FakeBackend { reply() }
        assertEquals(ApiResult.Success(Unit), backend.api.requestIgnoringData(request).result)
    }

    @Test
    fun connectionErrorBecomesNetworkError() = runTest {
        val backend = FakeBackend { error("connection refused") }
        assertEquals(ApiResult.NetworkError, backend.api.request(request, String.serializer()))
    }

    @Test
    fun serverErrorIsAFailureEvenWithSuccessCode() = runTest {
        val backend = FakeBackend { reply("\"ok\"", status = HttpStatusCode.InternalServerError) }
        assertEquals(ApiResult.Failure(0, null), backend.api.request(request, String.serializer()))
    }

    @Test
    fun redirectIsNotFollowed() = runTest {
        val backend = FakeBackend(testSession()) {
            respond("", HttpStatusCode.Found, headersOf("Location", "https://elsewhere.test/"))
        }
        assertEquals(ApiResult.Failure(null, null), backend.api.request(request, String.serializer()))
        assertEquals(1, backend.requests.size)
    }

    @Test
    fun cancellingTheCallerIsNotReportedAsNetworkError() = runTest {
        val sent = CompletableDeferred<Unit>()
        val backend = FakeBackend { sent.complete(Unit); awaitCancellation() }
        var result: ApiResult<String>? = null

        val call = launch { result = backend.api.request(request, String.serializer()) }
        sent.await()
        call.cancelAndJoin()

        assertNull(result)
    }

    @Test
    fun fileIsSentAsAFormPartWithItsNameAndType() = runTest {
        val backend = FakeBackend(testSession()) { reply("\"ok\"") }
        val upload = ApiRequest(
            HttpMethod.Post, "/upload", file = FilePart("file", "avatarImg-1.jpg", "image/jpeg", byteArrayOf(1, 2, 3)),
        )

        backend.api.request(upload, String.serializer())

        val sent = backend.requests.single().formText()
        assertTrue(backend.requests.single().body.contentType.toString().startsWith("multipart/form-data; boundary="))
        assertTrue("name=file" in sent || "name=\"file\"" in sent, sent)
        assertTrue("filename=\"avatarImg-1.jpg\"" in sent, sent)
        assertTrue("Content-Type: image/jpeg" in sent, sent)
    }

    @Test
    fun unconfiguredBuildFailsWithoutSendingAnything() = runTest {
        val backend = FakeBackend(configured = false) { reply("\"ok\"") }

        assertEquals(ApiResult.NetworkError, backend.api.request(request, String.serializer()))
        assertEquals(ApiResult.NetworkError, backend.repository.signIn("a@b.com", "abcd1234"))
        assertTrue(backend.requests.isEmpty())
    }
}
