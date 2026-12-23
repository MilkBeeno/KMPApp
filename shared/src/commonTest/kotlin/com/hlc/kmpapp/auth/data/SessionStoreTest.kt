package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.testing.InMemoryKeyValueStore
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.testSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionStoreTest {
    private val storage = InMemoryKeyValueStore()

    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC1")
    fun sessionSurvivesRestart() = runTest {
        SessionManager(SessionStore(storage)).establish(testSession(), SessionChange.SignedIn)

        val afterRestart = SessionManager(SessionStore(storage))

        assertEquals(testSession(), afterRestart.session.value)
        assertEquals("token-1", afterRestart.snapshot().token)
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-LOGOUT/AC5")
    fun signedOutStateSurvivesRestart() = runTest {
        SessionManager(SessionStore(storage)).run {
            establish(testSession(), SessionChange.SignedIn)
            end(SessionChange.SignedOut)
        }

        assertNull(SessionManager(SessionStore(storage)).session.value)
    }

    @Test
    fun unreadableContentMeansSignedOut() {
        storage.set("session", "{broken")
        assertNull(SessionStore(storage).load())
        assertNull(storage.get("session"))
    }

    @Test
    fun tokenNeverAppearsInToString() {
        assertEquals("Session(userId=7)", testSession().toString())
    }
}
