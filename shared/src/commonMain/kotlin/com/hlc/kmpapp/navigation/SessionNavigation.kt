package com.hlc.kmpapp.navigation

import com.hlc.kmpapp.auth.data.SessionChange

/** 冷启动和会话变化后停在哪一页：访客从欢迎页开始，已登录用户直接看账号。 */
internal class SessionNavigation {
    fun start(isSignedIn: Boolean): List<AppRoute> =
        listOf(if (isSignedIn) AppRoute.Account else AppRoute.Welcome)

    /** 去向由变化的原因决定。注销完成页做好后，注销改去那里。 */
    fun after(change: SessionChange): List<AppRoute> = when (change) {
        SessionChange.SignedIn -> listOf(AppRoute.Account)
        // 完善资料可以跳过，下面垫着账号页
        SessionChange.Registered -> listOf(AppRoute.Account, AppRoute.ProfileSetup)
        SessionChange.SignedOut,
        SessionChange.PasswordChanged,
        SessionChange.PasswordReset,
        SessionChange.AccountDeleted,
        SessionChange.Expired,
        -> listOf(AppRoute.Welcome)
    }

    /**
     * 进程被系统回收后恢复返回栈。与当前会话不符的状态丢弃，改用 [start]。
     * 设置密码页要用的验证凭证只在内存里，所以它和它后面的页面不恢复，回到它前面的验证码页（邮箱注册或找回密码）重新验证。
     */
    fun restore(names: List<String>, isSignedIn: Boolean): List<AppRoute>? {
        val saved = names.map { name -> AppRoute.entries.find { it.name == name } ?: return null }
        val routes = saved.takeWhile { it != AppRoute.SetPassword }
        val allowed = if (isSignedIn) SIGNED_IN else GUEST
        val root = if (isSignedIn) AppRoute.Account else AppRoute.Welcome
        return routes.takeIf { it.firstOrNull() == root && allowed.containsAll(it) }
    }

    private companion object {
        val SIGNED_IN = setOf(AppRoute.Account, AppRoute.ProfileSetup)
        val GUEST = setOf(
            AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.PhoneLogin, AppRoute.ResetPassword, AppRoute.DesignSystem,
            AppRoute.RegisterEntry, AppRoute.EmailRegister,
        )
    }
}
