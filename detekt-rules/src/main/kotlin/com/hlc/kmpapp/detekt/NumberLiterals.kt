package com.hlc.kmpapp.detekt

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPrefixExpression
import org.jetbrains.kotlin.psi.KtWhenExpression

private val SIGNS = setOf(KtTokens.MINUS, KtTokens.PLUS)

/** `16`、`0.5`、`16f`、`-4`、`(8)` 这类纯数字字面量。 */
internal fun KtExpression.isNumberLiteral(): Boolean = when (this) {
    is KtConstantExpression -> true
    is KtParenthesizedExpression -> expression?.isNumberLiteral() == true
    is KtPrefixExpression -> operationToken in SIGNS && baseExpression?.isNumberLiteral() == true
    else -> false
}

/** 数字字面量的值；不是数字字面量时返回 null。 */
internal fun KtExpression.numberValue(): Double? = when (this) {
    is KtConstantExpression -> text.replace("_", "").trimEnd('f', 'F', 'L').toDoubleOrNull()
    is KtParenthesizedExpression -> expression?.numberValue()
    is KtPrefixExpression -> baseExpression?.numberValue()?.let { if (operationToken == KtTokens.MINUS) -it else it }
    else -> null
}

/** 表达式最终可能取到的值：拆开括号、代码块，以及 `if` / `when` 的各个分支。 */
internal fun KtExpression.candidateValues(): List<KtExpression> = when (this) {
    is KtParenthesizedExpression -> expression?.candidateValues().orEmpty()
    is KtBlockExpression -> statements.lastOrNull()?.candidateValues().orEmpty()
    is KtIfExpression -> listOfNotNull(then, `else`).flatMap { it.candidateValues() }
    is KtWhenExpression -> entries.mapNotNull { it.expression }.flatMap { it.candidateValues() }
    else -> listOf(this)
}
