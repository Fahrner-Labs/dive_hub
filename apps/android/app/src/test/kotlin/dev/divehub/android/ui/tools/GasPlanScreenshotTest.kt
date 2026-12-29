package dev.divehub.android.ui.tools

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.shared.planning.PlanningSacResult
import dev.divehub.shared.planning.PlanningSacSource
import dev.divehub.shared.tools.GasPlanToolDiver
import dev.divehub.shared.tools.GasPlanToolInput
import dev.divehub.shared.tools.GasPlanToolLevel
import dev.divehub.shared.tools.RULE_THIRDS
import dev.divehub.shared.tools.ToolDiverSource
import dev.divehub.shared.tools.ToolSources
import dev.divehub.shared.tools.gasPlan
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The gas plan's contract-visible states as pictures (FAH-275; client contract, Gas plans): the notice before any
 * input, a plan that fits with the controlling Diver and rock bottom per level, one that does not fit, a rule that
 * leaves less than rock bottom, `outside_limits`, and a turn rule's briefing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GasPlanScreenshotTest {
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
    fun `the notice is above the inputs and an empty plan says what it needs`() {
        render(GasPlanUiState(loading = false))
        compose.onNodeWithText(
            "An estimate, not advice: the dive computer and your training govern. No model guarantees safety.",
        ).assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("Add a level and a Diver to see the plan."))
        compose.onNodeWithText("Add a level and a Diver to see the plan.").assertIsDisplayed()
        capture("gas_plan_empty.png")
    }

    @Test
    fun `a plan that fits marks the controlling Diver and rock bottom per level`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 20.0), GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(
                GasPlanToolDiver("Elena", 15.0, 240.0, diverId = "diver"),
                GasPlanToolDiver("Bob", 15.0, 240.0, sacLpm = 18.0),
            ),
            sources = ToolSources(
                divers = listOf(
                    ToolDiverSource(
                        id = "diver",
                        name = "Elena",
                        isOwn = true,
                        planningSac = PlanningSacResult(16.0, 12, PlanningSacSource.logbook),
                    ),
                ),
            ),
            syncedAt = "2026-11-18T08:00:00Z",
        )
        render(state)
        compose.onNode(PageScroll).performScrollToNode(hasText("The plan fits.", substring = true))
        compose.onNodeWithText("The plan fits.", substring = true).assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("Controls the plan"))
        compose.onAllNodesWithText("Controls the plan").onFirst().assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("Rock bottom at each level", substring = true))
        compose.onNodeWithText("Rock bottom at each level", substring = true).assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("Elena: gas use 16.0\u00A0L/min (from your logbook, 12 dives)"))
        compose.onNodeWithText("Elena: gas use 16.0\u00A0L/min (from your logbook, 12 dives)").assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("The plan fits.", substring = true))
        capture("gas_plan_fits.png")
    }

    @Test
    fun `a plan that does not fit says when to leave the last level`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(30.0, 40.0)),
            divers = listOf(GasPlanToolDiver("Elena", 3.0, 50.0, sacLpm = 18.0)),
        )
        render(state)
        compose.onNode(PageScroll).performScrollToNode(hasText("The plan does not fit.", substring = true))
        compose.onNodeWithText("The plan does not fit.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Leave 30.0\u00A0m by minute", substring = true).assertIsDisplayed()
        capture("gas_plan_does_not_fit.png")
    }

    @Test
    fun `a rule that leaves less than rock bottom is said`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 18.0)),
            rule = "reserve",
            bar = "30",
        )
        render(state)
        compose.onNode(PageScroll).performScrollToNode(hasText("This rule leaves less than rock bottom."))
        compose.onNodeWithText("This rule leaves less than rock bottom.").assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(
            hasText("For at least one Diver. Rock bottom is shown below; the plan still follows the rule you chose."),
        )
        compose.onNodeWithText("For at least one Diver. Rock bottom is shown below; the plan still follows the rule you chose.")
            .assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("This rule leaves less than this Diver’s rock bottom."))
        compose.onNodeWithText("This rule leaves less than this Diver’s rock bottom.").assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("This rule leaves less than rock bottom."))
        capture("gas_plan_below_rock_bottom.png")
    }

    @Test
    fun `outside limits name the reason and no figures`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(20.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 18.0)),
            o2 = 50.0,
        )
        render(state)
        compose.onNode(PageScroll).performScrollToNode(
            hasText("Only air and nitrox 21 to 40\u00A0% are planned here."),
        )
        compose.onNodeWithText("No plan.").assertIsDisplayed()
        compose.onNodeWithText("Only air and nitrox 21 to 40\u00A0% are planned here.").assertIsDisplayed()
        capture("gas_plan_outside.png")
    }

    @Test
    fun `a turn rule briefs the group to turn together`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(20.0, 20.0)),
            divers = listOf(
                GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 18.0),
                GasPlanToolDiver("Bob", 12.0, 200.0, sacLpm = 20.0),
            ),
            rule = RULE_THIRDS,
        )
        render(state)
        compose.onNode(PageScroll).performScrollToNode(hasText("we turn when anyone", substring = true))
        compose.onNodeWithText("we turn when anyone", substring = true).assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("Turn at"))
        compose.onAllNodesWithText("Turn at").onFirst().assertIsDisplayed()
        capture("gas_plan_turn.png")
    }

    @Test
    fun `loading shows the answer skeleton after the delay`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 16.0)),
        ).copy(loading = true, answer = null)
        render(state)
        compose.mainClock.advanceTimeBy(250)
        compose.onNode(PageScroll).performScrollToNode(hasText("The answer"))
        compose.onNodeWithText("The answer").assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasTestTag(GasPlanAnswerTag))
        compose.onNodeWithTag(GasPlanAnswerTag).assertIsDisplayed()
        capture("gas_plan_loading.png")
    }

    @Test
    fun `a store error offers a retry and keeps the inputs`() {
        var reloads = 0
        render(
            GasPlanUiState(loading = false, storeError = GasPlanViewModel.STORE_UNREADABLE),
            onReload = { reloads++ },
        )
        compose.onNode(PageScroll).performScrollToNode(hasText("The local logbook could not be read."))
        compose.onNodeWithText("The local logbook could not be read.").assertIsDisplayed()
        compose.onNodeWithText("Try again. What you typed is kept.").assertIsDisplayed()
        compose.onNode(PageScroll).performScrollToNode(hasText("Try again"))
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, reloads)
        capture("gas_plan_store_error.png")
    }

    @Test
    fun `twelve synced Divers scroll sideways in one row`() {
        val known = List(12) { ToolDiverSource(id = "d$it", name = "Diver number $it", isOwn = it == 0, planningSac = null) }
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Diver number 0", 12.0, 200.0, sacLpm = 16.0, diverId = "d0")),
            sources = ToolSources(divers = known),
        )
        render(state)
        compose.onNode(PageScroll).performScrollToNode(hasText("Add a guest"))
        compose.onNodeWithText("From your synced Divers:").assertIsDisplayed()
        capture("gas_plan_pick_many.png")
    }

    @Test
    fun `no synced Divers keep the row with one quiet line and the notice below Add a guest`() {
        render(state(levels = listOf(GasPlanToolLevel(18.0, 10.0)), divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 16.0))))
        compose.onNode(PageScroll).performScrollToNode(hasText("Add a guest"))
        compose.onNodeWithText("None yet.").assertIsDisplayed()
        capture("gas_plan_pick_none.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `a plan that fits in dark`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 20.0), GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(
                GasPlanToolDiver("Elena", 15.0, 240.0, diverId = "diver"),
                GasPlanToolDiver("Bob", 15.0, 240.0, sacLpm = 18.0),
            ),
        )
        render(state, darkTheme = true)
        compose.onNode(PageScroll).performScrollToNode(hasText("The plan fits.", substring = true))
        compose.onNodeWithText("The plan fits.", substring = true).assertIsDisplayed()
        capture("gas_plan_fits_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a plan that fits at 320 dp and 200 percent in German wraps without clipping`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 20.0), GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(
                GasPlanToolDiver("Elena", 15.0, 240.0, diverId = "diver"),
                GasPlanToolDiver("Bob", 15.0, 240.0, sacLpm = 18.0),
            ),
        )
        val minute = Math.floor(state.answer!!.leaveLastLevelAtMinute!!).toInt()
        assertEquals(35, minute)
        render(state)
        val verdictText = "Der Plan passt. Letzte Tiefe bis Tauchminute $minute."
        compose.onNode(PageScroll).performScrollToNode(hasText(verdictText))
        compose.onNodeWithText(verdictText).assertIsDisplayed()
        val verdict = compose.onNodeWithText(verdictText, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        verdict.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) }
        assertTrue("the verdict takes three or four lines: $lines", layout.lineCount in 3..4)
        capture("gas_plan_fits_narrow_2x_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `no synced Divers show the German quiet line at 320 dp and 200 percent`() {
        render(state(levels = listOf(GasPlanToolLevel(18.0, 10.0)), divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 16.0))))
        compose.onNode(PageScroll).performScrollToNode(hasText("Gast hinzufügen"))
        compose.onNodeWithText("Noch keine.").assertIsDisplayed()
        capture("gas_plan_pick_none_narrow_2x_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a store error shows the German quiet line at 320 dp and 200 percent`() {
        render(GasPlanUiState(loading = false, storeError = GasPlanViewModel.STORE_UNREADABLE))
        compose.onNode(PageScroll).performScrollToNode(hasText("Gast hinzufügen"))
        compose.onNodeWithText("Nicht verfügbar.").assertIsDisplayed()
        capture("gas_plan_store_error_narrow_2x_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the level and Diver headers keep whole titles above the remove button at 320 dp and 200 percent`() {
        render(state(levels = listOf(GasPlanToolLevel(18.0, 10.0)), divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 16.0))))
        compose.onNode(PageScroll).performScrollToNode(hasText("Person 1"))
        compose.onNodeWithText("Person 1").assertIsDisplayed()
        capture("gas_plan_headers_narrow_2x_de.png")
    }

    private fun render(state: GasPlanUiState, darkTheme: Boolean = false, onReload: () -> Unit = {}) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                GasPlanScreen(
                    state = state,
                    imperial = false,
                    onBack = {},
                    onChange = {},
                    onAddLevel = {},
                    onRemoveLevel = {},
                    onAddDiver = {},
                    onAddGuest = {},
                    onRemoveDiver = {},
                    onReload = onReload,
                )
            }
        }
    }

    /** The page's vertical scroll; the picker row scrolls sideways and also has a scroll action. */
    private val PageScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }

    private fun state(
        levels: List<GasPlanToolLevel>,
        divers: List<GasPlanToolDiver>,
        o2: Double = 21.0,
        rule: String? = null,
        bar: String = "",
        sources: ToolSources = ToolSources(),
        syncedAt: String? = null,
    ): GasPlanUiState {
        val inputs = GasPlanInputs(
            o2 = if (o2 == 21.0) "" else o2.toString(),
            levels = levels.map { GasPlanLevelInput(it.depthM.toString(), it.minutes.toString()) },
            divers = divers.map {
                GasPlanDiverInput(
                    diverId = it.diverId,
                    name = it.name,
                    volume = it.volumeL.toString(),
                    pressure = it.startPressureBar.toString(),
                    sac = it.sacLpm?.toString() ?: "",
                )
            },
            rule = rule,
            bar = bar,
        )
        return GasPlanUiState(
            loading = false,
            syncedAt = syncedAt,
            knownDivers = sources.divers,
            inputs = inputs,
            answer = gasPlan(
                GasPlanToolInput(
                    o2 = o2,
                    levels = levels,
                    divers = divers,
                    rule = rule,
                    bar = bar.toDoubleOrNull(),
                ),
                sources,
            ),
        )
    }
}
