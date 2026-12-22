package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import coil3.compose.AsyncImage
import com.hlc.kmpapp.SystemBackHandler
import com.hlc.kmpapp.auth.domain.AuthValidation
import com.hlc.kmpapp.auth.domain.UsernameError
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.FieldIconButton
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.components.KmpTextField
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.profile_change_avatar
import com.hlc.kmpapp.resources.profile_continue
import com.hlc.kmpapp.resources.profile_description
import com.hlc.kmpapp.resources.profile_refresh_username
import com.hlc.kmpapp.resources.profile_skip
import com.hlc.kmpapp.resources.profile_title
import com.hlc.kmpapp.resources.profile_username
import com.hlc.kmpapp.resources.profile_username_characters
import com.hlc.kmpapp.resources.profile_username_length
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** 注册后设置头像和用户名，可以跳过。系统返回等于跳过。 */
@Composable
internal fun ProfileSetupScreen(
    state: ProfileSetupUiState,
    onNicknameChange: (String) -> Unit,
    onRefreshNickname: () -> Unit,
    onPickAvatar: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SystemBackHandler(enabled = true) { if (!state.saving) onSkip() }
    FormPage(modifier = modifier, onBack = onSkip, loading = state.saving) {
        Text(
            stringResource(Res.string.profile_title),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(Res.string.profile_description),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
        )
        Spacer(Modifier.height(KmpSpace.Section.lg))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            Avatar(state.avatarUrl, state.pickedAvatar, onPickAvatar)
        }
        Spacer(Modifier.height(KmpSpace.Section.lg))
        KmpTextField(
            value = state.nickname,
            onValueChange = onNicknameChange,
            label = stringResource(Res.string.profile_username),
            maxLength = AuthValidation.USERNAME_MAX_LENGTH + 1,
            imeAction = ImeAction.Done,
            errorText = when (state.nicknameError) {
                UsernameError.Length -> stringResource(Res.string.profile_username_length)
                UsernameError.Characters -> stringResource(Res.string.profile_username_characters)
                null -> null
            },
            fieldTestTag = AuthTestTags.PROFILE_USERNAME,
            trailing = {
                FieldIconButton(
                    icon = KmpIcons.Refresh,
                    contentDescription = stringResource(Res.string.profile_refresh_username),
                    enabled = !state.refreshing,
                    modifier = Modifier.testTag(AuthTestTags.PROFILE_REFRESH),
                    onClick = onRefreshNickname,
                )
            },
        )
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        ActionButton(
            label = stringResource(Res.string.profile_continue),
            onClick = onContinue,
            size = ActionButtonSize.Md,
            enabled = state.canContinue,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.PROFILE_CONTINUE),
        )
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            KmpTextButton(
                stringResource(Res.string.profile_skip),
                onClick = onSkip,
                color = KmpTheme.colors.text.secondary,
                modifier = Modifier.testTag(AuthTestTags.PROFILE_SKIP),
            )
        }
    }
}

/** 新选的头像优先；没有就显示现有的；都没有显示占位图标。右下角的相机表示可以更换。 */
@Composable
private fun Avatar(url: String, picked: ByteArray?, onClick: () -> Unit) {
    val colors = KmpTheme.colors
    val pickedImage: ImageBitmap? = remember(picked) { picked?.decodeToImageBitmap() }
    Box(
        modifier = Modifier
            .size(KmpSize.Avatar.xl4)
            .testTag(AuthTestTags.PROFILE_AVATAR)
            .clickable(
                onClickLabel = stringResource(Res.string.profile_change_avatar),
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        val photo = Modifier.fillMaxSize().clip(CircleShape).background(colors.surface.panel)
        when {
            pickedImage != null ->
                Image(pickedImage, contentDescription = null, contentScale = ContentScale.Crop, modifier = photo)
            url.isNotBlank() ->
                AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = photo)
            else -> Box(photo, contentAlignment = Alignment.Center) {
                Icon(
                    KmpIcons.Person,
                    contentDescription = null,
                    tint = colors.icon.secondary,
                    modifier = Modifier.size(KmpSize.Icon.xl),
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(KmpSize.IconSurface.sm)
                .background(colors.text.primary, CircleShape),
        ) {
            Icon(
                KmpIcons.Camera,
                contentDescription = stringResource(Res.string.profile_change_avatar),
                tint = colors.contrast.onInverseSurface,
                modifier = Modifier.size(KmpSize.Icon.xs),
            )
        }
    }
}

@Preview
@Composable
private fun ProfileSetupScreenPreview() {
    AppTheme {
        ProfileSetupScreen(ProfileSetupUiState(nickname = "ab", initialNickname = "trader_01"), {}, {}, {}, {}, {})
    }
}
