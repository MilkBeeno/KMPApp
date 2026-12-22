package com.hlc.kmpapp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hlc.kmpapp.account.ui.AccountScreen
import com.hlc.kmpapp.account.ui.AccountViewModel
import com.hlc.kmpapp.auth.ui.AvatarCropScreen
import com.hlc.kmpapp.auth.ui.EmailLoginLinks
import com.hlc.kmpapp.auth.ui.EmailLoginScreen
import com.hlc.kmpapp.auth.ui.EmailRegisterScreen
import com.hlc.kmpapp.auth.ui.EmailRegisterViewModel
import com.hlc.kmpapp.auth.ui.PhoneLoginScreen
import com.hlc.kmpapp.auth.ui.PhoneLoginViewModel
import com.hlc.kmpapp.auth.ui.ProfileSetupScreen
import com.hlc.kmpapp.auth.ui.ProfileSetupViewModel
import com.hlc.kmpapp.auth.ui.RegisterEntryScreen
import com.hlc.kmpapp.auth.ui.ResetPasswordActions
import com.hlc.kmpapp.auth.ui.ResetPasswordScreen
import com.hlc.kmpapp.auth.ui.ResetPasswordViewModel
import com.hlc.kmpapp.auth.ui.SetPasswordScreen
import com.hlc.kmpapp.auth.ui.SetPasswordViewModel
import com.hlc.kmpapp.auth.ui.EmailLoginViewModel
import com.hlc.kmpapp.auth.ui.WelcomeScreen
import com.hlc.kmpapp.core.platform.encodeToJpeg
import com.hlc.kmpapp.core.platform.rememberImagePicker
import com.hlc.kmpapp.designsystem.components.KmpToastHost
import com.hlc.kmpapp.designsystem.components.KmpToastState
import com.hlc.kmpapp.designsystem.gallery.DesignSystemGalleryScreen
import com.hlc.kmpapp.navigation.AppEntry
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getString

/** Shared application entry point for Android, iOS, and Web hosts. */
@Composable
public fun App(container: AppContainer, modifier: Modifier = Modifier): Unit {
    val navigator = rememberNavigator(container)
    LaunchedEffect(container) { container.start() }
    val stack by navigator.stack.collectAsState()

    SystemBackHandler(enabled = stack.size > 1, onBack = navigator::back)
    AppTheme {
        Box(modifier.fillMaxSize()) {
            val entry = stack.last()
            key(entry) {
                when (entry.route) {
                    AppRoute.DesignSystem -> DesignSystemGalleryScreen(onBack = navigator::back)
                    AppRoute.Welcome -> WelcomeScreen(
                        onSignIn = { navigator.push(AppRoute.EmailLogin) },
                        onGetStarted = { navigator.push(AppRoute.RegisterEntry) },
                        onBack = null,
                        onOpenDesignSystem = { navigator.push(AppRoute.DesignSystem) },
                    )
                    AppRoute.EmailLogin -> EmailLoginRoute(container, entry)
                    AppRoute.PhoneLogin -> PhoneLoginRoute(container, entry)
                    AppRoute.ResetPassword -> ResetPasswordRoute(container, entry)
                    AppRoute.RegisterEntry -> RegisterEntryScreen(
                        userAgreementUrl = container.userAgreementUrl,
                        privacyPolicyUrl = container.privacyPolicyUrl,
                        onEmail = { navigator.push(AppRoute.EmailRegister) },
                        onSignIn = { navigator.replaceTop(AppRoute.EmailLogin) },
                        onBack = navigator::back,
                    )
                    AppRoute.EmailRegister -> EmailRegisterRoute(container, entry)
                    AppRoute.SetPassword -> SetPasswordRoute(container, entry)
                    AppRoute.ProfileSetup -> ProfileSetupRoute(container, entry)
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
        links = EmailLoginLinks(
            onPhone = { container.navigator.push(AppRoute.PhoneLogin) },
            onSignUp = { container.navigator.replaceTop(AppRoute.RegisterEntry) },
            onForgotPassword = { container.navigator.push(AppRoute.ResetPassword) },
        ),
    )
}

@Composable
private fun PhoneLoginRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) { PhoneLoginViewModel(container.authRepository, container.messages) }
    val state by viewModel.state.collectAsState()
    PhoneLoginScreen(
        state = state,
        onDialCodeChange = viewModel::onDialCodeChange,
        onPhoneChange = viewModel::onPhoneChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onForgotPassword = { container.navigator.push(AppRoute.ResetPassword) },
        onBack = container.navigator::back,
    )
}

@Composable
private fun ResetPasswordRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) {
        ResetPasswordViewModel(
            container.authRepository,
            container.messages,
            container.navigator,
            container.verifiedContact,
            container.clock,
        )
    }
    val state by viewModel.state.collectAsState()
    val actions = remember(viewModel) {
        ResetPasswordActions(
            onEmailChange = viewModel::onEmailChange,
            onDialCodeChange = viewModel::onDialCodeChange,
            onPhoneChange = viewModel::onPhoneChange,
            onCodeChange = viewModel::onCodeChange,
            onSendCode = viewModel::sendCode,
            onVerify = viewModel::verify,
            onSwitchMethod = viewModel::switchMethod,
        )
    }
    ResetPasswordScreen(state = state, actions = actions, onBack = container.navigator::back)
}

