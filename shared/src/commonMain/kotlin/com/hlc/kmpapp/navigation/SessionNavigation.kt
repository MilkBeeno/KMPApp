package com.hlc.kmpapp.navigation

import com.hlc.kmpapp.auth.data.SessionChange

/**
 * 冷启动和会话变化后停在哪一页。
 *
 * [requiresSignIn] 为 false 时首页不用登录，所以欢迎页下面垫着首页，用户可以返回。
 */
internal class SessionNavigation(private val requiresSignIn: Boolean) {
    private val signedOut = if (requiresSignIn) listOf(AppRoute.Welcome) else listOf(AppRoute.Home, AppRoute.Welcome)

    fun start(isSignedIn: Boolean): List<AppRoute> =
        if (isSignedIn || !requiresSignIn) listOf(AppRoute.Home) else listOf(AppRoute.Welcome)

    /** 去向由变化的原因决定。完善资料页和注销完成页做好后，注册与注销改去那里。 */
    fun after(change: SessionChange): List<AppRoute> = when (change) {
        SessionChange.SignedIn, SessionChange.Registered -> listOf(AppRoute.Home)
        SessionChange.SignedOut,
        SessionChange.PasswordChanged,
        SessionChange.PasswordReset,
        SessionChange.AccountDeleted,
        SessionChange.Expired,
        -> signedOut
    }

    /** 系统恢复的返回栈与当前会话对不上时返回 null，改用 [start]。 */
    fun restore(names: List<String>, isSignedIn: Boolean): List<AppRoute>? {
        val routes = names.map { name -> AppRoute.entries.find { it.name == name } ?: return null }
        val allowed = when {
            isSignedIn -> setOf(AppRoute.Home, AppRoute.DesignSystem, AppRoute.Account)
            requiresSignIn -> setOf(AppRoute.Welcome, AppRoute.EmailLogin)
            else -> setOf(AppRoute.Home, AppRoute.DesignSystem, AppRoute.Welcome, AppRoute.EmailLogin)
        }
        return routes.takeIf { it.isNotEmpty() && allowed.containsAll(it) }
    }
}
