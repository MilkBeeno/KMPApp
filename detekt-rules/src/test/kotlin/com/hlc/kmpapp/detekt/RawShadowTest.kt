package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class RawShadowTest {
    private val rule = RawShadow()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.ui.Modifier

        fun sample(modifier: Modifier, shape: Shape, depth: Dp) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports shadow modifiers`() = assertEquals(
        3,
        findings(
            "val a = modifier.shadow(depth, shape)\nval b = modifier.dropShadow(shape) { }\nval c = modifier.innerShadow(shape) { }",
        ),
    )

    @Test
    fun `reports elevation arguments`() = assertEquals(
        3,
        findings(
            """
            val a = Surface(shadowElevation = depth) { }
            val b = Surface(tonalElevation = depth) { }
            val c = Card(elevation = CardDefaults.cardElevation()) { }
            """.trimIndent(),
        ),
    )

    @Test
    fun `allows kmp shadow`() = assertEquals(
        0,
        findings(
            """
            val a = modifier.kmpShadow(KmpTheme.shadows.card, shape)
            val b = KmpCard(surface = KmpCardSurface.Emphasis) { }
            val c = KmpTheme.shadows.popover
            """.trimIndent(),
        ),
    )
}
