package dev.divehub.android

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringUnitSpacingTest {
    @Test
    fun `no number and its unit are separated by a plain space`() {
        val numberAndUnit = Regex(
            """(?:\d|%[0-9]+[$][sd]) """ +
                """(?:${unitPatterns()})""" +
                """(?![A-Za-z])""",
        )
        val failures = LOCALES.flatMap { locale ->
            entries(locale).flatMap { (name, text) ->
                numberAndUnit.findAll(text).map { match ->
                    "$locale/strings.xml $name: '${match.value}'"
                }
            }
        }

        assertTrue(
            "a number and its unit must use a no-break space (&#160;):\n${failures.joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    @Test
    fun `no user-visible string writes ppO2 without the subscript`() {
        val failures = LOCALES.flatMap { locale ->
            entries(locale)
                .filter { (_, text) -> text.contains("ppO2") }
                .map { (name, _) -> "$locale/strings.xml $name" }
        }

        assertTrue(
            "ppO2 is written with the subscript (ppO₂, U+2082):\n${failures.joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    @Test
    fun `no number placeholder and its unit placeholder are separated by a plain space`() {
        val failures = LOCALES.flatMap { locale ->
            val byName = entries(locale).toMap()
            NUMBER_AND_UNIT_PLACEHOLDERS.flatMap { (name, pairs) ->
                val text = byName.getValue(name)
                pairs.mapNotNull { (number, unit) ->
                    val pair = "%${number}\$s %${unit}\$s"
                    if (text.contains(pair)) "$locale/strings.xml $name: '$pair'" else null
                }
            }
        }

        assertTrue(
            "a number placeholder and its unit placeholder must use a no-break space (&#160;):\n${failures.joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    private fun entries(locale: String): List<Pair<String, String>> {
        val file = File(mainDir(), "res/$locale/strings.xml")
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        return listOf("string", "item").flatMap { tag ->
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
    }

    private fun unitPatterns(): String {
        val unitResources = LOCALES
            .flatMap { entries(it) }
            .filter { (name, _) -> name.startsWith("tools_unit_") }
            .map { (_, text) -> text }
            .filter { it.isNotBlank() && it != "%" }
        val units = (BASE_UNITS + unitResources)
            .distinct()
            .sortedByDescending { it.length }
            .map { Regex.escape(it) }
        return (units + """%%|%(?![0-9$])""").joinToString("|")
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
        val BASE_UNITS = listOf(
            "m/min", "ft/min", "kg/m³", "Min.", "Std.", "m", "ft", "bar", "psi", "min", "h",
            "l/min", "L/min", "l", "L", "mm", "kg", "lb", "°C", "°F",
        )
        val NUMBER_AND_UNIT_PLACEHOLDERS = mapOf(
            "tools_plan_assumed_rates" to listOf(1 to 2, 4 to 5),
        )
    }
}
