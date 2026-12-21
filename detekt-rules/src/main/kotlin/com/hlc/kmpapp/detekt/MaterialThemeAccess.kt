package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression

/**
 * 页面与组件不要直接读取 `MaterialTheme`，统一使用 `KmpTheme`。
 *
 * 会报告 `MaterialTheme.colorScheme`、`MaterialTheme.typography`、`MaterialTheme.shapes`，
 * 分别改用 `KmpTheme.colors`、`KmpTheme.typography`、`KmpRadius` / `KmpComponentTokens`。
 * `KmpTheme` 内部用 `MaterialTheme(...)` 桥接 Material3 组件，那是调用而非读取，不受影响。
 */
class MaterialThemeAccess(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "不要直接读取 MaterialTheme，请使用 KmpTheme。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val receiver = expression.receiverExpression.simpleName()
        val selector = (expression.selectorExpression as? KtNameReferenceExpression)?.getReferencedName()
        val replacement = REPLACEMENTS[selector]
        if (receiver == MATERIAL_THEME && replacement != null) {
            report(
                CodeSmell(
                    issue,
                    Entity.from(expression),
                    "直接读取了 `${expression.text}`，请改用 $replacement。",
                ),
            )
        }
    }

    private companion object {
        const val MATERIAL_THEME = "MaterialTheme"
        val REPLACEMENTS = mapOf(
            "colorScheme" to "KmpTheme.colors",
            "typography" to "KmpTheme.typography",
            "shapes" to "KmpRadius / KmpComponentTokens 中的圆角",
        )
    }
}
