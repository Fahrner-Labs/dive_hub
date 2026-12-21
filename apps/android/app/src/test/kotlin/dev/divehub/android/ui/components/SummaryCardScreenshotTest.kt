package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** SummaryCard states from the kit sheet (K6a, row 6): figures, loading, within, near, over; light, dark, 2× German. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SummaryCardScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h1080dp-xxhdpi")
    fun `summary card states in light`() {
        render(darkTheme = false) { SummaryCardSpecimen() }
        assertOverNoticeFits()
        capture("summary_card_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h1080dp-night-xxhdpi")
    fun `summary card states in dark`() {
        render(darkTheme = true) { SummaryCardSpecimen() }
        assertOverNoticeFits()
        capture("summary_card_states_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `summary card at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) {
            SummaryCard(
                listOf(
                    SummaryFigure("Max. Tiefe", "32,4", "m"),
                    SummaryFigure("Dauer", "48", "min"),
                    SummaryFigure("Wasser", "27", "°C"),
                    SummaryFigure("Gasverbrauch", "110", "bar"),
                ),
                modifier = Modifier.padding(horizontal = 14.dp),
            )
        }
        capture("summary_card_narrow_2x_de_light.png")
    }

    @Composable
    private fun SummaryCardSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SummaryCard(Figures)
            SummaryCard(
                Figures.take(3),
                status = SummaryStatus.Within("Limits", "Within limits"),
            )
            SummaryCard(
                Figures.map { if (it.label == "Max depth") it.copy(value = "38.2") else it },
                status = SummaryStatus.Near("Limit near", "38.2 of your 40 m depth limit (95 %)."),
            )
            SummaryCard(
                Figures.map { if (it.label == "Max depth") it.copy(value = "41.2") else it },
                status = SummaryStatus.Over("Limit exceeded", "41.2 m is deeper than your 40 m limit."),
            )
            SummaryCard(Figures, loading = true)
        }
    }

    private fun render(darkTheme: Boolean, fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
                }
            }
        }
    }

    private fun assertOverNoticeFits() {
        val root = compose.onRoot().getBoundsInRoot()
        listOf(
            "Limit exceeded",
            "41.2 m is deeper than your 40 m limit.",
        ).forEach { text ->
            val bounds = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
            assertTrue(
                "expected \"$text\" inside the canvas: $bounds in $root",
                bounds.top >= 0.dp && bounds.bottom <= root.bottom + 0.5.dp,
            )
            assertTrue("expected \"$text\" to have room: $bounds", bounds.bottom - bounds.top >= 12.dp)
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }

    private companion object {
        val Figures = listOf(
            SummaryFigure("Max depth", "32.4", "m"),
            SummaryFigure("Duration", "48", "min"),
            SummaryFigure("Water", "27", "°C"),
            SummaryFigure("Gas used", "110", "bar"),
        )
    }
}
