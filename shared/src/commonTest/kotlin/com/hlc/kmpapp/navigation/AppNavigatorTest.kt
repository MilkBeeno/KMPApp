package com.hlc.kmpapp.navigation

import androidx.lifecycle.ViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {
    private val navigator = AppNavigator(listOf(AppRoute.Welcome))

    @Test
    fun pushAndBackMoveOneStep() {
        navigator.push(AppRoute.EmailLogin)
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), navigator.routes)

        navigator.back()
        navigator.back()
        assertEquals(listOf(AppRoute.Welcome), navigator.routes, "最底层不能再返回")
    }

    @Test
    fun pushingTheCurrentPageDoesNothing() {
        navigator.push(AppRoute.EmailLogin)
        navigator.push(AppRoute.EmailLogin)
        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), navigator.routes)
    }

    @Test
    fun replaceTopSwapsThePageWithoutGrowingTheStack() {
        navigator.push(AppRoute.EmailLogin)

        navigator.replaceTop(AppRoute.RegisterEntry)
        navigator.replaceTop(AppRoute.RegisterEntry)

        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), navigator.routes)
    }

    @Test
    fun backFromSetPasswordSkipsTheCodePage() {
        listOf(AppRoute.RegisterEntry, AppRoute.EmailRegister, AppRoute.SetPassword).forEach(navigator::push)

        navigator.back()

        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), navigator.routes)
    }

    @Test
    fun backFromSetPasswordAfterResetReturnsToEmailLogin() {
        val fromEmailLogin = listOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.ResetPassword, AppRoute.SetPassword)
        val fromPhoneLogin = listOf(
            AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.PhoneLogin, AppRoute.ResetPassword, AppRoute.SetPassword,
        )
        for (stack in listOf(fromEmailLogin, fromPhoneLogin)) {
            navigator.resetTo(stack)

            navigator.back()

            assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), navigator.routes)
        }
    }

    @Test
    fun backFromPhoneLoginItselfGoesOneStep() {
        listOf(AppRoute.EmailLogin, AppRoute.PhoneLogin).forEach(navigator::push)

        navigator.back()

        assertEquals(listOf(AppRoute.Welcome, AppRoute.EmailLogin), navigator.routes)
    }

    @Test
    fun backFromTheCodePageItselfGoesOneStep() {
        listOf(AppRoute.RegisterEntry, AppRoute.EmailRegister).forEach(navigator::push)

        navigator.back()

        assertEquals(listOf(AppRoute.Welcome, AppRoute.RegisterEntry), navigator.routes)
    }

    @Test
    fun leavingAPageClearsOnlyItsViewModel() {
        val kept = TrackedViewModel().also { navigator.stack.value.last().viewModelStore.put("vm", it) }
        navigator.push(AppRoute.EmailLogin)
        val left = TrackedViewModel().also { navigator.stack.value.last().viewModelStore.put("vm", it) }

        navigator.back()
        assertTrue(left.cleared)
        assertFalse(kept.cleared)

        navigator.resetTo(listOf(AppRoute.Account))
        assertTrue(kept.cleared)
        assertEquals(listOf(AppRoute.Account), navigator.routes)
    }

    private class TrackedViewModel : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }
}
