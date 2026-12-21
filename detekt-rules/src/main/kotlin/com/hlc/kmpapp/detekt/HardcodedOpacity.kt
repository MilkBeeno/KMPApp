package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.KtWhenExpression

/**
 * 禁止写死透明度，透明度必须来自 `KmpOpacity`（disabled / pressed / hover / loading / dragging / hidden）。
 *
 * 检查三种写法，`if` / `when` 的每个分支分别检查：
 * - `Modifier.alpha(0.4f)`
 * - 命名参数 `alpha = 0.5f`，如 `color.copy(alpha = 0.5f)`、`Modifier.graphicsLayer(alpha = 0.5f)`
 * - 赋值 `alpha = 0.5f`，如 `graphicsLayer { alpha = 0.5f }`
 *
 * `1f`（完全不透明，即不改变透明度）允许；`0f` 请用 `KmpOpacity.hidden`。
 */
class HardcodedOpacity(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死透明度，请使用 KmpOpacity 中的透明度。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        val arguments = expression.valueArguments
        if (callee == ALPHA && arguments.size == 1 && !arguments.single().isNamed()) {
            arguments.single().getArgumentExpression()?.let(::check)
        }
    }

    override fun visitArgument(argument: KtValueArgument) {
        super.visitArgument(argument)
        if (argument.getArgumentName()?.asName?.asString() == ALPHA) {
            argument.getArgumentExpression()?.let(::check)
        }
    }

    override fun visitBinaryExpression(expression: KtBinaryExpression) {
        super.visitBinaryExpression(expression)
        val target = expression.left as? KtNameReferenceExpression ?: return
        if (expression.operationToken == KtTokens.EQ && target.getReferencedName() == ALPHA) {
            expression.right?.let(::check)
        }
    }

    private fun check(value: KtExpression) {
        value.candidateValues()
            .filter { it.isNumberLiteral() && it.numberValue() != OPAQUE }
            .forEach { literal ->
                report(
                    CodeSmell(
                        issue,
                        Entity.from(literal),
                        "写死的透明度 `${literal.text}`，请使用 KmpOpacity 中的透明度。",
                    ),
                )
            }
    }

    /** 表达式最终可能取到的值：拆开括号、代码块，以及 `if` / `when` 的各个分支。 */
    private fun KtExpression.candidateValues(): List<KtExpression> = when (this) {
        is KtParenthesizedExpression -> expression?.candidateValues().orEmpty()
        is KtBlockExpression -> statements.lastOrNull()?.candidateValues().orEmpty()
        is KtIfExpression -> listOfNotNull(then, `else`).flatMap { it.candidateValues() }
        is KtWhenExpression -> entries.mapNotNull { it.expression }.flatMap { it.candidateValues() }
        else -> listOf(this)
    }

    private companion object {
        const val ALPHA = "alpha"
        const val OPAQUE = 1.0
    }
}
