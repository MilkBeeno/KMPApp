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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hlc.kmpapp.account.ui.AccountLinks
import com.hlc.kmpapp.account.ui.AccountScreen
import com.hlc.kmpapp.account.ui.AccountViewModel
import com.hlc.kmpapp.account.ui.ChangePasswordActions
import com.hlc.kmpapp.account.ui.ChangePasswordScreen
import com.hlc.kmpapp.account.ui.ChangePasswordViewModel
import com.hlc.kmpapp.account.ui.ContactChangeFlow
import com.hlc.kmpapp.account.ui.ContactCodeScreen
import com.hlc.kmpapp.account.ui.ContactCodeViewModel
import com.hlc.kmpapp.account.ui.ContactInputActions
import com.hlc.kmpapp.account.ui.ContactInputScreen
import com.hlc.kmpapp.account.ui.ContactInputViewModel
import com.hlc.kmpapp.account.ui.DeletionDoneScreen
import com.hlc.kmpapp.auth.domain.DeletionDate
import com.hlc.kmpapp.account.ui.VerifyIdentityScreen
import com.hlc.kmpapp.account.ui.VerifyIdentityViewModel
import com.hlc.kmpapp.auth.domain.ContactType
import com.hlc.kmpapp.auth.ui.AvatarCropScreen
import com.hlc.kmpapp.auth.ui.EmailLoginLinks
import com.hlc.kmpapp.auth.ui.EmailLoginScreen
import com.hlc.kmpapp.auth.ui.EmailRegisterScreen
import com.hlc.kmpapp.auth.ui.GoogleLoginViewModel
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
import com.hlc.kmpapp.core.platform.utcOffsetMillis
import com.hlc.kmpapp.core.web.WebBridgeEvent
import com.hlc.kmpapp.ui.CaptchaController
import com.hlc.kmpapp.ui.WebPageContent
import com.hlc.kmpapp.ui.WebPageScreen
import com.hlc.kmpapp.designsystem.components.KmpToastHost
import com.hlc.kmpapp.designsystem.components.KmpToastState
import com.hlc.kmpapp.designsystem.gallery.DesignSystemGalleryScreen
import com.hlc.kmpapp.designsystem.theme.KmpThemeMode
import com.hlc.kmpapp.devtools.DevTools
import com.hlc.kmpapp.devtools.ui.DevToolsActions
import com.hlc.kmpapp.devtools.ui.DevToolsBall
import com.hlc.kmpapp.devtools.ui.DevToolsScreen
import com.hlc.kmpapp.devtools.ui.DevToolsUiState
import com.hlc.kmpapp.navigation.AppEntry
import com.hlc.kmpapp.navigation.AppNavigator
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.UiMessage
import com.hlc.kmpapp.ui.UiMessages
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getString

/** Shared application entry point for Android, iOS, and Web hosts. */
@Composable
public fun App(container: AppContainer, modifier: Modifier = Modifier): Unit {
    val navigator = rememberNavigator(container)
    LaunchedEffect(container) { container.start() }
    val stack by navigator.stack.collectAsState()

    SystemBackHandler(enabled = stack.size > 1, onBack = navigator::back)
    // 主题只有开发工具能改；没有开发工具的包始终跟随系统
    val devTools = container.devTools
    val themeMode = devTools?.themeMode?.collectAsState()?.value ?: KmpThemeMode.System
    val ballPosition = remember { mutableStateOf<Offset?>(null) }
    AppTheme(themeMode) {
        Box(modifier.fillMaxSize()) {
            val entry = stack.last()
            key(entry) {
                when (entry.route) {
                    // 预览页只能从开发工具进来，主题也用开发工具的那一份
                    AppRoute.DesignSystem ->
                        if (devTools != null) {
                            DesignSystemGalleryScreen(themeMode, devTools::setThemeMode, onBack = navigator::back)
                        } else {
                            LaunchedEffect(entry) { navigator.back() }
                        }
                    AppRoute.DevTools ->
                        if (devTools != null) DevToolsRoute(devTools, navigator) else LaunchedEffect(entry) { navigator.back() }
                    AppRoute.Welcome -> WelcomeScreen(
                        onSignIn = { navigator.push(AppRoute.EmailLogin) },
                        onGetStarted = { navigator.push(AppRoute.RegisterEntry) },
                        onBack = null,
                    )
                    AppRoute.EmailLogin -> EmailLoginRoute(container, entry)
                    AppRoute.PhoneLogin -> PhoneLoginRoute(container, entry)
                    AppRoute.ResetPassword -> ResetPasswordRoute(container, entry)
                    AppRoute.RegisterEntry -> RegisterEntryRoute(container, entry)
                    AppRoute.DeleteAccount -> DeleteAccountRoute(container)
                    AppRoute.DeletionDone -> DeletionDoneScreen(
                        deletionDate = remember(entry) {
                            val submittedAt = container.deletionSubmittedAt ?: container.clock()
                            DeletionDate.format(submittedAt, utcOffsetMillis(submittedAt))
                        },
                        onClose = { navigator.resetTo(listOf(AppRoute.Welcome)) },
                    )
                    AppRoute.EmailRegister -> EmailRegisterRoute(container, entry)
                    AppRoute.SetPassword -> SetPasswordRoute(container, entry)
                    AppRoute.ProfileSetup -> ProfileSetupRoute(container, entry)
                    AppRoute.Account -> AccountRoute(container, entry)
                    AppRoute.ChangePassword -> ChangePasswordRoute(container, entry)
                    AppRoute.VerifyIdentity -> VerifyIdentityRoute(container, entry)
                    AppRoute.ContactInput -> ContactInputRoute(container, entry)
                    AppRoute.ContactCode -> ContactCodeRoute(container, entry)
                }
            }
            if (devTools != null && entry.route != AppRoute.DevTools) {
                DevToolsBall(ballPosition, onClick = { navigator.push(AppRoute.DevTools) })
            }
            CaptchaPage(container)
            MessageToast(container.messages)
        }
    }
}

