package dev.divehub.android

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringUnitSpacingTest {
    @Test
    fun `no number and its unit are separated by a plain space`() {
        val failures = LOCALES.flatMap { locale ->
            val file = File(mainDir(), "res/$locale/strings.xml")
            val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            val entries = listOf("string", "item").flatMap { tag ->
                val nodes = document.getElementsByTagName(tag)
                (0 until nodes.length).map { index ->
                    val element = nodes.item(index) as Element
                    val name = if (tag == "string") {
                        element.getAttribute("name")
                    } else {
                        val parent = element.parentNode as Element
                        "${parent.getAttribute("name")}/${element.getAttribute("quantity")}"
                    }
                    name to element.textContent
                }
            }
            entries.flatMap { (name, text) ->
                NUMBER_AND_UNIT.findAll(text).map { match ->
                    "$locale/strings.xml $name: '${match.value}'"
                }
            }
        }

        assertTrue(
            "a number and its unit must use a no-break space (&#160;):\n${failures.joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    private fun mainDir(): File {
        val candidates = listOf("src/main", "app/src/main", "apps/android/app/src/main")
        val dirs = generateSequence(File("").absoluteFile) { it.parentFile }.flatMap { dir ->
            candidates.asSequence().map { File(dir, it) }
        }
        return dirs.firstOrNull { File(it, "res/values/strings.xml").isFile }
            ?: error("cannot find apps/android/app/src/main from ${File("").absoluteFile}")
    }

    private companion object {
        val LOCALES = listOf("values", "values-de")
        val NUMBER_AND_UNIT = Regex(
            """(?:\d|%[0-9]+[$][sd]) """ +
                """(?:m/min|ft/min|kg/m³|Min\.|Std\.|m|ft|bar|psi|min|h|l/min|L/min|l|L|mm|kg|lb|°C|°F|%%|%(?![0-9$]))""" +
                """(?![A-Za-z])""",
        )
    }
}
