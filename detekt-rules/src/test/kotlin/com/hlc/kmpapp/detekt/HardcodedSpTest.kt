package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedSpTest {
    private val rule = HardcodedSp()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.ui.unit.TextUnit
        import androidx.compose.ui.unit.sp

        fun sample(size: Int, style: TextStyle) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports integer and decimal literals`() = assertEquals(2, findings("val a = 16.sp\nval b = 0.5.sp"))

    @Test
    fun `reports signed letter spacing and em`() = assertEquals(2, findings("val a = (-0.2).sp\nval b = 1.2.em"))

    @Test
    fun `reports literal inside copy`() = assertEquals(1, findings("val a = style.copy(fontSize = 18.sp)"))

    @Test
    fun `reports TextUnit constructor`() = assertEquals(1, findings("val a = TextUnit(16f, TextUnitType.Sp)"))

    @Test
    fun `allows typography and computed values`() = assertEquals(
        0,
        findings(
            """
            val a = KmpTheme.typography.body.md
            val b = size.sp
            val c = TextUnit.Unspecified
            val d: TextUnit = style.fontSize
            val e = style.fontSize * 1.5f
            """.trimIndent(),
        ),
    )
}
