package com.hlc.kmpapp.detekt

import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.KtValueArgumentList

/** 用来构造圆角的 Compose API。 */
internal val CORNER_SHAPE_FACTORIES = setOf(
    "RoundedCornerShape",
    "AbsoluteRoundedCornerShape",
    "CutCornerShape",
    "AbsoluteCutCornerShape",
    "CornerSize",
)

internal fun KtCallExpression.isCornerShapeCall(): Boolean =
    (calleeExpression as? KtNameReferenceExpression)?.getReferencedName() in CORNER_SHAPE_FACTORIES

/** 该表达式直接作为圆角构造调用的参数，如 `RoundedCornerShape(8.dp)` 里的 `8.dp`。 */
internal fun KtExpression.isCornerShapeArgument(): Boolean {
    val argument = parent as? KtValueArgument ?: return false
    val call = (argument.parent as? KtValueArgumentList)?.parent as? KtCallExpression ?: return false
    return call.isCornerShapeCall()
}
