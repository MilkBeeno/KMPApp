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
 * 禁止写死圆角，圆角必须来自 `KmpRadius` 或 `KmpComponentTokens`，圆形 / 胶囊用 `CircleShape`。
 *
 * 检查 `RoundedCornerShape`、`AbsoluteRoundedCornerShape`、`CutCornerShape`、`AbsoluteCutCornerShape`、
 * `CornerSize` 的参数，报告：
 * - 百分比或像素数字：`RoundedCornerShape(50)`、`RoundedCornerShape(percent = 50)`、`RoundedCornerShape(16f)`
 * - 写死的 dp：`RoundedCornerShape(8.dp)`、`RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)`
 *
 * 圆角参数里的 dp 由本规则报告，`HardcodedDp` 不再重复报告。
 * 允许：`RoundedCornerShape(KmpRadius.md)`、变量参数、`CircleShape`、`RectangleShape`。
 */
class HardcodedCornerRadius(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死圆角，请使用 KmpRadius / KmpComponentTokens 中的圆角，圆形或胶囊用 CircleShape。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (!expression.isCornerShapeCall()) return
        val hardcoded = expression.valueArguments.any { it.getArgumentExpression()?.isHardcodedSize() == true }
        if (hardcoded) {
            report(
                CodeSmell(
                    issue,
                    Entity.from(expression),
                    "写死的圆角 `${expression.text}`，请使用 KmpRadius / KmpComponentTokens 中的圆角，圆形或胶囊用 CircleShape。",
                ),
            )
        }
    }

    /** 纯数字（百分比 / 像素），或数字字面量加 `.dp`。 */
    private fun KtExpression.isHardcodedSize(): Boolean = when {
        isNumberLiteral() -> true
        this is KtDotQualifiedExpression -> {
            val unit = (selectorExpression as? KtNameReferenceExpression)?.getReferencedName()
            unit == DP && receiverExpression.isNumberLiteral()
        }
        else -> false
    }

    private companion object {
        const val DP = "dp"
    }
}
