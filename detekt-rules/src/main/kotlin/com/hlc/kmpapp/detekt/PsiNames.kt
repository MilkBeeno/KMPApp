package com.hlc.kmpapp.detekt

import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression

/** 引用的简单名：`FontWeight` 和全限定的 `androidx.compose.ui.text.font.FontWeight` 都返回 `FontWeight`。 */
internal fun KtExpression.simpleName(): String? = when (this) {
    is KtNameReferenceExpression -> getReferencedName()
    is KtDotQualifiedExpression -> (selectorExpression as? KtNameReferenceExpression)?.getReferencedName()
    else -> null
}
