package io.github.stuartyboarder.kardworkbench.app.common

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.io.File

/** Catches a translation that has drifted from the English strings. */
class TranslationsTest {
    private val notTranslated = setOf("app_name")

    @Test
    fun `french has every string with the same placeholders`() {
        // given
        val english = placeholders("values") - notTranslated

        // when
        val french = placeholders("values-fr")

        // then
        french shouldBe english
    }

    private fun placeholders(folder: String): Map<String, List<String>> =
        Regex("""<string name="(\w+)">(.*?)</string>""")
            .findAll(File("src/commonMain/composeResources/$folder/strings.xml").readText())
            .associate { match ->
                val (name, text) = match.destructured
                name to
                    Regex("""%\d\$[sd]""")
                        .findAll(text)
                        .map { it.value }
                        .sorted()
                        .toList()
            }
}
