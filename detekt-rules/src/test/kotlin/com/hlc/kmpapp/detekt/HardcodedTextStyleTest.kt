package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedTextStyleTest {
    private val rule = HardcodedTextStyle()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.ui.text.TextStyle
        import androidx.compose.ui.text.font.FontFamily
        import androidx.compose.ui.text.font.FontWeight

        fun sample(style: TextStyle) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports TextStyle and FontWeight constructors`() =
        assertEquals(2, findings("val a = TextStyle(fontSize = size)\nval b = FontWeight(600)"))

    @Test
    fun `reports FontWeight constants`() =
        assertEquals(2, findings("val a = style.copy(fontWeight = FontWeight.Bold)\nval b = FontWeight.W500"))

    @Test
    fun `reports fully qualified constants`() =
        assertEquals(1, findings("val a = androidx.compose.ui.text.font.FontWeight.Bold"))

    @Test
    fun `reports generic font families`() =
        assertEquals(2, findings("val a = FontFamily.Monospace\nval b = style.copy(fontFamily = FontFamily.Serif)"))

    @Test
    fun `allows typography tokens and loaded fonts`() = assertEquals(
        0,
        findings(
            """
            val a = KmpTheme.typography.title.md
            val b = FontFamily(Font(Res.font.din_regular))
            val c = KmpFontFamilies(financial = b)
            val d: FontWeight? = style.fontWeight
            """.trimIndent(),
        ),
    )
}
