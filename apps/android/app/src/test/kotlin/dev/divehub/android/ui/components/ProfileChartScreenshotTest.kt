package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.RecordingSamplesViewSeriesItem
import dev.divehub.shared.dive.ProfileSummary
import dev.divehub.shared.dive.SurfaceBand
import dev.divehub.shared.dive.summarize
import dev.divehub.shared.logbook.AscentBand
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The K9 profile tile states: the limit reference (warning), surface break band, warm ascent bands and tank readout. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ProfileChartScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `profile chart in the light theme`() {
        render(darkTheme = false)
        capture("profile_chart_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `profile chart in the dark theme`() {
        render(darkTheme = true)
        capture("profile_chart_dark.png")
    }

    private fun render(darkTheme: Boolean) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.padding(14.dp)) {
                        ProfileChart(
                            title = "Depth profile",
                            depth = Depth,
                            temperature = Temperature,
                            tanks = listOf(ProfileTank("EAN32, 12 L", Pressure)),
                            summary = Summary,
                            summaryText = "Deepest point 30.0 m after 2 min; 5 min in total. Water 18 °C – 22 °C.",
                            bands = listOf(SurfaceBand(0.2, 0.4)),
                            ascentBands = listOf(AscentBand(120.0, 240.0, 1), AscentBand(240.0, 300.0, 3)),
                            reference = ProfileReference(24.0, "Limit 24 m", ProfileReferenceLevel.Warning),
                            surfaceBreaks = listOf(60.0),
                            locale = Locale.US,
                            imperial = false,
                        )
                    }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }

    private companion object {
        private val offsets = listOf(0, 60_000, 120_000, 240_000, 300_000)
        private val Depth = RecordingSamplesViewSeriesItem("depth", offsets, listOf(0.0, 10.0, 30.0, 20.0, 0.0))
        private val Temperature =
            RecordingSamplesViewSeriesItem("temperature", offsets, listOf(20.0, 20.0, 18.0, 18.0, 22.0))
        private val Pressure =
            RecordingSamplesViewSeriesItem("tankPressure", offsets, listOf(200.0, 180.0, 150.0, 120.0, 50.0))
        private val Summary: ProfileSummary = summarize(Depth, Temperature)!!
    }
}