@Composable
private fun EmailRegisterRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) {
        EmailRegisterViewModel(
            container.authRepository,
            container.messages,
            container.navigator,
            container.verifiedContact,
            container.clock,
        )
    }
    val state by viewModel.state.collectAsState()
    EmailRegisterScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onCodeChange = viewModel::onCodeChange,
        onSendCode = viewModel::sendCode,
        onVerify = viewModel::verify,
        onBack = container.navigator::back,
    )
}

@Composable
private fun SetPasswordRoute(container: AppContainer, entry: AppEntry) {
    // 凭证只在内存里；没有它（不该发生）就回到上一步重新验证
    val registration = remember(entry) { container.verifiedContact.value }
    if (registration == null) {
        LaunchedEffect(entry) { container.navigator.back() }
        return
    }
    val viewModel = viewModel(entry) {
        SetPasswordViewModel(
            container.authRepository,
            container.messages,
            container.navigator,
            container.verifiedContact,
            registration,
        )
    }
    val state by viewModel.state.collectAsState()
    SetPasswordScreen(
        state = state,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onBack = container.navigator::back,
    )
}

@Composable
private fun ProfileSetupRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) {
        ProfileSetupViewModel(
            container.sessions.session,
            container.authRepository,
            container.profileRepository,
            container.messages,
            container.navigator,
        )
    }
    val state by viewModel.state.collectAsState()
    // 正在裁剪的原图。不存进系统保存的状态：图片太大，界面重建后重新选一次即可
    var cropping by remember(entry) { mutableStateOf<ImageBitmap?>(null) }
    val pickImage = rememberImagePicker { bytes ->
        // 系统交回来的内容理应是图片；万一解不开就当作没选
        cropping = runCatching { bytes.decodeToImageBitmap() }.getOrNull()
    }
    val image = cropping
    if (image == null) {
        ProfileSetupScreen(
            state = state,
            onNicknameChange = viewModel::onNicknameChange,
            onRefreshNickname = viewModel::refreshNickname,
            onPickAvatar = pickImage,
            onContinue = viewModel::submit,
            onSkip = viewModel::skip,
        )
    } else {
        AvatarCropScreen(
            image = image,
            onDone = { cropped ->
                // 编码失败时得到空内容，当作没选
                cropped.encodeToJpeg().takeIf { it.isNotEmpty() }?.let(viewModel::onAvatarPicked)
                cropping = null
            },
            onCancel = { cropping = null },
        )
    }
}

@Composable
private fun AccountRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) { AccountViewModel(container.sessions.session, container.authRepository) }
    val state by viewModel.state.collectAsState()
    AccountScreen(
        state = state,
        onBack = if (container.navigator.routes.size > 1) container.navigator::back else null,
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
