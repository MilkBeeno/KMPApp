package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedColorTest {
    private val rule = HardcodedColor()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.ui.graphics.Color

        fun sample(color: Color, foreground: Color? = null) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports hex color constructor`() = assertEquals(1, findings("val c = Color(0xFF1457E8)"))

    @Test
    fun `reports component color constructor`() =
        assertEquals(1, findings("val c = Color(red = 1f, green = 0f, blue = 0f)"))

    @Test
    fun `reports fully qualified constructor`() =
        assertEquals(1, findings("val c = androidx.compose.ui.graphics.Color(0xFF000000)"))

    @Test
    fun `reports named color constants`() = assertEquals(2, findings("val a = Color.Red\nval b = Color.White.copy(alpha = 0.5f)"))

    @Test
    fun `reports hsl and hsv factories`() =
        assertEquals(2, findings("val a = Color.hsl(0f, 1f, 0.5f)\nval b = Color.hsv(0f, 1f, 1f)"))

    @Test
    fun `allows semantic and neutral usages`() = assertEquals(
        0,
        findings(
            """
            val a = Color.Transparent
            val b = Color.Unspecified
            val c: Color = color.copy(alpha = 0.4f)
            val d = foreground ?: color
            val e = KmpColors.SolidPair(solid = color, onSolid = color)
            """.trimIndent(),
        ),
    )
}
