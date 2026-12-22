package com.hlc.kmpapp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hlc.kmpapp.account.ui.AccountScreen
import com.hlc.kmpapp.account.ui.AccountViewModel
import com.hlc.kmpapp.auth.ui.EmailLoginScreen
import com.hlc.kmpapp.auth.ui.EmailLoginViewModel
import com.hlc.kmpapp.auth.ui.WelcomeScreen
import com.hlc.kmpapp.counter.Counter
import com.hlc.kmpapp.designsystem.components.KmpToastHost
import com.hlc.kmpapp.designsystem.components.KmpToastState
import com.hlc.kmpapp.designsystem.gallery.DesignSystemGalleryScreen
import com.hlc.kmpapp.navigation.AppEntry
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.HomeScreen
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import org.jetbrains.compose.resources.getString

/** Shared application entry point for Android, iOS, and Web hosts. */
@Composable
public fun App(container: AppContainer, modifier: Modifier = Modifier): Unit {
    val navigator = rememberNavigator(container)
    LaunchedEffect(container) { container.start() }
    val stack by navigator.stack.collectAsState()
    var count by rememberSaveable { mutableIntStateOf(Counter.INITIAL) }

    SystemBackHandler(enabled = stack.size > 1, onBack = navigator::back)
    AppTheme {
        Box(modifier.fillMaxSize()) {
            val entry = stack.last()
            key(entry) {
                when (entry.route) {
                    AppRoute.Home -> HomeScreen(
                        count = count,
                        platform = platformName(),
                        onIncrement = { count = Counter.increment(count) },
                        onReset = { count = Counter.reset() },
                        onOpenDesignSystem = { navigator.push(AppRoute.DesignSystem) },
                        onOpenAccount = {
                            val signedIn = container.sessions.session.value != null
                            navigator.push(if (signedIn) AppRoute.Account else AppRoute.Welcome)
                        },
                    )
                    AppRoute.DesignSystem -> DesignSystemGalleryScreen(onBack = navigator::back)
                    AppRoute.Welcome -> WelcomeScreen(
                        onSignIn = { navigator.push(AppRoute.EmailLogin) },
                        onGetStarted = null,
                        onBack = if (stack.size > 1) navigator::back else null,
                    )
                    AppRoute.EmailLogin -> EmailLoginRoute(container, entry)
                    AppRoute.Account -> AccountRoute(container, entry)
                }
            }
            MessageToast(container.messages)
        }
    }
}

@Composable
private fun EmailLoginRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) { EmailLoginViewModel(container.authRepository, container.messages) }
    val state by viewModel.state.collectAsState()
    EmailLoginScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onBack = container.navigator::back,
    )
}

@Composable
private fun AccountRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) { AccountViewModel(container.sessions.session, container.authRepository) }
    val state by viewModel.state.collectAsState()
    AccountScreen(
        state = state,
        onBack = container.navigator::back,
        onSignOut = viewModel::askSignOut,
        onConfirmSignOut = viewModel::confirmSignOut,
        onCancelSignOut = viewModel::cancelSignOut,
    )
}

/** 只保存页面名字，不含任何输入。 */
@Composable
private fun rememberNavigator(container: AppContainer): AppNavigator = rememberSaveable(
    saver = listSaver(
        save = { navigator -> navigator.routes.map { it.name } },
        restore = { names -> container.navigator.also { container.restoreNavigation(names) } },
    ),
) { container.navigator }

@Composable
private fun MessageToast(messages: UiMessages) {
    val toast = remember { KmpToastState() }
    val pending by messages.pending.collectAsState()
    LaunchedEffect(pending) {
        val message = pending ?: return@LaunchedEffect
        toast.show(
            when (message) {
                is UiMessage.Text -> message.value
                is UiMessage.Resource -> getString(message.value)
            },
        )
        messages.consumed(message)
    }
    KmpToastHost(toast)
}
