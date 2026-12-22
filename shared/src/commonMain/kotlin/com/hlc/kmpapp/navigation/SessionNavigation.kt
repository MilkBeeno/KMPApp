package com.hlc.kmpapp.navigation

import com.hlc.kmpapp.auth.data.SessionChange

/** 演示首页已移除：访客从欢迎页启动，已登录用户直接查看账号。 */
internal class SessionNavigation {
    fun start(isSignedIn: Boolean): List<AppRoute> =
        listOf(if (isSignedIn) AppRoute.Account else AppRoute.Welcome)

    fun after(change: SessionChange): List<AppRoute> = when (change) {
        SessionChange.SignedIn, SessionChange.Registered -> listOf(AppRoute.Account)
        SessionChange.SignedOut,
        SessionChange.PasswordChanged,
        SessionChange.PasswordReset,
        SessionChange.AccountDeleted,
        SessionChange.Expired,
        -> listOf(AppRoute.Welcome)
    }

    /** 旧 Home 返回栈或与当前会话不符的状态丢弃，改用 [start]。 */
    fun restore(names: List<String>, isSignedIn: Boolean): List<AppRoute>? {
        val routes = names.map { name -> AppRoute.entries.find { it.name == name } ?: return null }
        val allowed = if (isSignedIn) setOf(AppRoute.Account) else
            setOf(AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.DesignSystem)
        val root = if (isSignedIn) AppRoute.Account else AppRoute.Welcome
        return routes.takeIf { it.firstOrNull() == root && allowed.containsAll(it) }
    }
}
