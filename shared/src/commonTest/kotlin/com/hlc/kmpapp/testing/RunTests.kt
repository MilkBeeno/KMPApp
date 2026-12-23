package com.hlc.kmpapp.testing

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.hlc.kmpapp.App
import com.hlc.kmpapp.navigation.AppRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext

/** 测试里创建的 ViewModel 都登记到这里，结束时统一清理，不留下还在收集的协程。 */
internal class ViewModelTracker {
    private val store = ViewModelStore()
    private val viewModels = mutableListOf<ViewModel>()

    fun <T : ViewModel> track(viewModel: T): T = viewModel.also {
        store.put("vm${viewModels.size}", it)
        viewModels += it
    }

    /** 等协程都结束再返回：它们收尾时还要用主线程调度器。 */
    suspend fun clear() {
        store.clear()
        viewModels.forEach { it.viewModelScope.coroutineContext.job.join() }
    }
}

/** 等这个 ViewModel 已经启动的协程都跑完，比如进入页面时自动发的请求。 */
internal suspend fun ViewModel.settle() {
    viewModelScope.coroutineContext.job.children.toList().forEach { it.join() }
}

/**
 * 测 ViewModel 用。viewModelScope 跑在主线程调度器上，而测试进程没有主线程循环
 * （iOS 上测试本身占着主线程），所以换成后台的单线程调度器。
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun runViewModelTest(block: suspend TestScope.(ViewModelTracker) -> Unit): TestResult = runTest {
    val tracker = ViewModelTracker()
    Dispatchers.setMain(Dispatchers.Default.limitedParallelism(1))
    try {
        block(tracker)
    } finally {
        tracker.clear()
        Dispatchers.resetMain()
    }
}

/** 用假服务端渲染整个应用。网络与跳转都是异步的，操作后用 `awaitNode` 等结果。 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
internal fun runAppTest(backend: FakeBackend, block: suspend ComposeUiTest.(FakeBackend) -> Unit) = runComposeUiTest {
    val main = Dispatchers.Default.limitedParallelism(1)
    Dispatchers.setMain(main)
    try {
        setContent { App(backend.container) }
        block(backend)
    } finally {
        // 清掉各页面的 ViewModel。它们的协程在 main 上收尾，main 是单线程的，排在后面的空任务跑到时前面的已经做完
        backend.container.navigator.resetTo(listOf(AppRoute.Welcome))
        repeat(2) { withContext(main) {} }
        Dispatchers.resetMain()
    }
}
