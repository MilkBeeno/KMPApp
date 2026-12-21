package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedCornerRadiusTest {
    private val rule = HardcodedCornerRadius()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.foundation.shape.RoundedCornerShape
        import androidx.compose.ui.unit.Dp
        import androidx.compose.ui.unit.dp

        fun sample(radius: Dp) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports percent and pixel radius`() = assertEquals(
        3,
        findings("val a = RoundedCornerShape(50)\nval b = RoundedCornerShape(percent = 50)\nval c = RoundedCornerShape(16f)"),
    )

    @Test
    fun `reports dp radius once per call`() = assertEquals(
        2,
        findings("val a = RoundedCornerShape(8.dp)\nval b = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)"),
    )

    @Test
    fun `reports cut corners and corner size`() =
        assertEquals(2, findings("val a = CutCornerShape(4.dp)\nval b = CornerSize(0)"))

    @Test
    fun `allows radius tokens and variables`() = assertEquals(
        0,
        findings(
            """
            val a = RoundedCornerShape(KmpRadius.md)
            val b = RoundedCornerShape(topStart = KmpRadius.sheet, topEnd = KmpRadius.sheet)
            val c = RoundedCornerShape(radius)
            val d = CircleShape
            val e = RectangleShape
            """.trimIndent(),
        ),
    )
}
