package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedDpTest {
    private val rule = HardcodedDp()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.ui.unit.Dp
        import androidx.compose.ui.unit.dp

        fun sample(count: Int, size: Dp) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports integer and decimal literals`() = assertEquals(2, findings("val a = 16.dp\nval b = 0.5.dp"))

    @Test
    fun `reports zero`() = assertEquals(1, findings("val a = size > 0.dp"))

    @Test
    fun `reports signed and parenthesized literals`() = assertEquals(2, findings("val a = -4.dp\nval b = (8).dp"))

    @Test
    fun `leaves corner shape arguments to HardcodedCornerRadius`() =
        assertEquals(1, findings("val a = RoundedCornerShape(8.dp)\nval b = Modifier.padding(8.dp)"))

    @Test
    fun `reports Dp constructor`() = assertEquals(1, findings("val a = Dp(16f)"))

    @Test
    fun `allows tokens and computed values`() = assertEquals(
        0,
        findings(
            """
            val a = KmpSpace.Stack.md
            val b = count.dp
            val c = (count * 2).dp
            val d = Dp.Unspecified
            val e = Dp.Hairline
            val f: Dp = size
            val g = size * 2
            """.trimIndent(),
        ),
    )
}
