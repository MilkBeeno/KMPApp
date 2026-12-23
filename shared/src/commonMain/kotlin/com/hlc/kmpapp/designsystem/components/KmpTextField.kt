package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.hlc.kmpapp.designsystem.foundation.KmpLineWidth
import com.hlc.kmpapp.designsystem.foundation.KmpOpacity
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.field_clear
import com.hlc.kmpapp.resources.field_hide_password
import com.hlc.kmpapp.resources.field_show_password
import org.jetbrains.compose.resources.stringResource

/**
 * 单行输入框：没有内容且未聚焦时 [label] 居中，否则缩小到内容上方。
 *
 * - [password] 时默认用圆点遮挡，并带明文切换；
 * - [clearable] 时有内容就显示清空按钮；
 * - [errorText] 非空时边框变红，下方显示这段文字；
 * - [leading] 放区号等前缀，[trailing] 放刷新、发送验证码等操作；
 * - 内容没有变化时不回调 [onValueChange]，满 [maxLength] 后继续输入会被忽略；
 * - 清空和明文切换后焦点回到输入框。页面要按失焦校验时，在 [modifier] 上用 `onFocusChanged { it.hasFocus }`，
 *   点框内按钮就不会被当成离开输入框；
 * - [fieldTestTag] 加在真正接收输入的节点上，[modifier] 作用于整个组件。
 */
@Composable
internal fun KmpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    password: Boolean = false,
    clearable: Boolean = false,
    errorText: String? = null,
    maxLength: Int = Int.MAX_VALUE,
    keyboardType: KeyboardType = if (password) KeyboardType.Password else KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    contentType: ContentType? = null,
    fieldTestTag: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = KmpTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    // 不用 rememberSaveable：界面重建后密码应回到遮挡状态
    var revealed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(KmpRadius.input)
    val borderColor = when {
        errorText != null -> colors.icon.danger
        focused -> colors.border.focus
        else -> colors.border.default
    }

    Column(modifier.fillMaxWidth().alpha(if (enabled) KmpOpacity.visible else KmpOpacity.disabled)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KmpSpace.Inline.sm),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface.panel, shape)
                .border(KmpLineWidth.border, borderColor, shape)
                .padding(horizontal = KmpSpace.Inline.md),
        ) {
            leading?.invoke()
            BasicTextField(
                value = value,
                onValueChange = { input ->
                    val next = limitInput(value, input, maxLength)
                    if (next != value) onValueChange(next)
                },
                enabled = enabled,
                singleLine = true,
                textStyle = KmpTheme.typography.body.lg.copy(color = colors.text.primary),
                cursorBrush = SolidColor(colors.text.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                ),
                keyboardActions = keyboardActions,
                visualTransformation = if (password && !revealed) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                interactionSource = interaction,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .then(if (fieldTestTag != null) Modifier.testTag(fieldTestTag) else Modifier)
                    .semantics {
                        // iOS 读屏在描述和内容里只念一个，所以把两者写在一起；密码不写进描述
                        contentDescription = if (password || value.isEmpty()) label else "$label, $value"
                        if (contentType != null) this.contentType = contentType
                        if (errorText != null) error(errorText)
                    },
                decorationBox = { input -> FieldDecoration(label, floating = focused || value.isNotEmpty(), input) },
            )
            if (clearable && enabled && value.isNotEmpty()) {
                FieldIconButton(KmpIcons.Close, stringResource(Res.string.field_clear)) {
                    onValueChange("")
                    focusRequester.requestFocus()
                }
            }
            if (password) {
                FieldIconButton(
                    icon = if (revealed) KmpIcons.Visibility else KmpIcons.VisibilityOff,
                    contentDescription = stringResource(
                        if (revealed) Res.string.field_hide_password else Res.string.field_show_password,
                    ),
                    enabled = enabled,
                ) {
                    revealed = !revealed
                    focusRequester.requestFocus()
                }
            }
            trailing?.invoke()
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = KmpTheme.typography.caption,
                color = colors.icon.danger,
                modifier = Modifier.padding(top = KmpSpace.Stack.xs, start = KmpSpace.Inline.md),
            )
        }
    }
}

/**
 * 把输入限制在 [maxLength] 以内。已经填满时再插入字符，保留 [current]，不挤掉末尾的字符；
 * 粘贴或替换导致超长时，截取前 [maxLength] 个。
 */
internal fun limitInput(current: String, input: String, maxLength: Int): String {
    if (input.length <= maxLength) return input
    val onlyInserted = input.commonPrefixWith(current).length + input.commonSuffixWith(current).length >= current.length
    return if (current.length >= maxLength && onlyInserted) current else input.take(maxLength)
}

/** 输入框内的图标按钮：图标 20，热区 48。 */
@Composable
internal fun FieldIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier.size(KmpSize.Button.md)) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = KmpTheme.colors.icon.secondary,
            modifier = Modifier.size(KmpSize.Form.Icon.md),
        )
    }
}

@Composable
private fun FieldDecoration(label: String, floating: Boolean, input: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = KmpSize.Input.floatingMinHeight)
            .padding(vertical = KmpSpace.Stack.sm),
    ) {
        // 名称已写在输入节点的描述里，这里不再让读屏念第二遍
        val silent = Modifier.clearAndSetSemantics {}
        if (floating) {
            Text(label, style = KmpTheme.typography.caption, color = KmpTheme.colors.text.secondary, modifier = silent)
            input()
        } else {
            Box(contentAlignment = Alignment.CenterStart) {
                Text(label, style = KmpTheme.typography.body.lg, color = KmpTheme.colors.text.tertiary, modifier = silent)
                input()
            }
        }
    }
}
