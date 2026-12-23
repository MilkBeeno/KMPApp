package com.hlc.kmpapp.account.ui

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.auth.domain.DeletionDate
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.navigation.SessionNavigation
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.testSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountDeletionTest {
    @Test
    @Verifies("REQ-APP-ACCOUNT-DELETE/AC2")
    fun submittedDeletionClearsTheSessionAndLeadsToTheDonePage() = runTest {
        val backend = FakeBackend(testSession())

        backend.container.accountRepository.deletionSubmitted()

        assertEquals(SessionChange.AccountDeleted, backend.sessions.changes.first())
        assertNull(backend.sessions.session.value)
        assertNull(backend.sessionStore.load())
        assertEquals(listOf(AppRoute.DeletionDone), SessionNavigation().after(SessionChange.AccountDeleted))
        assertTrue(backend.requests.isEmpty(), "账号在宽限期内还在，不通知服务端退出")
        // 2026-12-22 10:00 UTC 提交
        assertEquals("06 Jan 2027", DeletionDate.format(1_797_933_600_000L, utcOffsetMillis = 0))
    }

    @Test
    fun donePageIsNotRestoredAfterTheProcessWasKilled() {
        assertNull(SessionNavigation().restore(listOf("DeletionDone"), isSignedIn = false))
        assertEquals(
            listOf(AppRoute.Account, AppRoute.DeleteAccount),
            SessionNavigation().restore(listOf("Account", "DeleteAccount"), isSignedIn = true),
        )
    }
}
