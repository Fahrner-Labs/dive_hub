package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.RecordingSamplesViewSeriesItem
import dev.divehub.shared.dive.ProfileSummary
import dev.divehub.shared.dive.summarize
import dev.divehub.shared.logbook.AscentBand
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `ProfileChart` (K9, row 15): the profile tile, its reference line, readout, text summary and table. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ProfileChartTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the default readout names the deepest point and when, with the summary text`() {
        render()

        compose.onNodeWithText("Depth profile").assertIsDisplayed()
        compose.onNodeWithText("Deepest point").assertIsDisplayed()
        compose.onNodeWithText("30.0\u00A0m").assertIsDisplayed()
        compose.onNodeWithText("after").assertIsDisplayed()
        compose.onNodeWithText("3\u00A0min").assertIsDisplayed()
        compose.onNodeWithText(SummaryText).assertIsDisplayed()
        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription(SummaryText, substring = true))
    }

    @Test
    fun `scrubbing reads time, depth, temperature and tank pressure instead of the default figures`() {
        render(tankLabel = "EAN32, 12 L")

        compose.onNodeWithTag("dive_profile_chart")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(2f / 3f) }

        compose.onNodeWithText("Time").assertIsDisplayed()
        compose.onNodeWithText("3:20").assertIsDisplayed()
        compose.onNodeWithText("Depth").assertIsDisplayed()
        compose.onNodeWithText("30.0\u00A0m").assertIsDisplayed()
        compose.onNodeWithText("Temperature").assertIsDisplayed()
        compose.onNodeWithText("18\u00A0°C").assertIsDisplayed()
        compose.onNodeWithText("EAN32, 12 L").assertIsDisplayed()
        compose.onNodeWithText("150\u00A0bar").assertIsDisplayed()
        compose.onNodeWithText("Deepest point").assertDoesNotExist()
    }

    @Test
    fun `a reference line is named in the chart description`() {
        render(reference = ProfileReference(20.0, "Limit 20 m", ProfileReferenceLevel.Warning))

        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription("Limit 20 m", substring = true))
    }

    @Test
    fun `ascent bands render warm without changing the text`() {
        render(
            ascentBands = listOf(
                AscentBand(0.0, 100.0, 1),
                AscentBand(200.0, 300.0, 3),
            ),
        )

        compose.onNodeWithText("Deepest point").assertIsDisplayed()
        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription(SummaryText, substring = true))
    }

    @Test
    fun `the table toggle adds the minute rows`() {
        render()

        compose.onNodeWithText("Profile as a table").performClick()

        compose.onNodeWithTag("dive_profile_table").assertIsDisplayed()
        compose.onNodeWithText("Tank pressure").assertIsDisplayed()
    }

    private fun render(
        tankLabel: String = "Tank pressure",
        reference: ProfileReference? = ProfileReference(20.0, "Average 20.0 m"),
        ascentBands: List<AscentBand> = emptyList(),
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.padding(14.dp)) {
                        ProfileChart(
                            title = "Depth profile",
                            depth = Depth,
                            temperature = Temperature,
                            tanks = listOf(ProfileTank(tankLabel, Pressure)),
                            summary = Summary,
                            summaryText = SummaryText,
                            bands = listOf(dev.divehub.shared.dive.SurfaceBand(0.3, 0.4)),
                            ascentBands = ascentBands,
                            reference = reference,
                            surfaceBreaks = listOf(180.0),
                            locale = Locale.US,
                            imperial = false,
                        )
                    }
                }
            }
        }
    }

    private companion object {
        private val offsets = listOf(0, 100_000, 200_000, 300_000)
        private val Depth = RecordingSamplesViewSeriesItem("depth", offsets, listOf(0.0, 10.0, 30.0, 0.0))
        private val Temperature = RecordingSamplesViewSeriesItem("temperature", offsets, listOf(20.0, 20.0, 18.0, 22.0))
        private val Pressure = RecordingSamplesViewSeriesItem("tankPressure", offsets, listOf(200.0, 180.0, 150.0, 50.0))
        private val Summary: ProfileSummary = summarize(Depth, Temperature)!!
        private const val SummaryText = "Deepest point 30.0 m after 3 min; 5 min in total."
    }
}
