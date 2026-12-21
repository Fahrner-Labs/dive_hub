package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `SummaryCard` (K6a, row 6): four uppercase-labelled figures, loading, the calm status and the loud limit notices. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SummaryCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `four figures show uppercase labels, values and units`() {
        render { SummaryCard(Figures) }

        compose.onNodeWithText("MAX DEPTH").assertIsDisplayed()
        compose.onNodeWithText("DURATION").assertIsDisplayed()
        compose.onNodeWithText("WATER").assertIsDisplayed()
        compose.onNodeWithText("GAS USED").assertIsDisplayed()
        compose.onNodeWithText("32.4").assertIsDisplayed()
        compose.onNodeWithText("110").assertIsDisplayed()
        compose.onNodeWithText("bar").assertIsDisplayed()
    }

    @Test
    fun `two columns at phone width`() {
        render { SummaryCard(Figures) }

        val depth = compose.onNodeWithText("MAX DEPTH").getBoundsInRoot()
        val duration = compose.onNodeWithText("DURATION").getBoundsInRoot()
        assertTrue("expected one row: depth=$depth duration=$duration", duration.top < depth.bottom)
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h891dp-xxhdpi")
    fun `two columns at 360 dp`() {
        render { SummaryCard(Figures) }

        val depth = compose.onNodeWithText("MAX DEPTH").getBoundsInRoot()
        val duration = compose.onNodeWithText("DURATION").getBoundsInRoot()
        assertTrue("expected two columns at 360 dp: depth=$depth duration=$duration", duration.top < depth.bottom)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `one column at 320 dp and 200 percent`() {
        render(fontScale = 2f) { SummaryCard(Figures) }

        val depth = compose.onNodeWithText("MAX DEPTH").getBoundsInRoot()
        val duration = compose.onNodeWithText("DURATION").getBoundsInRoot()
        assertTrue("expected stacked figures: depth=$depth duration=$duration", duration.top >= depth.bottom - 0.5.dp)
    }

    @Test
    fun `loading keeps the labels, shows no values and names Loading`() {
        render { SummaryCard(Figures, loading = true) }

        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNodeWithText("MAX DEPTH").assertIsDisplayed()
        compose.onNodeWithText("DURATION").assertIsDisplayed()
        compose.onNodeWithText("32.4").assertDoesNotExist()
        compose.onNodeWithText("110").assertDoesNotExist()
    }

    @Test
    fun `within limits is a calm status figure`() {
        render {
            SummaryCard(
                Figures.take(3),
                status = SummaryStatus.Within("Limits", "Within limits"),
            )
        }

        compose.onNodeWithText("LIMITS").assertIsDisplayed()
        compose.onNodeWithText("Within limits").assertIsDisplayed()
        compose.onNodeWithText("Limit near").assertDoesNotExist()
    }

    @Test
    fun `within limits replaces the fourth figure`() {
        render {
            SummaryCard(Figures, status = SummaryStatus.Within("Limits", "Within limits"))
        }

        compose.onNodeWithText("110").assertDoesNotExist()
        compose.onNodeWithText("Within limits").assertIsDisplayed()
    }

    @Test
    fun `a near limit is a loud warning`() {
        render {
            SummaryCard(
                Figures,
                status = SummaryStatus.Near("Limit near", "38.2 of your 40 m depth limit (95 %)."),
            )
        }

        compose.onNodeWithText("Limit near").assertIsDisplayed()
        compose.onNodeWithText("38.2 of your 40 m depth limit (95 %).").assertIsDisplayed()
    }

    @Test
    fun `an exceeded limit is a loud alert`() {
        render {
            SummaryCard(
                Figures.map { if (it.label == "Max depth") it.copy(value = "41.2") else it },
                status = SummaryStatus.Over("Limit exceeded", "41.2 m is deeper than your 40 m limit."),
            )
        }

        compose.onNodeWithText("Limit exceeded")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
        compose.onNodeWithText("41.2 m is deeper than your 40 m limit.").assertIsDisplayed()
    }

    private fun render(fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.padding(14.dp)) { content() }
                    }
                }
            }
        }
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
