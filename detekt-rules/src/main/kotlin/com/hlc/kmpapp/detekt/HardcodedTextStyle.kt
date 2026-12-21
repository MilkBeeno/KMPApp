package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression

/**
 * 禁止临时拼文字样式，字重、字体族与完整样式必须来自 `KmpTheme.typography`，字体族通过 `KmpFontFamilies` 注入。
 *
 * 会报告：
 * - `TextStyle(...)` 构造
 * - `FontWeight(600)`、`FontWeight.Bold`、`FontWeight.W500` 等
 * - `FontFamily.Default`、`FontFamily.SansSerif`、`FontFamily.Serif`、`FontFamily.Monospace`、`FontFamily.Cursive`
 *
 * 允许：`KmpTheme.typography.*`、`FontFamily(Font(...))`（加载字体文件，用于注入 `KmpFontFamilies`）、类型声明。
 */
class HardcodedTextStyle(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止临时拼文字样式，请使用 KmpTheme.typography 中的文字样式。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (callee == TEXT_STYLE || callee == FONT_WEIGHT) {
            report(expression)
        }
    }

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val receiver = expression.receiverExpression.simpleName() ?: return
        val selector = (expression.selectorExpression as? KtNameReferenceExpression)?.getReferencedName() ?: return
        val hardcoded = when (receiver) {
            FONT_WEIGHT -> true
            FONT_FAMILY -> selector in GENERIC_FAMILIES
            else -> false
        }
        if (hardcoded) {
            report(expression)
        }
    }

    private fun report(expression: KtExpression) {
        report(
            CodeSmell(
                issue,
                Entity.from(expression),
                "临时拼的文字样式 `${expression.text}`，请使用 KmpTheme.typography 中的文字样式。",
            ),
        )
    }

    private companion object {
        const val TEXT_STYLE = "TextStyle"
        const val FONT_WEIGHT = "FontWeight"
        const val FONT_FAMILY = "FontFamily"
        val GENERIC_FAMILIES = setOf("Default", "SansSerif", "Serif", "Monospace", "Cursive")
    }
}
