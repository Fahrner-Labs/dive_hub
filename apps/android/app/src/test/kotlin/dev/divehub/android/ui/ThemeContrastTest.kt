package dev.divehub.android.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.2 AA contrast for every colour pair in the approved kit, in both schemes (FAH-752): text at least 4.5:1,
 * non-text (icons, lines, boundaries) at least 3:1. Reads the Android tokens themselves, so a palette edit is checked
 * without a second copy of the colours.
 */
class ThemeContrastTest {
    private class PairCase(
        val what: String,
        val minimum: Double,
        val foreground: (DiveHubPalette) -> Color,
        val background: (DiveHubPalette) -> Color,
    )

    private fun text(what: String, fg: (DiveHubPalette) -> Color, bg: (DiveHubPalette) -> Color) =
        PairCase(what, 4.5, fg, bg)

    private fun nonText(what: String, fg: (DiveHubPalette) -> Color, bg: (DiveHubPalette) -> Color) =
        PairCase(what, 3.0, fg, bg)

    private val pairs = listOf(
        text("Body text on a tile", { it.text }, { it.card }),
        text("Body text on the screen background", { it.text }, { it.background }),
        text("Labels and secondary text on a tile", { it.muted }, { it.card }),
        text("Secondary text on the screen background", { it.muted }, { it.background }),
        text("Action text on a tile", { it.accent }, { it.card }),
        text("Action text on the screen background", { it.accent }, { it.background }),
        text("Text on a solid action", { it.onAccent }, { it.accent }),
        text("Text on the ink button", { it.onInk }, { it.text }),
        text("Text on a danger button", { it.onDanger }, { it.danger }),
        text("Disabled text on the disabled fill", { it.disabledFg }, { it.disabledBg }),
        text("Body text inside an info notice", { it.text }, { it.infoBg }),
        text("Info notice title", { it.info }, { it.infoBg }),
        text("Body text inside a good notice", { it.text }, { it.goodBg }),
        text("Good notice title", { it.good }, { it.goodBg }),
        text("Body text inside a warning notice", { it.text }, { it.warnBg }),
        text("Warning notice title", { it.warn }, { it.warnBg }),
        text("Body text inside a danger notice", { it.text }, { it.dangerBg }),
        text("Danger notice title", { it.danger }, { it.dangerBg }),
        text("Body text in the loud warning element", { it.text }, { it.warnBgLoud }),
        text("Warning title in the loud warning element", { it.warn }, { it.warnBgLoud }),
        text("Body text in the loud danger element", { it.text }, { it.dangerBgLoud }),
        text("Danger title in the loud danger element", { it.danger }, { it.dangerBgLoud }),
        text("Danger text on a tile", { it.danger }, { it.card }),
        text("Good text on a tile", { it.good }, { it.card }),
        text("Text on a selected control's soft accent", { it.text }, { it.accentSoft }),
        text("Body text on a sunken box", { it.text }, { it.sunken }),
        text("Muted text on a sunken box", { it.muted }, { it.sunken }),

        nonText("Action outline on a tile", { it.accent }, { it.card }),
        nonText("Input boundary on a tile", { it.borderStrong }, { it.card }),
        nonText("Input boundary on the screen background", { it.borderStrong }, { it.background }),
        nonText("Input boundary on a sunken box", { it.borderStrong }, { it.sunken }),
        nonText("Focus ring on a tile", { it.focus }, { it.card }),
        nonText("Focus ring on the screen background", { it.focus }, { it.background }),
        nonText("Data line on a tile", { it.data }, { it.card }),
        nonText("Data line on the screen background", { it.data }, { it.background }),
        nonText("Info icon on a tile", { it.info }, { it.card }),
        nonText("Good icon on a tile", { it.good }, { it.card }),
        nonText("Warning icon and limit line on a tile", { it.warn }, { it.card }),
        nonText("Danger icon on a tile", { it.danger }, { it.card }),
        nonText("Danger icon on the screen background", { it.danger }, { it.background }),
        nonText("Disabled boundary on a tile", { it.disabledFg }, { it.card }),
        nonText("Ascent band 4-9 m/min on a tile", { it.ascent1 }, { it.card }),
        nonText("Ascent band 9-18 m/min on a tile", { it.ascent2 }, { it.card }),
        nonText("Ascent band above 18 m/min on a tile", { it.ascent3 }, { it.card }),
    )

    @Test
    fun `every kit colour pair meets WCAG 2_2 AA in the light theme`() {
        assertPairs("light", LightPalette)
    }

    @Test
    fun `every kit colour pair meets WCAG 2_2 AA in the dark theme`() {
        assertPairs("dark", DarkPalette)
    }

    @Test
    fun `the disabled filter tint differs visibly from the enabled one in both themes`() {
        // The Logbook filter icon is `text` (onBackground) enabled and `disabledFg` disabled (FAH-1028).
        for ((scheme, palette) in listOf("light" to LightPalette, "dark" to DarkPalette)) {
            assertTrue("$scheme: disabledFg equals the enabled tint", palette.disabledFg != palette.text)
            val ratio = contrast(palette.disabledFg, palette.text)
            assertTrue("$scheme: disabled and enabled tints are only %.2f:1 apart".format(ratio), ratio >= 1.5)
        }
    }

    private fun assertPairs(scheme: String, palette: DiveHubPalette) {
        val failures = pairs.mapNotNull { case ->
            val ratio = contrast(case.foreground(palette), case.background(palette))
            if (ratio >= case.minimum) null else "$scheme: ${case.what} is %.2f:1, needs %.1f:1".format(ratio, case.minimum)
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val first = luminance(a)
        val second = luminance(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }
}
