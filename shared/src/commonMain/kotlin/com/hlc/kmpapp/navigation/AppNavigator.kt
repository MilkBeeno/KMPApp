package com.hlc.kmpapp.navigation

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/** 应用里的页面。名字会写进系统保存的状态，改名等于丢弃旧状态。 */
internal enum class AppRoute {
    Home,
    DesignSystem,
    Welcome,
    EmailLogin,
    Account,
}

/** 返回栈里的一页，离开返回栈时清掉它的 ViewModel。 */
internal class AppEntry(val route: AppRoute) : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = ViewModelStore()
}

/**
 * 返回栈，最后一项是当前页，至少有一项。
 *
 * 会话变化在后台线程触发跳转，所以用 StateFlow 的原子更新，不用 Compose 状态。
 */
internal class AppNavigator(initial: List<AppRoute>) {
    private val entries = MutableStateFlow(initial.map(::AppEntry))
    val stack: StateFlow<List<AppEntry>> = entries.asStateFlow()

    val routes: List<AppRoute> get() = entries.value.map { it.route }

    /** 已经在 [route] 时不重复进入，避免连点打开两层。 */
    fun push(route: AppRoute) = change { if (it.last().route == route) it else it + AppEntry(route) }

    /** 已经在最底层时不动。 */
    fun back() = change { if (it.size > 1) it.dropLast(1) else it }

    /** 丢掉整个返回栈，换成 [routes]。 */
    fun resetTo(routes: List<AppRoute>) = change { routes.map(::AppEntry) }

    private fun change(transform: (List<AppEntry>) -> List<AppEntry>) {
        val before = entries.getAndUpdate(transform)
        val kept = entries.value.toSet()
        before.filterNot { it in kept }.forEach { it.viewModelStore.clear() }
    }
}
