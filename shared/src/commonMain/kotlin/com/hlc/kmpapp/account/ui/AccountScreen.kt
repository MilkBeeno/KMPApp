package com.hlc.kmpapp.account.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.hlc.kmpapp.SystemBackHandler
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonIntent
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpDialog
import com.hlc.kmpapp.designsystem.foundation.KmpLineWidth
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.account_add
import com.hlc.kmpapp.resources.account_email
import com.hlc.kmpapp.resources.account_delete
import com.hlc.kmpapp.resources.account_nickname
import com.hlc.kmpapp.resources.account_password
import com.hlc.kmpapp.resources.account_phone
import com.hlc.kmpapp.resources.account_section_security
import com.hlc.kmpapp.resources.account_sign_out
import com.hlc.kmpapp.resources.account_sign_out_message
import com.hlc.kmpapp.resources.account_title
import com.hlc.kmpapp.resources.common_cancel
import com.hlc.kmpapp.resources.common_confirm
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** 账号信息。手机和邮箱目前只读，修改入口随绑定功能加入。 */
@Composable
internal fun AccountScreen(
    state: AccountUiState,
    onBack: (() -> Unit)?,
    onSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onCancelSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    links: AccountLinks = AccountLinks(),
) {
    FormPage(modifier = modifier, title = stringResource(Res.string.account_title), onBack = onBack) {
        InfoRow(stringResource(Res.string.account_nickname), state.nickname, AccountTestTags.NICKNAME)
        Spacer(Modifier.height(KmpSpace.Section.md))
        Text(
            stringResource(Res.string.account_section_security),
            style = KmpTheme.typography.title.md,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.sm))
        val add = stringResource(Res.string.account_add)
        InfoRow(stringResource(Res.string.account_phone), state.phone ?: add, AccountTestTags.PHONE, links.onPhone)
        HorizontalDivider(thickness = KmpLineWidth.divider, color = KmpTheme.colors.border.default)
        InfoRow(stringResource(Res.string.account_email), state.email ?: add, AccountTestTags.EMAIL, links.onEmail)
        HorizontalDivider(thickness = KmpLineWidth.divider, color = KmpTheme.colors.border.default)
        InfoRow(stringResource(Res.string.account_password), value = "", AccountTestTags.PASSWORD, links.onPassword)
        if (links.onDelete != null) {
            HorizontalDivider(thickness = KmpLineWidth.divider, color = KmpTheme.colors.border.default)
            InfoRow(stringResource(Res.string.account_delete), value = "", AccountTestTags.DELETE, links.onDelete)
        }
        Spacer(Modifier.height(KmpSpace.Section.xl))
        ActionButton(
            label = stringResource(Res.string.account_sign_out),
            onClick = onSignOut,
            intent = ActionButtonIntent.Neutral,
            size = ActionButtonSize.Md,
            modifier = Modifier.fillMaxWidth().testTag(AccountTestTags.SIGN_OUT),
        )
    }
    if (state.confirmingSignOut) {
        // 确认框只能点按钮关闭：不让系统返回落到它下面的页面上
        SystemBackHandler(enabled = true) {}
        KmpDialog(
            message = stringResource(Res.string.account_sign_out_message),
            confirmLabel = stringResource(Res.string.common_confirm),
            dismissLabel = stringResource(Res.string.common_cancel),
            onConfirm = onConfirmSignOut,
            onDismiss = onCancelSignOut,
            dismissible = false,
        )
    }
}

/** 各行点了去哪；为 null 的那一行只显示、不可点。 */
internal class AccountLinks(
    val onPhone: (() -> Unit)? = null,
    val onEmail: (() -> Unit)? = null,
    val onPassword: (() -> Unit)? = null,
    /** 没有配置注销网页的地址时为 null，这一行不显示。 */
    val onDelete: (() -> Unit)? = null,
)

@Composable
private fun InfoRow(label: String, value: String, tag: String, onClick: (() -> Unit)? = null) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.lg),
        verticalAlignment = Alignment.CenterVertically,
        // 合并成一个节点；iOS 读屏会把两段文字直接连起来念，所以另给一段带停顿的描述
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = KmpSize.ListItem.minHeight)
            .testTag(tag)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = if (value.isEmpty()) label else "$label, $value" },
    ) {
        Text(label, style = KmpTheme.typography.body.lg, color = KmpTheme.colors.text.primary)
        Text(
            value,
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onClick != null) {
            Icon(
                KmpIcons.ChevronRight,
                contentDescription = null,
                tint = KmpTheme.colors.icon.secondary,
                modifier = Modifier.size(KmpSize.ListItem.chevron),
            )
        }
    }
}

@Preview
@Composable
private fun AccountScreenPreview() {
    AppTheme {
        AccountScreen(AccountUiState(nickname = "trader_01", email = "name@example.com"), {}, {}, {}, {})
    }
}
