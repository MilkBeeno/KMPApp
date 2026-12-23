package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.designsystem.theme.kmpShadow

/**
 * 确认框。[dismissLabel] 为空时只有一个确认按钮。
 *
 * [dismissible] 为 false 时，点框外和系统返回都不会关闭，只能点按钮。
 */
@Composable
internal fun KmpDialog(
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    dismissLabel: String? = null,
    confirmIntent: ActionButtonIntent = ActionButtonIntent.Primary,
    dismissible: Boolean = true,
) {
    val colors = KmpTheme.colors
    val shape = RoundedCornerShape(KmpRadius.modal)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KmpSpace.Stack.lg),
            modifier = modifier
                .fillMaxWidth()
                .kmpShadow(KmpTheme.shadows.modal, shape)
                .background(colors.surface.raised, shape)
                .padding(KmpSpace.Inset.lg),
        ) {
            if (title != null) {
                Text(
                    title,
                    style = KmpTheme.typography.title.lg,
                    color = colors.text.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
            }
            Text(
                message,
                style = KmpTheme.typography.body.lg,
                color = if (title == null) colors.text.primary else colors.text.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.md)) {
                if (dismissLabel != null) {
                    ActionButton(
                        label = dismissLabel,
                        onClick = onDismiss,
                        intent = ActionButtonIntent.Neutral,
                        size = ActionButtonSize.Md,
                        modifier = Modifier.weight(1f),
                    )
                }
                ActionButton(
                    label = confirmLabel,
                    onClick = onConfirm,
                    intent = confirmIntent,
                    size = ActionButtonSize.Md,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
