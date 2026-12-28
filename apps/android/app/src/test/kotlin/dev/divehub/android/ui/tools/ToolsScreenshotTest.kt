package dev.divehub.android.ui.tools

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.api.models.ApiToolsBottomTimeGet200Response
import dev.divehub.api.models.ApiToolsGasGet200Response
import dev.divehub.shared.planning.PlanningSacResult
import dev.divehub.shared.planning.PlanningSacSource
import dev.divehub.shared.tools.BottomTimeToolInput
import dev.divehub.shared.tools.GasNumbersInput
import dev.divehub.shared.tools.ToolSources
import dev.divehub.shared.tools.ToolsError
import dev.divehub.shared.tools.bottomTime
import dev.divehub.shared.tools.gasNumbers
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The gas numbers / bottom time screen (A-16, F5) and the Plan index as pictures: the notice before any input, the
 * answer tile with the bottom time, the three limits and the gas mix, the assumptions, and the frame's warning,
 * danger, empty, loading and store-error states.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ToolsScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(previousZone)
    }

    @Test
    fun `the notice is above the inputs and the answer is empty before typing`() {
        render(state(emptyInputs()))
        compose.onNodeWithText(
            "An estimate, not advice: the dive computer and your training govern. No model guarantees safety.",
        ).assertIsDisplayed()
        compose.onNodeWithText("The dive").assertIsDisplayed()
        showAnswer()
        compose.onNodeWithText("The answer").assertIsDisplayed()
        compose.onNodeWithText("Enter the mix’s oxygen to see its limits.").assertIsDisplayed()
        compose.onNodeWithText("Enter a depth and the mix’s oxygen to see the bottom time.").assertIsDisplayed()
        capture("tools_gas_empty.png")
    }

    @Test
    fun `the default answer shows the bottom time, the three limits and the mix`() {
        render(state(frameInputs(), personalizedSources()))
        showAnswer()
        compose.onNodeWithText("The answer").assertIsDisplayed()
        compose.onNodeWithText("Bottom time").assertIsDisplayed()
        compose.onNodeWithText("The three limits").assertExists()
        compose.onNodeWithText("The mix").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("MOD at 1.4\u00A0bar"))
        compose.onNodeWithText("No-decompression").assertExists()
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("No-decompression", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals("the limit label broke inside its word", 1, layouts.single().lineCount)
        compose.onNodeWithText("MOD at 1.4\u00A0bar").assertIsDisplayed()
        capture("tools_gas_default.png")
    }

    @Test
    fun `an answer names its assumptions with sources and basedOn`() {
        val sources = ToolSources(
            ownDiverId = "diver",
            gfHigh = 80.0,
            planningSac = PlanningSacResult(17.5, 12, PlanningSacSource.logbook),
            syncedAt = "2026-11-18T08:00:00Z",
        )
        render(state(frameInputs(volume = "12"), sources))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("GF high 80, from your latest recording."))
        compose.onNodeWithText("GF high 80, from your latest recording.").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("SAC 17.5\u00A0L/min, from your logbook (12 dives)."))
        compose.onNodeWithText("SAC 17.5\u00A0L/min, from your logbook (12 dives).").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Flying after diving: DAN’s guideline only. This page has no countdown."))
        compose.onNodeWithText("Flying after diving: DAN’s guideline only. This page has no countdown.").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Based on dives synced as of 18 Nov 2026, 09:00."))
        compose.onNodeWithText("Based on dives synced as of 18 Nov 2026, 09:00.").assertIsDisplayed()
        capture("tools_assumptions.png")
    }

    @Test
    fun `an answer names the limit that binds`() {
        render(state(frameInputs()))
        showAnswer()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Limited by", substring = true))
        compose.onNodeWithText("Limited by the gas limit.").assertIsDisplayed()
        compose.onNodeWithText("binding").assertIsDisplayed()
        capture("tools_binding.png")
    }

    @Test
    fun `outside limits show the reason and the MOD, never a number`() {
        render(state(frameInputs(depth = "40")))
        compose.onNode(hasScrollAction()).performScrollToNode(
            hasText("The plan is beyond the MOD of 39.6\u00A0m at the contingency ppO₂."),
        )
        compose.onNodeWithText("No bottom time.").assertIsDisplayed()
        compose.onNodeWithText("The plan is beyond the MOD of 39.6\u00A0m at the contingency ppO₂.").assertIsDisplayed()
        compose.onNodeWithText("Limited by", substring = true).assertDoesNotExist()
        capture("tools_outside_limits.png")
    }

    @Test
    fun `outside limits for depth also show the MOD`() {
        render(state(frameInputs(o2 = "21", depth = "45")))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("The plan is deeper than 40\u00A0m."))
        compose.onNodeWithText("No bottom time.").assertIsDisplayed()
        compose.onNodeWithText("The plan is deeper than 40\u00A0m.").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("MOD 65.7\u00A0m"))
        compose.onNodeWithText("MOD 65.7\u00A0m").assertIsDisplayed()
        capture("tools_outside_depth.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the refused depth stays with its unit on one line at narrow two hundred percent`() {
        render(state(frameInputs(depth = "40")))
        val refusal = "Der Plan liegt jenseits des MOD von 39,6\u00A0m beim Notfall-ppO₂."
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(refusal))
        compose.onNodeWithText(refusal).assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(refusal, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val depthStart = refusal.indexOf("39,6\u00A0m")
        val depthEnd = depthStart + "39,6\u00A0m".length - 1
        assertEquals(layout.getLineForOffset(depthStart), layout.getLineForOffset(depthEnd))
        capture("tools_outside_limits_narrow_2x_de.png")
    }

    @Test
    fun `every answer repeats that it is an estimate`() {
        render(state(frameInputs()))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("An estimate, not advice."))
        compose.onNodeWithText("An estimate, not advice.").assertIsDisplayed()
        capture("tools_estimate.png")
    }

    @Test
    fun `a hypoxic mix is a loud danger notice and no bottom time`() {
        render(state(frameInputs(o2 = "17")))
        showAnswer()
        compose.onNodeWithText("This mix is hypoxic.").assertIsDisplayed()
        compose.onNodeWithText("Under 18\u00A0% oxygen at the surface. Do not breathe it at the surface.").assertIsDisplayed()
        compose.onNodeWithText("No bottom time.").assertDoesNotExist()
        capture("tools_gas_hypoxic.png")
    }

    @Test
    fun `ppO2 above the working limit warns and keeps the bottom time`() {
        render(state(frameInputs(depth = "38")))
        showAnswer()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("ppO₂ at depth is 1.55\u00A0bar, above the working limit."))
        compose.onNodeWithText("ppO₂ at depth is 1.55\u00A0bar, above the working limit.").assertIsDisplayed()
        compose.onNodeWithText(
            "The bottom time is still shown. The oxygen limit counts at the contingency ppO₂.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Bottom time").assertIsDisplayed()
        capture("tools_gas_above.png")
    }

    @Test
    fun `a recent dive without a profile is said beside the limit`() {
        val sources = ToolSources(
            ownDiverId = "diver",
            syncedAt = "2026-11-19T12:00:00Z",
            recentDiveEndedAt = "2026-11-19T09:00:00Z",
        )
        render(state(frameInputs(), sources))
        showAnswer()
        compose.onNodeWithText("A dive ended 19 Nov 2026, 09:00, within 48 hours.").assertIsDisplayed()
        compose.onNodeWithText(
            "This limit starts from clean tissues, so the real one is likely shorter.",
        ).assertIsDisplayed()
        capture("tools_gas_recent.png")
    }

    @Test
    fun `oxygen under 16 is a field error and the answer stays empty`() {
        render(state(frameInputs(o2 = "14")))
        compose.onNodeWithText("Under 16\u00A0% oxygen is not breathable.").assertIsDisplayed()
        showAnswer()
        compose.onNodeWithText("Enter the mix’s oxygen to see its limits.").assertIsDisplayed()
        compose.onNodeWithText("Enter a depth and the mix’s oxygen to see the bottom time.").assertIsDisplayed()
        compose.onNodeWithText("No bottom time.").assertDoesNotExist()
        capture("tools_gas_invalid.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `an oxygen error in German at 320 dp and 200 percent keeps the fields below in place`() {
        render(state(frameInputs(o2 = "14")))
        compose.onNodeWithText("Unter 16\u00A0% Sauerstoff ist nicht atembar.").assertIsDisplayed()
        capture("tools_gas_invalid_narrow_2x_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `an oxygen error in German`() {
        render(state(frameInputs(o2 = "14")))
        compose.onNodeWithText("Unter 16\u00A0% Sauerstoff ist nicht atembar.").assertIsDisplayed()
        capture("tools_gas_invalid_de.png")
    }

    @Test
    fun `an empty store is said in the answer, not an error`() {
        render(state(frameInputs(), storeEmpty = true))
        showAnswer()
        compose.onNodeWithText("No dives synced yet").assertIsDisplayed()
        compose.onNodeWithText(
            "No dives are synced on this device yet. The numbers use only what you type; your logbook syncs when you are online.",
        ).assertIsDisplayed()
        capture("tools_offline_empty.png")
    }

    @Test
    fun `the loading skeleton waits and keeps the answer heading`() {
        render(ToolsUiState(loading = true, inputs = frameInputs()))
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("The answer").assertExists()
        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("The answer"))
        compose.onNodeWithText("The answer").assertIsDisplayed()
        capture("tools_gas_loading.png")
    }

    @Test
    fun `a store error is a danger notice with a retry`() {
        render(ToolsUiState(loading = false, storeError = ToolsViewModel.STORE_UNREADABLE, inputs = frameInputs()))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("The local logbook could not be read."))
        compose.onNodeWithText("The local logbook could not be read.").assertIsDisplayed()
        compose.onNodeWithText("Try again. What you typed is kept.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertExists()
        capture("tools_gas_store_error.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the default answer in dark`() {
        render(state(frameInputs(), personalizedSources()), darkTheme = true)
        showAnswer()
        compose.onNodeWithText("The answer").assertIsDisplayed()
        capture("tools_gas_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the default answer in German keeps the limit label beside its value`() {
        render(state(frameInputs(), personalizedSources()))
        compose.onNodeWithText("Gaszahlen").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Nullzeit"))
        compose.onNodeWithText("Nullzeit").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("MOD bei 1,4\u00A0bar"))
        capture("tools_gas_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the gas screen at 320 dp and 200 percent in German wraps without clipping`() {
        render(state(frameInputs()))
        compose.onNodeWithText("Gaszahlen").assertIsDisplayed()
        compose.onNodeWithText("Der Tauchgang").assertIsDisplayed()
        capture("tools_gas_narrow_2x_de.png")
    }

    @Test
    fun `the index lists every tool and opens it`() {
        val opened = mutableListOf<ToolPage>()
        renderIndex { opened += it }

        compose.onNodeWithText("Plan").assertIsDisplayed()
        compose.onNodeWithContentDescription("Account menu").assertIsDisplayed()
        compose.onNodeWithText("Gas numbers").assertIsDisplayed().assertHeightIsAtLeast(64.dp)
        compose.onNodeWithText("MOD, best mix and bottom time.").assertIsDisplayed()
        compose.onNodeWithText("Gas plan").assertIsDisplayed()
        compose.onNodeWithText("Plan the gas for every level and Diver.").assertIsDisplayed()
        compose.onNodeWithText("Lead estimate").assertIsDisplayed()
        compose.onNodeWithText("Estimate the lead you need.").assertIsDisplayed()
        compose.onNodeWithText("Current loadings").assertIsDisplayed()
        compose.onNodeWithText("The loadings your recent dives leave.").assertIsDisplayed()
        capture("tools_index.png")

        compose.onNodeWithText("Gas numbers").performClick()
        compose.onNodeWithText("Gas plan").performClick()
        compose.onNodeWithText("Lead estimate").performClick()
        compose.onNodeWithText("Current loadings").performClick()

        assertEquals(listOf(ToolPage.Gas, ToolPage.Plan, ToolPage.Lead, ToolPage.Loadings), opened)
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the index in dark`() {
        renderIndex(darkTheme = true)

        compose.onNodeWithText("Plan").assertIsDisplayed()
        capture("tools_index_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the index in German keeps every purpose on one line`() {
        renderIndex()

        compose.onNodeWithText("Planen").assertIsDisplayed()
        compose.onNodeWithText("Gaszahlen").assertIsDisplayed()
        compose.onNodeWithText("MOD, bestes Gemisch und Grundzeit.").assertIsDisplayed()
        compose.onNodeWithText("Plane Gas für jede Ebene und Taucher.").assertIsDisplayed()
        compose.onNodeWithText("Schätze das Blei, das du brauchst.").assertIsDisplayed()
        compose.onNodeWithText("Belastung deiner letzten Tauchgänge.").assertIsDisplayed()
        capture("tools_index_de.png")
    }

    @Test
    fun `a pressed tool row shows the press overlay`() {
        renderIndex()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Gas plan").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(120)
        capture("tools_index_pressed.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the index at 320 dp and 200 percent in German wraps without clipping`() {
        renderIndex()

        compose.onNodeWithText("Planen").assertIsDisplayed()
        compose.onNodeWithText("Gasplanung").assertIsDisplayed()
        compose.onNodeWithText("Belastung deiner letzten Tauchgänge.").assertIsDisplayed()
        capture("tools_index_narrow_2x_de.png")
    }

    @Test
    fun `the gas calculator is a pushed screen with a back arrow`() {
        var backs = 0
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                ToolsScreen(
                    state = ToolsUiState(loading = false),
                    imperial = false,
                    onBack = { backs++ },
                    onChange = {},
                    onReload = {},
                )
            }
        }

        compose.onNodeWithText("Gas numbers").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()

        assertEquals(1, backs)
    }

    private fun renderIndex(darkTheme: Boolean = false, onOpen: (ToolPage) -> Unit = {}) {
        val account = AccountMenuModel(
            name = "Mira Tester",
            email = "mira@example.org",
            instanceUrl = "https://dive.example",
        )
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalAccountMenu provides account) {
                    ToolsIndexScreen(onOpen = onOpen)
                }
            }
        }
    }

    private fun render(state: ToolsUiState, darkTheme: Boolean = false) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                ToolsScreen(state = state, imperial = false, onBack = {}, onChange = {}, onReload = {})
            }
        }
    }

    /** Settings sits above the answer (FAH-997), so the answer starts below the fold: scroll it into view. */
    private fun showAnswer() {
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag(GasAnswerTag))
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }

    private fun emptyInputs() = ToolsInputs()

    private fun frameInputs(o2: String = "32", depth: String = "30", volume: String = "8", pressure: String = "200") =
        ToolsInputs(o2 = o2, depth = depth, volume = volume, pressure = pressure)

    private fun personalizedSources() = ToolSources(
        ownDiverId = "diver",
        gfHigh = 85.0,
        planningSac = PlanningSacResult(16.0, 12, PlanningSacSource.logbook),
        syncedAt = "2026-11-18T08:00:00Z",
    )

    private fun state(
        inputs: ToolsInputs,
        sources: ToolSources = ToolSources(),
        loading: Boolean = false,
        storeEmpty: Boolean = false,
        storeError: String? = null,
    ): ToolsUiState {
        val o2 = inputs.o2.trim().toDoubleOrNull()
        val depth = inputs.depth.trim().toDoubleOrNull()
        val helium = inputs.helium.trim().toDoubleOrNull()
        val volume = inputs.volume.trim().toDoubleOrNull()
        val pressure = inputs.pressure.trim().toDoubleOrNull()
        var gas: ApiToolsGasGet200Response? = null
        var gasError: String? = null
        var bottom: ApiToolsBottomTimeGet200Response? = null
        var bottomError: String? = null
        if (!loading && o2 != null) {
            try {
                gas = gasNumbers(GasNumbersInput(o2 = o2, he = helium, depthM = depth))
            } catch (error: ToolsError) {
                gasError = error.code
            }
            if (depth != null) {
                try {
                    bottom = bottomTime(
                        BottomTimeToolInput(
                            depthM = depth,
                            o2 = o2,
                            he = helium,
                            volumeL = volume,
                            pressureBar = pressure,
                        ),
                        sources,
                    )
                } catch (error: ToolsError) {
                    bottomError = error.code
                }
            }
        }
        return ToolsUiState(
            loading = loading,
            storeEmpty = storeEmpty,
            syncedAt = sources.syncedAt,
            personalized = sources.ownDiverId != null,
            storeError = storeError,
            inputs = inputs,
            gas = gas,
            gasError = gasError,
            bottom = bottom,
            bottomError = bottomError,
        )
    }
}
