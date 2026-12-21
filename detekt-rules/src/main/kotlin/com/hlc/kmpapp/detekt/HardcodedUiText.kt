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
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtValueArgument

/**
 * 禁止写死界面文案，文案必须放在 `composeResources/values/strings.xml`，用 `stringResource(Res.string.xxx)` 读取。
 *
 * 检查两类位置，`if` / `when` 的每个分支分别检查：
 * - `textComposables` 中组件的第一个位置参数，如 `Text("Hello")`、`ActionButton("Save", …)`
 * - 任意调用里 `textParameters` 中的命名参数，如 `label = "Save"`、`contentDescription = "Close"`
 *
 * 只有字符串里写死的部分含字母时才报告：`"$count"`、`"${a} / ${b}"`、`""` 不算文案。
 * 两个列表都可在 detekt 配置中覆盖，新增带文案参数的组件时补充即可。
 */
class HardcodedUiText(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "禁止写死界面文案，请放到 strings.xml 并用 stringResource 读取。",
        debt = Debt.FIVE_MINS,
    )

    private val textComposables: Set<String> by lazy {
        valueOrDefault(TEXT_COMPOSABLES_KEY, DEFAULT_TEXT_COMPOSABLES).toSet()
    }

    private val textParameters: Set<String> by lazy {
        valueOrDefault(TEXT_PARAMETERS_KEY, DEFAULT_TEXT_PARAMETERS).toSet()
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (callee !in textComposables) return
        val first = expression.valueArguments.firstOrNull() ?: return
        if (!first.isNamed()) {
            first.getArgumentExpression()?.let(::check)
        }
    }

    override fun visitArgument(argument: KtValueArgument) {
        super.visitArgument(argument)
        if (argument.getArgumentName()?.asName?.asString() in textParameters) {
            argument.getArgumentExpression()?.let(::check)
        }
    }

    private fun check(value: KtExpression) {
        value.candidateValues()
            .filterIsInstance<KtStringTemplateExpression>()
            .filter { it.hasWrittenText() }
            .forEach { literal ->
                report(
                    CodeSmell(
                        issue,
                        Entity.from(literal),
                        "写死的界面文案 ${literal.text}，请放到 strings.xml 并用 stringResource 读取。",
                    ),
                )
            }
    }

    /** 字符串中直接写出的部分（不含插值）是否包含字母。 */
    private fun KtStringTemplateExpression.hasWrittenText(): Boolean =
        entries.filterIsInstance<KtLiteralStringTemplateEntry>().any { entry -> entry.text.any(Char::isLetter) }

    private companion object {
        const val TEXT_COMPOSABLES_KEY = "textComposables"
        const val TEXT_PARAMETERS_KEY = "textParameters"
        val DEFAULT_TEXT_COMPOSABLES = listOf("Text", "BasicText", "ActionButton", "StatusPill")
        val DEFAULT_TEXT_PARAMETERS = listOf("text", "label", "contentDescription", "loadingLabel", "title", "placeholder")
    }
}
