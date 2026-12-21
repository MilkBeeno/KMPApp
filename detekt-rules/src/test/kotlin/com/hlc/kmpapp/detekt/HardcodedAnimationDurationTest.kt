package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedAnimationDurationTest {
    private val rule = HardcodedAnimationDuration()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.animation.core.tween

        fun sample(expanded: Boolean, duration: Int) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports positional tween duration`() =
        assertEquals(2, findings("val a = tween<Float>(300)\nval b = TweenSpec<Float>(150, easing = KmpEasing.standard)"))

    @Test
    fun `reports named durationMillis once`() =
        assertEquals(2, findings("val a = tween<Float>(durationMillis = 300)\nval b = fadeIn(tween(durationMillis = 0))"))

    @Test
    fun `reports keyframes assignment`() =
        assertEquals(1, findings("val a = keyframes<Float> { durationMillis = 500 }"))

    @Test
    fun `reports literal branches`() =
        assertEquals(2, findings("val a = tween<Float>(if (expanded) 300 else 150)"))

    @Test
    fun `allows motion tokens and variables`() = assertEquals(
        0,
        findings(
            """
            val a = tween<Float>(KmpMotion.default.durationMillis, easing = KmpMotion.default.easing)
            val b = tween<Float>(durationMillis = KmpMotion.Overlay.enter.durationMillis)
            val c = tween<Float>(duration)
            val d = tween<Float>(KmpMotion.fast.durationMillis, delayMillis = 50)
            val e = keyframes<Float> { durationMillis = KmpMotion.slow.durationMillis }
            """.trimIndent(),
        ),
    )
}
