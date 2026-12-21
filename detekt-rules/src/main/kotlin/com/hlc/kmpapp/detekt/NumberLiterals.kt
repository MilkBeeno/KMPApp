package com.hlc.kmpapp.detekt

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPrefixExpression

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