@Composable
private fun DevToolsRoute(devTools: DevTools, navigator: AppNavigator) {
    val themeMode by devTools.themeMode.collectAsState()
    val endpoint by devTools.endpoint.collectAsState()
    val actions = remember(devTools) {
        DevToolsActions(
            onOpenDesignSystem = { navigator.push(AppRoute.DesignSystem) },
            onThemeMode = devTools::setThemeMode,
            onSelectHost = { devTools.select(it) },
            onBuildDefault = { devTools.useBuildDefault() },
        )
    }
    DevToolsScreen(
        state = DevToolsUiState(themeMode, endpoint, devTools.hostOptions, devTools.defaultEndpoint),
        actions = actions,
        onBack = navigator::back,
    )
}

/** 有请求被要求人机验证时，滑块页盖在当前页面上。 */
@Composable
private fun CaptchaPage(container: AppContainer) {
    val captcha = container.captcha
    val active by captcha.active.collectAsState()
    if (active == null) return
    WebPageScreen(
        url = captcha.url,
        // 滑块页不需要知道是谁
        identity = remember(captcha.url) { container.webPageIdentity(captcha.url, withSession = false) },
        onEvent = { if (it is WebBridgeEvent.CaptchaTicket) captcha.complete(it.ticket) },
        onClose = captcha::dismiss,
        page = container.webPage,
    )
}

@Composable
private fun DeleteAccountRoute(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val url = container.deleteAccountUrl
    WebPageScreen(
        url = url,
        identity = remember(url) { container.webPageIdentity(url, withSession = true) },
        onEvent = {
            if (it is WebBridgeEvent.AccountDeletionSubmitted) {
                scope.launch { container.accountRepository.deletionSubmitted() }
            }
        },
        onClose = container.navigator::back,
        page = container.webPage,
    )
}

/** 没有配置 Google 登录时返回 null，页面据此不显示按钮。 */
@Composable
private fun googleLogin(container: AppContainer, entry: AppEntry): GoogleLoginViewModel? {
    val authorizer = container.googleAuthorizer ?: return null
    return viewModel(entry, key = "google") {
        GoogleLoginViewModel(authorizer, container.authRepository, container.messages)
    }
}

@Composable
private fun RegisterEntryRoute(container: AppContainer, entry: AppEntry) {
    val google = googleLogin(container, entry)
    val googleLoading = google?.loading?.collectAsState()?.value ?: false
    RegisterEntryScreen(
        userAgreementUrl = container.userAgreementUrl,
        privacyPolicyUrl = container.privacyPolicyUrl,
        onEmail = { container.navigator.push(AppRoute.EmailRegister) },
        onSignIn = { container.navigator.replaceTop(AppRoute.EmailLogin) },
        onBack = container.navigator::back,
        onGoogle = google?.let { it::start },
        loading = googleLoading,
    )
}

