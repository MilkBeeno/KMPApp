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
 * 禁止在页面和组件里写死 dp 数值，尺寸必须来自 `KmpSpace`、`KmpRadius`、`KmpSize`、`KmpLineWidth` 等 token。
 *
 * 会报告：数字字面量加 `.dp`（`16.dp`、`0.5.dp`、`-4.dp`、`0.dp`），以及 `Dp(16f)` 构造调用。
 *
 * 允许：变量或计算结果转换（`count.dp`、`px.toDp()`）、`Dp.Unspecified`、`Dp.Hairline`、`Dp` 类型声明。
 * 圆角构造调用的参数（`RoundedCornerShape(8.dp)`）由 `HardcodedCornerRadius` 报告，这里跳过。
 * 生成的 token 文件（`designsystem/foundation`）在 detekt 配置里排除。
 */
class HardcodedDp(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死 dp 数值，请使用 KmpSpace / KmpRadius / KmpSize / KmpLineWidth 等尺寸 token。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val selector = expression.selectorExpression as? KtNameReferenceExpression ?: return
        if (selector.getReferencedName() == DP &&
            expression.receiverExpression.isNumberLiteral() &&
            !expression.isCornerShapeArgument()
        ) {
            report(expression)
        }
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = expression.calleeExpression as? KtNameReferenceExpression ?: return
        if (callee.getReferencedName() == DP_CLASS) {
            report(expression)
        }
    }

    private fun report(expression: KtExpression) {
        report(
            CodeSmell(
                issue,
                Entity.from(expression),
                "写死的尺寸 `${expression.text}`，请使用 KmpSpace / KmpRadius / KmpSize / KmpLineWidth 等尺寸 token。",
            ),
        )
    }

    private companion object {
        const val DP = "dp"
        const val DP_CLASS = "Dp"
    }
}
