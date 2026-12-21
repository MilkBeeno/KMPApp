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
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtValueArgument

/**
 * 禁止写死动画时长，时长必须来自 `KmpMotion`，
 * 例如 `tween(KmpMotion.default.durationMillis, easing = KmpMotion.default.easing)`。
 *
 * 检查三种写法，`if` / `when` 的每个分支分别检查：
 * - `tween(300)`、`TweenSpec(300)` 的第一个位置参数
 * - 任意调用里的命名参数 `durationMillis = 300`
 * - 赋值 `durationMillis = 300`，如 `keyframes { durationMillis = 300 }`
 *
 * `0` 也会报告，请用 `KmpMotion.instant`。`delayMillis` 没有对应 token，不在检查范围内。
 */
class HardcodedAnimationDuration(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死动画时长，请使用 KmpMotion 中的动效 token。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (callee !in TWEEN_FACTORIES) return
        val first = expression.valueArguments.firstOrNull() ?: return
        if (!first.isNamed()) {
            first.getArgumentExpression()?.let(::check)
        }
    }

    override fun visitArgument(argument: KtValueArgument) {
        super.visitArgument(argument)
        if (argument.getArgumentName()?.asName?.asString() == DURATION) {
            argument.getArgumentExpression()?.let(::check)
        }
    }

    override fun visitBinaryExpression(expression: KtBinaryExpression) {
        super.visitBinaryExpression(expression)
        val target = expression.left as? KtNameReferenceExpression ?: return
        if (expression.operationToken == KtTokens.EQ && target.getReferencedName() == DURATION) {
            expression.right?.let(::check)
        }
    }

    private fun check(value: KtExpression) {
        value.candidateValues()
            .filter { it.isNumberLiteral() }
            .forEach { literal ->
                report(
                    CodeSmell(
                        issue,
                        Entity.from(literal),
                        "写死的动画时长 `${literal.text}`，请使用 KmpMotion 中的动效 token。",
                    ),
                )
            }
    }

    private companion object {
        const val DURATION = "durationMillis"
        val TWEEN_FACTORIES = setOf("tween", "TweenSpec")
    }
}
