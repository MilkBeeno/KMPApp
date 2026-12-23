package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import com.hlc.kmpapp.designsystem.components.ActionButton
import com.hlc.kmpapp.designsystem.components.ActionButtonSize
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.foundation.KmpSpace
import com.hlc.kmpapp.designsystem.icons.KmpIcons
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.login_sign_in
import com.hlc.kmpapp.resources.register_agreement
import com.hlc.kmpapp.resources.register_entry_description
import com.hlc.kmpapp.resources.register_entry_title
import com.hlc.kmpapp.resources.register_have_account
import com.hlc.kmpapp.resources.register_privacy_policy
import com.hlc.kmpapp.resources.register_user_agreement
import com.hlc.kmpapp.resources.register_with_email
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.FormPage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * 选择注册方式，并告知协议。
 *
 * @param onGoogle 没有配置 Google 登录时为 null，按钮和「or」分隔线都不显示。
 *
 * @param userAgreementUrl 为空时协议名称只是普通文字；[privacyPolicyUrl] 同理。
 */
@Composable
internal fun RegisterEntryScreen(
    userAgreementUrl: String,
    privacyPolicyUrl: String,
    onEmail: () -> Unit,
    onSignIn: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onGoogle: (() -> Unit)? = null,
    loading: Boolean = false,
) {
    val colors = KmpTheme.colors
    FormPage(modifier = modifier, onBack = onBack, loading = loading) {
        Text(
            stringResource(Res.string.register_entry_title),
            style = KmpTheme.typography.display.sm,
            color = colors.text.primary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(KmpSpace.Stack.md))
        Text(
            stringResource(Res.string.register_entry_description),
            style = KmpTheme.typography.body.lg,
            color = colors.text.secondary,
        )
        Spacer(Modifier.height(KmpSpace.Section.xl))
        ActionButton(
            label = stringResource(Res.string.register_with_email),
            onClick = onEmail,
            size = ActionButtonSize.Md,
            leadingIcon = KmpIcons.Email,
            modifier = Modifier.fillMaxWidth().testTag(AuthTestTags.REGISTER_ENTRY_EMAIL),
        )
        if (onGoogle != null) {
            Spacer(Modifier.height(KmpSpace.Stack.xl))
            OrDivider()
            Spacer(Modifier.height(KmpSpace.Stack.xl))
            GoogleButton(onGoogle, AuthTestTags.REGISTER_ENTRY_GOOGLE)
        }
        Spacer(Modifier.height(KmpSpace.Stack.xl))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(Res.string.register_have_account),
                style = KmpTheme.typography.body.md,
                color = colors.text.secondary,
            )
            KmpTextButton(
                stringResource(Res.string.login_sign_in),
                onClick = onSignIn,
                modifier = Modifier.testTag(AuthTestTags.REGISTER_ENTRY_SIGN_IN),
            )
        }
        Spacer(Modifier.height(KmpSpace.Section.xl))
        Agreement(userAgreementUrl, privacyPolicyUrl)
    }
}

@Composable
private fun Agreement(userAgreementUrl: String, privacyPolicyUrl: String) {
    val uriHandler = LocalUriHandler.current
    // 设备上没有能打开网页的应用时会抛异常，这时什么都不做
    val open: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }
    val links = listOf(
        stringResource(Res.string.register_user_agreement) to userAgreementUrl,
        stringResource(Res.string.register_privacy_policy) to privacyPolicyUrl,
    )
    val sentence = stringResource(Res.string.register_agreement, links[0].first, links[1].first)
    val linkStyle = TextLinkStyles(SpanStyle(color = KmpTheme.colors.text.link))
    Text(
        text = agreementText(sentence, links, linkStyle, open),
        style = KmpTheme.typography.caption,
        color = KmpTheme.colors.text.tertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(AuthTestTags.REGISTER_ENTRY_AGREEMENT)
            // 句子里的链接读屏不好点中，另外给成可以直接选的操作
            .semantics {
                customActions = links.filter { it.second.isNotBlank() }.map { (label, url) ->
                    CustomAccessibilityAction(label) {
                        open(url)
                        true
                    }
                }
            },
    )
}

/** 把 [sentence] 里出现的协议名称变成链接。 */
private fun agreementText(
    sentence: String,
    links: List<Pair<String, String>>,
    style: TextLinkStyles,
    open: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    var position = 0
    for ((label, url) in links) {
        val start = sentence.indexOf(label, position)
        if (start < 0 || url.isBlank()) continue
        append(sentence.substring(position, start))
        withLink(LinkAnnotation.Clickable(tag = label, styles = style) { open(url) }) { append(label) }
        position = start + label.length
    }
    append(sentence.substring(position))
}

@Preview
@Composable
private fun RegisterEntryScreenPreview() {
    AppTheme { RegisterEntryScreen("https://example.com/a", "https://example.com/b", {}, {}, {}) }
}
