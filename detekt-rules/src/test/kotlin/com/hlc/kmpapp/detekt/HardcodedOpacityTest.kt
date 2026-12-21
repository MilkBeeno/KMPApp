package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedOpacityTest {
    private val rule = HardcodedOpacity()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.ui.Modifier
        import androidx.compose.ui.draw.alpha
        import androidx.compose.ui.graphics.Color

        fun sample(enabled: Boolean, pressed: Boolean, color: Color, modifier: Modifier) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports Modifier alpha literal`() = assertEquals(1, findings("val a = modifier.alpha(0.4f)"))

    @Test
    fun `reports named alpha arguments`() = assertEquals(
        2,
        findings("val a = color.copy(alpha = 0.5f)\nval b = modifier.graphicsLayer(alpha = 0.3f)"),
    )

    @Test
    fun `reports alpha assignment in graphicsLayer`() =
        assertEquals(1, findings("val a = modifier.graphicsLayer { alpha = 0.6f }"))

    @Test
    fun `reports literal branches and zero`() = assertEquals(
        3,
        findings(
            """
            val a = modifier.alpha(if (enabled) 1f else 0.4f)
            val b = color.copy(alpha = when { pressed -> 0.12f; else -> 0f })
            """.trimIndent(),
        ),
    )

    @Test
    fun `allows tokens and fully opaque`() = assertEquals(
        0,
        findings(
            """
            val a = modifier.alpha(if (enabled) 1f else KmpOpacity.disabled)
            val b = color.copy(alpha = KmpOpacity.pressed)
            val c = modifier.graphicsLayer { alpha = if (pressed) KmpOpacity.pressed else 1f }
            val d = modifier.alpha(1f)
            val e = modifier.alpha(animatedAlpha)
            """.trimIndent(),
        ),
    )
}
