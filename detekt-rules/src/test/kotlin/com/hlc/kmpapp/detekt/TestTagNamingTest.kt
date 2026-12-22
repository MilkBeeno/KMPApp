package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class TestTagNamingTest {
    private fun findings(code: String): Int = TestTagNaming().lint(code.trimIndent()).size

    private fun inFunction(body: String): Int = findings(
        """
        fun sample(index: Int, enabled: Boolean) {
            $body
        }
        """,
    )

    @Test
    fun `allows three camel case segments`() = assertEquals(
        0,
        inFunction(
            """
            Modifier.testTag("counter.home.incrementButton")
            Modifier.testTag("ds.gallery.back")
            Modifier.testTag(CounterTestTags.Increment)
            """.trimIndent(),
        ),
    )

    @Test
    fun `reports malformed literals`() = assertEquals(
        5,
        inFunction(
            """
            Modifier.testTag("incrementButton")
            Modifier.testTag("counter.incrementButton")
            Modifier.testTag("Counter.Home.Increment")
            Modifier.testTag("counter.home.increment_button")
            Modifier.testTag("counter.home.increment.extra")
            """.trimIndent(),
        ),
    )

    @Test
    fun `checks each branch`() = assertEquals(
        1,
        inFunction("Modifier.testTag(if (enabled) \"counter.home.on\" else \"off\")"),
    )

    @Test
    fun `checks templates with interpolation as one segment`() = assertEquals(
        2,
        inFunction(
            """
            Modifier.testTag("counter.history.item${'$'}index")
            Modifier.testTag("counter.history.item-${'$'}index")
            Modifier.testTag("item${'$'}index")
            Modifier.testTag("counter.home.button.${'$'}index")
            """.trimIndent(),
        ),
    )

    @Test
    fun `checks semantics assignments`() = assertEquals(
        1,
        inFunction(
            """
            Modifier.semantics { testTag = "counter.home.title" }
            Modifier.semantics { testTag = "title" }
            """.trimIndent(),
        ),
    )

    @Test
    fun `checks properties of test tag objects only`() = assertEquals(
        2,
        findings(
            """
            object CounterTestTags {
                private const val Prefix = "counter.home"
                const val Increment = "counter.home.incrementButton"
                const val Reset = "reset"
                object History {
                    const val Item = "history"
                }
            }
            object Strings {
                const val Title = "not a tag"
            }
            """,
        ),
    )
}
