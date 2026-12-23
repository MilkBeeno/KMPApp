package com.hlc.kmpapp.navigation

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/** 应用里的页面。名字会写进系统保存的状态，改名等于丢弃旧状态。 */
internal enum class AppRoute {
    DesignSystem,
    DevTools,
    Welcome,
    EmailLogin,
    PhoneLogin,
    ResetPassword,
    RegisterEntry,
    EmailRegister,
    SetPassword,
    ProfileSetup,
    Account,
    ChangePassword,
    VerifyIdentity,
    ContactInput,
    ContactCode,
    DeleteAccount,
    DeletionDone,
}

/** 返回栈里的一页，离开返回栈时清掉它的 ViewModel。 */
internal class AppEntry(val route: AppRoute) : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = ViewModelStore()
}

/**
 * 返回栈，最后一项是当前页，至少有一项。只在主线程修改：离开的页面要清 ViewModel，而界面正在主线程上用它们。
 */
internal class AppNavigator(initial: List<AppRoute>) {
    private val entries = MutableStateFlow(initial.map(::AppEntry))
    val stack: StateFlow<List<AppEntry>> = entries.asStateFlow()

    val routes: List<AppRoute> get() = entries.value.map { it.route }

    /** 已经在 [route] 时不重复进入，避免连点打开两层。 */
    fun push(route: AppRoute) = change { if (it.last().route == route) it else it + AppEntry(route) }

    /** 换掉当前页，返回栈不变长。登录页和注册方式页互相切换时用，从哪一个返回都回到欢迎页。 */
    fun replaceTop(route: AppRoute) = change { if (it.last().route == route) it else it.dropLast(1) + AppEntry(route) }

    /**
     * 已经在最底层时不动。从设置密码页返回时跳过它前面的验证码页（邮箱注册、找回密码）：
     * 验证码已经用掉，回去也不能再用。找回密码若是从手机登录页进去的，手机登录页也一并跳过，
     * 回到邮箱登录页，与 followme 一致。
     */
    fun back() = change { stack ->
        val leaving = stack.last().route
        val rest = stack.dropLast(1)
        val kept = if (leaving == AppRoute.SetPassword) rest.dropLastWhile { it.route in SKIPPED_AFTER_PASSWORD } else rest
        kept.ifEmpty { stack }
    }

    /** 丢掉整个返回栈，换成 [routes]。 */
    fun resetTo(routes: List<AppRoute>) = change { routes.map(::AppEntry) }

    private fun change(transform: (List<AppEntry>) -> List<AppEntry>) {
        val before = entries.getAndUpdate(transform)
        val kept = entries.value.toSet()
        before.filterNot { it in kept }.forEach { it.viewModelStore.clear() }
    }

    private companion object {
        val SKIPPED_AFTER_PASSWORD = setOf(AppRoute.EmailRegister, AppRoute.ResetPassword, AppRoute.PhoneLogin)
    }
}
