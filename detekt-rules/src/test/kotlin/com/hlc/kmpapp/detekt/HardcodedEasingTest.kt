package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedEasingTest {
    private val rule = HardcodedEasing()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.animation.core.Easing
        import androidx.compose.animation.core.FastOutSlowInEasing
        import androidx.compose.animation.core.tween

        fun sample(easing: Easing) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports cubic bezier and custom easing`() = assertEquals(
        2,
        findings("val a = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)\nval b = Easing { it * it }"),
    )

    @Test
    fun `reports built-in easing constants`() = assertEquals(
        4,
        findings(
            """
            val a = tween<Float>(KmpMotion.fast.durationMillis, easing = FastOutSlowInEasing)
            val b = LinearEasing
            val c = EaseInOut
            val d = androidx.compose.animation.core.EaseOutCubic
            """.trimIndent(),
        ),
    )

    @Test
    fun `ignores imports and allows tokens`() = assertEquals(
        0,
        findings(
            """
            val a = tween<Float>(KmpMotion.default.durationMillis, easing = KmpMotion.default.easing)
            val b = KmpEasing.standard
            val c: Easing = easing
            val easeFactor = 2
            """.trimIndent(),
        ),
    )
}
