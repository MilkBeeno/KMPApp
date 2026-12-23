package com.hlc.kmpapp.navigation

import com.hlc.kmpapp.auth.data.SessionChange

/** 冷启动和会话变化后停在哪一页：访客从欢迎页开始，已登录用户直接看账号。 */
internal class SessionNavigation {
    fun start(isSignedIn: Boolean): List<AppRoute> =
        listOf(if (isSignedIn) AppRoute.Account else AppRoute.Welcome)

    /** 去向由变化的原因决定。 */
    fun after(change: SessionChange): List<AppRoute> = when (change) {
        SessionChange.SignedIn -> listOf(AppRoute.Account)
        // 完善资料可以跳过，下面垫着账号页
        SessionChange.Registered -> listOf(AppRoute.Account, AppRoute.ProfileSetup)
        SessionChange.SignedOut,
        SessionChange.PasswordChanged,
        SessionChange.PasswordReset,
        SessionChange.Expired,
        -> listOf(AppRoute.Welcome)
        // 这一页只在提交之后出现一次：进程被回收后不恢复，回到欢迎页
        SessionChange.AccountDeleted -> listOf(AppRoute.DeletionDone)
    }

    /**
     * 进程被系统回收后恢复返回栈。与当前会话不符的状态丢弃，改用 [start]。
     * 设置密码页和换绑联系方式的几页要用的内容只在内存里，所以它们和后面的页面不恢复，回到它们前面的一页重新开始。
     */
    fun restore(names: List<String>, isSignedIn: Boolean): List<AppRoute>? {
        val saved = names.map { name -> AppRoute.entries.find { it.name == name } ?: return null }
        val routes = saved.takeWhile { it !in MEMORY_ONLY }
        val allowed = if (isSignedIn) SIGNED_IN else GUEST
        val root = if (isSignedIn) AppRoute.Account else AppRoute.Welcome
        return routes.takeIf { it.firstOrNull() == root && allowed.containsAll(it) }
    }

    private companion object {
        // 修改密码页可以去找回密码，所以已登录时找回密码页也在允许之列
        val SIGNED_IN = setOf(
            AppRoute.Account, AppRoute.ProfileSetup, AppRoute.ChangePassword, AppRoute.ResetPassword, AppRoute.DeleteAccount,
            // 开发工具页在哪种状态下都能打开，设计系统预览可以从它进去
            AppRoute.DevTools, AppRoute.DesignSystem,
        )

        /** 这些页面要用的内容（验证凭证、换绑进度）只在内存里，恢复到它们前面一页为止。 */
        val MEMORY_ONLY =
            setOf(AppRoute.SetPassword, AppRoute.VerifyIdentity, AppRoute.ContactInput, AppRoute.ContactCode)
        val GUEST = setOf(
            AppRoute.Welcome, AppRoute.EmailLogin, AppRoute.PhoneLogin, AppRoute.ResetPassword, AppRoute.DesignSystem,
            AppRoute.DevTools,
            AppRoute.RegisterEntry, AppRoute.EmailRegister,
        )
    }
}
