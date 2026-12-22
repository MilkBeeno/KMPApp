package com.hlc.kmpapp.navigation

import com.hlc.kmpapp.auth.data.SessionChange
import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionNavigationTest {
    private val navigation = SessionNavigation()

    @Test
    @Verifies("REQ-APP-STARTUP-CLEAN/AC2")
    fun signedInStartupAndLoginUseAccountAsTheRoot() {
        assertEquals(listOf(AppRoute.Account), navigation.start(isSignedIn = true))
        assertEquals(listOf(AppRoute.Welcome), navigation.start(isSignedIn = false))
        assertEquals(listOf(AppRoute.Account), navigation.after(SessionChange.SignedIn))
    }

    @Test
    fun registrationLeadsToProfileSetupOnTopOfAccount() {
        assertEquals(listOf(AppRoute.Account, AppRoute.ProfileSetup), navigation.after(SessionChange.Registered))
    }

    @Test
    fun restoreStopsBeforeSetPasswordBecauseItsTicketIsGone() {
        val saved = listOf("Welcome", "RegisterEntry", "EmailRegister", "SetPassword")
        assertEquals(
            listOf(AppRoute.Welcome, AppRoute.RegisterEntry, AppRoute.EmailRegister),
            navigation.restore(saved, isSignedIn = false),
        )
        assertEquals(
            listOf(AppRoute.Account, AppRoute.ProfileSetup),
            navigation.restore(listOf("Account", "ProfileSetup"), isSignedIn = true),
        )
        assertNull(navigation.restore(listOf("Welcome", "ProfileSetup"), isSignedIn = false))
        // 换绑的进度只在内存里，恢复到账号信息页；修改密码页和从它进的找回密码页可以恢复
        assertEquals(
            listOf(AppRoute.Account),
            navigation.restore(listOf("Account", "VerifyIdentity", "ContactCode"), isSignedIn = true),
        )
        assertEquals(listOf(AppRoute.Account), navigation.restore(listOf("Account", "ContactInput"), isSignedIn = true))
        assertEquals(
            listOf(AppRoute.Account, AppRoute.ChangePassword, AppRoute.ResetPassword),
            navigation.restore(listOf("Account", "ChangePassword", "ResetPassword", "SetPassword"), isSignedIn = true),
        )
        assertNull(navigation.restore(listOf("Welcome", "ChangePassword"), isSignedIn = false))
        assertEquals(
            listOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.PhoneLogin, AppRoute.ResetPassword),
            navigation.restore(listOf("Welcome", "EmailLogin", "PhoneLogin", "ResetPassword", "SetPassword"), false),
        )
    }

    @Test
    fun endingTheSessionLeadsToWelcome() {
        for (change in listOf(SessionChange.SignedOut, SessionChange.Expired)) {
            assertEquals(listOf(AppRoute.Welcome), navigation.after(change))
        }
    }

    @Test
    @Verifies("REQ-APP-STARTUP-GALLERY/AC3", "REQ-APP-STARTUP-CLEAN/AC3")
    fun restoreAllowsGuestGalleryButRejectsTheRemovedHomeAndWrongSession() {
        assertEquals(listOf(AppRoute.Account), navigation.restore(listOf("Account"), isSignedIn = true))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.DesignSystem), navigation.restore(listOf("Welcome", "DesignSystem"), false))
        assertNull(navigation.restore(listOf("Account"), isSignedIn = false))
        assertNull(navigation.restore(listOf("Welcome", "EmailLogin"), isSignedIn = true))
        assertNull(navigation.restore(listOf("Home"), isSignedIn = true))
        assertNull(navigation.restore(listOf("DesignSystem"), isSignedIn = false))
        assertNull(navigation.restore(emptyList(), isSignedIn = true))
    }
}
