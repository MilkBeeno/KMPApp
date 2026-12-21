package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class MaterialThemeAccessTest {
    private val rule = MaterialThemeAccess()

    private fun findings(body: String): Int = rule.lint(
        """
        import androidx.compose.material3.MaterialTheme

        fun sample() {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports color scheme typography and shapes`() = assertEquals(
        3,
        findings(
            """
            val a = MaterialTheme.colorScheme.primary
            val b = MaterialTheme.typography.bodyMedium
            val c = MaterialTheme.shapes.medium
            """.trimIndent(),
        ),
    )

    @Test
    fun `reports fully qualified access`() =
        assertEquals(1, findings("val a = androidx.compose.material3.MaterialTheme.colorScheme.primary"))

    @Test
    fun `allows KmpTheme and the MaterialTheme bridge call`() = assertEquals(
        0,
        findings(
            """
            val a = KmpTheme.colors.text.primary
            val b = KmpTheme.typography.body.md
            MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes) { }
            """.trimIndent(),
        ),
    )
}
