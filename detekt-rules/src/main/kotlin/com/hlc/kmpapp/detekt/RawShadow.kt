package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtValueArgument

/**
 * 阴影必须用 `Modifier.kmpShadow(KmpTheme.shadows.xxx, shape)`，或使用带阴影的组件（如 `KmpCard(surface = Emphasis)`）。
 *
 * 会报告：
 * - `Modifier.shadow(...)`、`dropShadow(...)`、`innerShadow(...)`
 * - 命名参数 `elevation`、`shadowElevation`、`tonalElevation`（Material 高程模型，与 KMP 阴影 token 观感不同）
 *
 * `kmpShadow` 的实现文件 `designsystem/theme/KmpShadowModifier.kt` 在 detekt 配置里排除。
 */
class RawShadow(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "阴影请使用 Modifier.kmpShadow 与 KmpTheme.shadows，不要直接使用 shadow / elevation。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (callee in SHADOW_MODIFIERS) {
            report(expression, "`${callee}(…)`")
        }
    }

    override fun visitArgument(argument: KtValueArgument) {
        super.visitArgument(argument)
        val name = argument.getArgumentName()?.asName?.asString()
        if (name in ELEVATION_ARGUMENTS) {
            report(argument, "`${argument.text}`")
        }
    }

    private fun report(element: KtElement, what: String) {
        report(
            CodeSmell(
                issue,
                Entity.from(element),
                "绕过阴影 token 的写法 $what，请使用 Modifier.kmpShadow 与 KmpTheme.shadows。",
            ),
        )
    }

    private companion object {
        val SHADOW_MODIFIERS = setOf("shadow", "dropShadow", "innerShadow")
        val ELEVATION_ARGUMENTS = setOf("elevation", "shadowElevation", "tonalElevation")
    }
}
