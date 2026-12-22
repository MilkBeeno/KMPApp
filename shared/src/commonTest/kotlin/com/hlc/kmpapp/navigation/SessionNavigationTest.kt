package com.hlc.kmpapp.navigation

import com.hlc.kmpapp.auth.data.SessionChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionNavigationTest {
    private val gated = SessionNavigation(requiresSignIn = true)
    private val open = SessionNavigation(requiresSignIn = false)

    @Test
    fun startDependsOnTheSessionAndTheGate() {
        assertEquals(listOf(AppRoute.Home), gated.start(isSignedIn = true))
        assertEquals(listOf(AppRoute.Welcome), gated.start(isSignedIn = false))
        assertEquals(listOf(AppRoute.Home), open.start(isSignedIn = false))
    }

    @Test
    fun endingTheSessionLeadsToWelcome() {
        for (change in listOf(SessionChange.SignedOut, SessionChange.Expired)) {
            assertEquals(listOf(AppRoute.Welcome), gated.after(change))
            assertEquals(listOf(AppRoute.Home, AppRoute.Welcome), open.after(change))
        }
        assertEquals(listOf(AppRoute.Home), gated.after(SessionChange.SignedIn))
    }

    @Test
    fun restoredStackMustMatchTheSession() {
        val account = listOf("Home", "Account")
        assertEquals(listOf(AppRoute.Home, AppRoute.Account), gated.restore(account, isSignedIn = true))
        assertNull(gated.restore(account, isSignedIn = false))
        assertNull(gated.restore(listOf("Welcome", "EmailLogin"), isSignedIn = true))
        assertNull(gated.restore(listOf("Removed"), isSignedIn = true))
        assertNull(gated.restore(emptyList(), isSignedIn = true))
    }
}
