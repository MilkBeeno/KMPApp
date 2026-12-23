package com.hlc.kmpapp.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.hlc.kmpapp.designsystem.foundation.KmpOpacity
import com.hlc.kmpapp.designsystem.foundation.KmpRadius
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.theme.KmpTheme

/** 没有底色和边框的文字按钮，用于「Forgot password?」「Skip」这类次要入口。热区高 40。 */
@Composable
internal fun KmpTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = KmpTheme.colors.text.link,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = KmpSize.Button.textMinTouch)
            .alpha(if (enabled) KmpOpacity.visible else KmpOpacity.disabled)
            .clip(RoundedCornerShape(KmpRadius.control))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = KmpSpace.Inline.sm),
    ) {
        Text(label, style = KmpTheme.typography.button.md, color = color)
    }
}
