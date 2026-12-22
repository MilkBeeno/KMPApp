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
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType
import org.jetbrains.kotlin.psi.psiUtil.isPrivate

/**
 * testTag 必须按 `<module>.<screen>.<element>` 命名，三段都是小写字母开头的驼峰，如 `counter.home.incrementButton`。
 *
 * 检查三类位置：
 * - `Modifier.testTag(...)` 的字符串参数，`if` / `when` 的每个分支分别检查；
 * - `semantics { testTag = "..." }` 的赋值；
 * - 名字以 `TestTags` 结尾的 `object`（含其中嵌套的 object）里非 private 属性的字符串初始值，
 *   这是集中定义 tag 的推荐写法；拼 tag 用的前缀等辅助常量写成 private。
 *
 * 带插值的字符串（如 `"counter.history.item$index"`）把插值当作一段字母数字后检查：
 * 前三段必须完整，插值不能再引出第四段。传入变量或常量引用时不检查，由定义处的 `*TestTags` 对象负责。
 */
class TestTagNaming(config: Config = Config.empty) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.Style,
        description = "testTag 必须按 <module>.<screen>.<element> 命名，如 counter.home.incrementButton。",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (callee != TEST_TAG_CALL) return
        expression.valueArguments.firstOrNull()?.getArgumentExpression()?.let(::check)
    }

    override fun visitBinaryExpression(expression: KtBinaryExpression) {
        super.visitBinaryExpression(expression)
        if (expression.operationToken != KtTokens.EQ) return
        val target = (expression.left as? KtNameReferenceExpression)?.getReferencedName()
        if (target == TEST_TAG_CALL) expression.right?.let(::check)
    }

    override fun visitProperty(property: KtProperty) {
        super.visitProperty(property)
        if (property.isPrivate() || !property.isInTagsObject()) return
        property.initializer?.let(::check)
    }

    private fun KtProperty.isInTagsObject(): Boolean =
        generateSequence(getParentOfType<KtObjectDeclaration>(true)) { it.getParentOfType<KtObjectDeclaration>(true) }
            .any { it.name?.endsWith(TAGS_OBJECT_SUFFIX) == true }

    private fun check(value: KtExpression) {
        value.candidateValues()
            .filterIsInstance<KtStringTemplateExpression>()
            .filterNot { it.isValidTag() }
            .forEach { literal ->
                report(
                    CodeSmell(
                        issue,
                        Entity.from(literal),
                        "testTag ${literal.text} 不符合 <module>.<screen>.<element> 命名，如 \"counter.home.incrementButton\"。",
                    ),
                )
            }
    }

    private fun KtStringTemplateExpression.isValidTag(): Boolean {
        val fullyLiteral = entries.all { it is KtLiteralStringTemplateEntry }
        val rendered = entries.joinToString("") { if (it is KtLiteralStringTemplateEntry) it.text else INTERPOLATION }
        return if (fullyLiteral) FULL_TAG.matches(rendered) else TEMPLATED_TAG.matches(rendered)
    }

    private companion object {
        const val TEST_TAG_CALL = "testTag"
        const val TAGS_OBJECT_SUFFIX = "TestTags"
        private const val SEGMENT = "[a-z][a-zA-Z0-9]*"
        private const val INTERPOLATION = "0"
        val FULL_TAG = Regex("^$SEGMENT\\.$SEGMENT\\.$SEGMENT$")
        val TEMPLATED_TAG = Regex("^$SEGMENT\\.$SEGMENT\\.$SEGMENT[^.]*$")
    }
}