@Composable
private fun EmailLoginRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) { EmailLoginViewModel(container.authRepository, container.messages) }
    val state by viewModel.state.collectAsState()
    val google = googleLogin(container, entry)
    val googleLoading = google?.loading?.collectAsState()?.value ?: false
    EmailLoginScreen(
        state = if (googleLoading) state.copy(loading = true) else state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onBack = container.navigator::back,
        links = EmailLoginLinks(
            onGoogle = google?.let { it::start },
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
        links = AccountLinks(
            onPhone = { startContactChange(container, ContactType.Phone) },
            onEmail = { startContactChange(container, ContactType.Email) },
            onPassword = { container.navigator.push(AppRoute.ChangePassword) },
            onDelete = if (container.deleteAccountUrl.isBlank()) null else {
                { container.navigator.push(AppRoute.DeleteAccount) }
            },
        ),
    )
}

/** 绑了联系方式的先核实本人，都没绑的直接输入新的。 */
private fun startContactChange(container: AppContainer, target: ContactType) {
    val user = container.sessions.session.value?.user ?: return
    val plan = container.contactChange.start(target, user)
    container.navigator.push(if (plan.needsIdentityCheck) AppRoute.VerifyIdentity else AppRoute.ContactInput)
}

@Composable
private fun ChangePasswordRoute(container: AppContainer, entry: AppEntry) {
    val viewModel = viewModel(entry) { ChangePasswordViewModel(container.accountRepository, container.messages) }
    val state by viewModel.state.collectAsState()
    val actions = remember(viewModel) {
        ChangePasswordActions(
            onCurrentChange = viewModel::onCurrentChange,
            onNewChange = viewModel::onNewChange,
            onConfirmChange = viewModel::onConfirmChange,
            onNewFocusLost = viewModel::onNewFocusLost,
            onSave = viewModel::save,
            onForgotPassword = { container.navigator.push(AppRoute.ResetPassword) },
        )
    }
    ChangePasswordScreen(state = state, actions = actions, onBack = container.navigator::back)
}

/** 换绑的几页都靠内存里的进度；没有它（不该发生）就回上一页。 */
@Composable
private fun <T : Any> MemoryOnlyRoute(
    container: AppContainer,
    entry: AppEntry,
    value: () -> T?,
    content: @Composable (T) -> Unit,
) {
    val current = remember(entry) { value() }
    if (current == null) {
        LaunchedEffect(entry) { container.navigator.back() }
    } else {
        content(current)
    }
}

@Composable
private fun VerifyIdentityRoute(container: AppContainer, entry: AppEntry) {
    MemoryOnlyRoute(container, entry, { container.contactChange.plan?.takeIf { it.needsIdentityCheck } }) { plan ->
        val viewModel = viewModel(entry) {
            VerifyIdentityViewModel(plan.identityOptions, container.contactChange, container.navigator)
        }
        val state by viewModel.state.collectAsState()
        VerifyIdentityScreen(
            state = state,
            onNext = viewModel::next,
            onSwitch = viewModel::switchContact,
            onBack = container.navigator::back,
        )
    }
}

@Composable
private fun ContactInputRoute(container: AppContainer, entry: AppEntry) {
    MemoryOnlyRoute(container, entry, { container.contactChange.plan }) { plan ->
        val viewModel = viewModel(entry) {
            ContactInputViewModel(
                type = plan.target,
                currentDialCode = container.sessions.session.value?.user?.let(ContactChangeFlow::boundDialCode),
                auth = container.authRepository,
                messages = container.messages,
                navigator = container.navigator,
                flow = container.contactChange,
            )
        }
        val state by viewModel.state.collectAsState()
        val actions = remember(viewModel) {
            ContactInputActions(
                onEmailChange = viewModel::onEmailChange,
                onDialCodeChange = viewModel::onDialCodeChange,
                onPhoneChange = viewModel::onPhoneChange,
                onNext = viewModel::next,
            )
        }
        ContactInputScreen(state = state, actions = actions, onBack = container.navigator::back)
    }
}

@Composable
private fun ContactCodeRoute(container: AppContainer, entry: AppEntry) {
    MemoryOnlyRoute(container, entry, { container.contactChange.codeStep }) { step ->
        val viewModel = viewModel(entry) {
            ContactCodeViewModel(
                step = step,
                auth = container.authRepository,
                account = container.accountRepository,
                messages = container.messages,
                navigator = container.navigator,
                flow = container.contactChange,
                now = container.clock,
            )
        }
        val state by viewModel.state.collectAsState()
        ContactCodeScreen(
            state = state,
            onCodeChange = viewModel::onCodeChange,
            onResend = viewModel::sendCode,
            onBack = container.navigator::back,
            onSubmit = viewModel::submit,
        )
    }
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
                is UiMessage.Resource ->
                    message.argument?.let { getString(message.value, it) } ?: getString(message.value)
            },
        )
        messages.consumed(message)
    }
    KmpToastHost(toast)
}
