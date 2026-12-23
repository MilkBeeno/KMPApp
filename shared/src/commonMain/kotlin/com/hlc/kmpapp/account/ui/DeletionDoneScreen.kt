package com.hlc.kmpapp.account.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.hlc.kmpapp.SystemBackHandler
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.common_close
import com.hlc.kmpapp.resources.deletion_done_detail
import com.hlc.kmpapp.resources.deletion_done_title
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource

/**
 * 注销申请提交之后的说明。这时已经退出登录，关闭或返回都去欢迎页。
 *
 * @param deletionDate 账号被删除的日期，如「06 Jan 2027」。
 */
@Composable
internal fun DeletionDoneScreen(deletionDate: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    SystemBackHandler(enabled = true, onBack = onClose)
    FormPage(modifier = modifier, onBack = null) {
        Spacer(Modifier.height(KmpSpace.Section.xl))
        Text(
            stringResource(Res.string.deletion_done_title),
            style = KmpTheme.typography.display.sm,
            color = KmpTheme.colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(Res.string.deletion_done_detail, deletionDate),
            style = KmpTheme.typography.body.lg,
            color = KmpTheme.colors.text.secondary,
            modifier = Modifier.testTag(AccountTestTags.DELETION_DETAIL),
        )
        Spacer(Modifier.height(KmpSpace.Section.xl))
        ActionButton(
            label = stringResource(Res.string.common_close),
            onClick = onClose,
            size = ActionButtonSize.Md,
            modifier = Modifier.fillMaxWidth().testTag(AccountTestTags.DELETION_CLOSE),
        )
    }
}
