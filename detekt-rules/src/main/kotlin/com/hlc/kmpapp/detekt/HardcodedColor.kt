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
 * 禁止在页面和组件里写死颜色值，颜色必须来自 `KmpTheme.colors` 的语义 token。
 *
 * 会报告：
 * - `Color(0xFF1457E8)`、`Color(red, green, blue)` 等构造调用
 * - `Color.hsl(...)`、`Color.hsv(...)`
 * - `Color.Red`、`Color.White` 等具名颜色常量
 *
 * 允许：`Color.Transparent`、`Color.Unspecified`、`Color` 类型声明、`color.copy(alpha = …)`。
 * 生成的 token 文件（`designsystem/foundation`）在 detekt 配置里排除。
 */
class HardcodedColor(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死颜色值，请使用 KmpTheme.colors 中的语义颜色。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (expression.calleeName() == COLOR) {
            report(expression, "写死的颜色值 `${expression.text}`")
        }
    }

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        if (!expression.receiverExpression.isColorReference()) return
        val selector = expression.selectorExpression
        val hardcoded = when (selector) {
            is KtNameReferenceExpression -> selector.getReferencedName() in NAMED_COLORS
            is KtCallExpression -> selector.calleeName() in COLOR_FACTORIES
            else -> false
        }
        if (hardcoded) {
            report(expression, "写死的颜色值 `${expression.text}`")
        }
    }

    private fun report(expression: KtExpression, message: String) {
        report(CodeSmell(issue, Entity.from(expression), "$message，请使用 KmpTheme.colors 中的语义颜色。"))
    }

    private fun KtCallExpression.calleeName(): String? =
        (calleeExpression as? KtNameReferenceExpression)?.getReferencedName()

    /** `Color` 或全限定的 `androidx.compose.ui.graphics.Color`。 */
    private fun KtExpression.isColorReference(): Boolean = when (this) {
        is KtNameReferenceExpression -> getReferencedName() == COLOR
        is KtDotQualifiedExpression -> (selectorExpression as? KtNameReferenceExpression)?.getReferencedName() == COLOR
        else -> false
    }

    private companion object {
        const val COLOR = "Color"
        val COLOR_FACTORIES = setOf("hsl", "hsv")
        val NAMED_COLORS = setOf(
            "Black", "DarkGray", "Gray", "LightGray", "White",
            "Red", "Green", "Blue", "Yellow", "Cyan", "Magenta",
        )
    }
}
