package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.TestConfig
import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class HardcodedUiTextTest {
    private fun findings(body: String, rule: HardcodedUiText = HardcodedUiText()): Int = rule.lint(
        """
        fun sample(count: Int, name: String, enabled: Boolean) {
            $body
        }
        """.trimIndent(),
    ).size

    @Test
    fun `reports first argument of text composables`() = assertEquals(
        3,
        findings("Text(\"Hello\")\nActionButton(\"Save\", onClick = {})\nStatusPill(\"New\", tone)"),
    )

    @Test
    fun `reports text parameters and templates with words`() = assertEquals(
        3,
        findings(
            """
            Icon(icon, contentDescription = "Close")
            ActionButton(label = "Hi ${'$'}name", onClick = {})
            Text(text = "Clicked ${'$'}count times")
            """.trimIndent(),
        ),
    )

    @Test
    fun `reports each literal branch`() = assertEquals(2, findings("Text(if (enabled) \"On\" else \"Off\")"))

    @Test
    fun `allows resources and non-text literals`() = assertEquals(
        0,
        findings(
            """
            Text(stringResource(Res.string.home_ready))
            Text("${'$'}count")
            Text("")
            ActionButton(label = "${'$'}{name} / ${'$'}{count}", onClick = {})
            Text(name)
            HomeScreen(platform = "Android 13")
            Icon(icon, contentDescription = null)
            """.trimIndent(),
        ),
    )

    @Test
    fun `honours configured composables and parameters`() {
        val rule = HardcodedUiText(
            TestConfig("textComposables" to listOf("Banner"), "textParameters" to listOf("hint")),
        )
        assertEquals(2, findings("Banner(\"Hello\")\nField(hint = \"Email\")\nText(\"Ignored\")", rule))
    }
}
