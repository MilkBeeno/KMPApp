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
 * 禁止在页面和组件里写死字号、行高、字距，文字样式必须来自 `KmpTheme.typography`。
 *
 * 会报告：数字字面量加 `.sp` / `.em`（`16.sp`、`0.5.sp`、`-0.2.sp`、`1.2.em`），以及 `TextUnit(16f, …)` 构造调用。
 *
 * 允许：变量或计算结果转换（`size.sp`）、`TextUnit.Unspecified`、`TextUnit` 类型声明。
 * 生成的 token 文件（`designsystem/foundation`）在 detekt 配置里排除。
 */
class HardcodedSp(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死 sp 数值，请使用 KmpTheme.typography 中的文字样式。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val selector = expression.selectorExpression as? KtNameReferenceExpression ?: return
        if (selector.getReferencedName() in TEXT_UNITS && expression.receiverExpression.isNumberLiteral()) {
            report(expression)
        }
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = expression.calleeExpression as? KtNameReferenceExpression ?: return
        if (callee.getReferencedName() == TEXT_UNIT_CLASS) {
            report(expression)
        }
    }

    private fun report(expression: KtExpression) {
        report(
            CodeSmell(
                issue,
                Entity.from(expression),
                "写死的文字尺寸 `${expression.text}`，请使用 KmpTheme.typography 中的文字样式。",
            ),
        )
    }

    private companion object {
        val TEXT_UNITS = setOf("sp", "em")
        const val TEXT_UNIT_CLASS = "TextUnit"
    }
}
