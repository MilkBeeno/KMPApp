package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtSimpleNameExpression
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType

/**
 * 禁止写死缓动曲线，缓动必须来自 `KmpEasing`（linear / standard / enter / exit）或 `KmpMotion.*.easing`。
 *
 * 会报告：
 * - `CubicBezierEasing(0.4f, 0f, 0.2f, 1f)`、自定义 `Easing { fraction -> … }`
 * - Compose 内置缓动：`FastOutSlowInEasing`、`LinearOutSlowInEasing`、`FastOutLinearInEasing`、`LinearEasing`，
 *   以及 `Ease`、`EaseInOut`、`EaseOutCubic` 等 `Ease*` 常量
 *
 * 允许：`KmpEasing.*`、`KmpMotion.*.easing`、`Easing` 类型声明。
 */
class HardcodedEasing(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死缓动曲线，请使用 KmpEasing 或 KmpMotion 中的缓动。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (callee in EASING_FACTORIES) {
            report(expression)
        }
    }

    override fun visitSimpleNameExpression(expression: KtSimpleNameExpression) {
        super.visitSimpleNameExpression(expression)
        if (expression !is KtNameReferenceExpression) return
        if (expression.getStrictParentOfType<KtImportDirective>() != null) return
        val name = expression.getReferencedName()
        if (name in BUILT_IN_EASINGS || EASE_CONSTANT.matches(name)) {
            report(expression)
        }
    }

    private fun report(expression: KtExpression) {
        report(
            CodeSmell(
                issue,
                Entity.from(expression),
                "写死的缓动曲线 `${expression.text}`，请使用 KmpEasing 或 KmpMotion 中的缓动。",
            ),
        )
    }

    private companion object {
        val EASING_FACTORIES = setOf("CubicBezierEasing", "Easing")
        val BUILT_IN_EASINGS = setOf("FastOutSlowInEasing", "LinearOutSlowInEasing", "FastOutLinearInEasing", "LinearEasing")
        val EASE_CONSTANT = Regex("Ease(In|Out|InOut)?(Sine|Quad|Cubic|Quart|Quint|Expo|Circ|Back|Elastic|Bounce)?")
    }
}
