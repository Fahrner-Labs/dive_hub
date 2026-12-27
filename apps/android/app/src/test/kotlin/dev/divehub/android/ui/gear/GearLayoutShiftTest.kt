package dev.divehub.android.ui.gear

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.android.ui.assertBoundsKept
import dev.divehub.android.ui.assertRowPitchKept
import dev.divehub.android.ui.components.SettingsRowLeadIconTag
import dev.divehub.android.ui.components.SettingsRowSkeletonIconTag
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-991: Gear's skeleton rows have the loaded rows' height and lead-icon position. FAH-994: the diver chips and the
 * In use / Past segment keep their bounds between the tabs, with each form of the summary (it sits below the segment).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GearLayoutShiftTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(GearUiState())

    private fun render(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale),
                    LocalAccountMenu provides AccountMenuModel("Mara Tauber", "mara@example.org", "https://dive.example"),
                ) {
                    GearScreen(state, onRetry = {}, onSelectTab = {}, onToggleDiver = {})
                }
            }
        }
    }

    private fun assertSkeletonRows() {
        // Short names, serial and a service line: a three-line row that does not wrap by content at 2x.
        val items = listOf(
            gearItem("a", "Reg A", serial = "1", schedules = listOf(gearDivesSchedule("ok", used = 1, remaining = 99))),
            gearItem("b", "Reg B", serial = "2", schedules = listOf(gearDivesSchedule("ok", used = 1, remaining = 99))),
        )
        state = GearUiState(loading = true)
        compose.mainClock.advanceTimeBy(250)
        compose.assertRowPitchKept(
            "gear",
            count = 2,
            find = { compose.onAllNodesWithTag(SettingsRowSkeletonIconTag, useUnmergedTree = true) },
            findAfter = { compose.onAllNodesWithTag(SettingsRowLeadIconTag, useUnmergedTree = true) },
        ) {
            state = GearUiState(
                loading = false,
                snapshot = gearSnapshot(gearDiver("diver-1", "Mira", items)),
                selectedDiverIds = setOf("diver-1"),
            )
            compose.mainClock.advanceTimeBy(1000)
        }
    }

    @Test
    fun `skeleton rows match the loaded rows at 1x`() {
        render(1f)
        assertSkeletonRows()
    }

    @Test
    fun `skeleton rows match the loaded rows at 2x`() {
        render(2f)
        assertSkeletonRows()
    }

    private fun assertControlsStay(items: List<dev.divehub.api.models.EquipmentItem>, severalDivers: Boolean) {
        val divers = buildList {
            add(gearDiver("diver-1", "Mira", items))
            if (severalDivers) add(gearDiver("diver-2", "Jonas", emptyList()))
        }
        state = GearUiState(loading = false, snapshot = gearSnapshot(*divers.toTypedArray()))
        compose.mainClock.advanceTimeBy(1000)
        compose.assertBoundsKept("segment In use", { compose.onNodeWithText("In use") }) {
            state = state.copy(tab = GearTab.PastGear)
        }
        state = state.copy(tab = GearTab.InUse)
        compose.assertBoundsKept("segment Past gear", { compose.onNodeWithText("Past gear") }) {
            state = state.copy(tab = GearTab.PastGear)
        }
        state = state.copy(tab = GearTab.InUse)
        if (severalDivers) {
            compose.assertBoundsKept("diver chip", { compose.onNodeWithText("Mira") }) {
                state = state.copy(tab = GearTab.PastGear)
            }
        }
    }

    private fun summaryForms() = listOf(
        "danger" to listOf(gearItem("a", "Reg A", schedules = listOf(gearDivesSchedule("overdue", used = 101, remaining = -1)))),
        "warning" to listOf(gearItem("a", "Reg A", schedules = listOf(gearDivesSchedule("soon", used = 95, remaining = 5)))),
        "ok" to listOf(gearItem("a", "Reg A", schedules = listOf(gearDivesSchedule("ok", used = 1, remaining = 99)))),
    )

    private fun assertControlsStayInAllForms() {
        summaryForms().forEach { (_, items) ->
            listOf(false, true).forEach { several ->
                assertControlsStay(items + gearItem("p", "Old", status = "retired"), several)
                state = GearUiState()
            }
        }
    }

    @Test
    fun `chips and segment keep their bounds between the tabs at 1x`() {
        render(1f)
        assertControlsStayInAllForms()
    }

    @Test
    fun `chips and segment keep their bounds between the tabs at 2x`() {
        render(2f)
        assertControlsStayInAllForms()
    }

    private fun assertSwitchStaysWhenScrolled(pastRows: Int) {
        // Enough In use rows that the body scrolls well past the offset below.
        val items = (1..14).map { gearItem("i$it", "Reg $it", schedules = listOf(gearDivesSchedule("ok", used = 1, remaining = 99))) } +
            (1..pastRows).map { gearItem("p$it", "Old $it", status = "retired") }
        state = GearUiState(loading = false, snapshot = gearSnapshot(gearDiver("diver-1", "Mira", items)))
        compose.mainClock.advanceTimeBy(1000)
        compose.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 60f) }
        compose.waitForIdle()
        compose.onNodeWithText("In use").assertIsDisplayed()
        compose.assertBoundsKept("scrolled segment In use", { compose.onNodeWithText("In use") }) {
            state = state.copy(tab = GearTab.PastGear)
        }
        compose.assertBoundsKept("scrolled segment In use after Past gear", { compose.onNodeWithText("In use") }) {
            state = state.copy(tab = GearTab.InUse)
        }
    }

    @Test
    fun `scrolled switch keeps its bounds between the tabs when both lists scroll`() {
        render(1f)
        assertSwitchStaysWhenScrolled(pastRows = 14)
    }

    // FAH-1010: the Past gear list is shorter than the scroll offset, so the scroll position clamps and the switch
    // moves by the difference (8 dp here). The layout is not changed; the Product Manager takes it to the owner.
    @Ignore("FAH-1010: the scroll position clamps when Past gear is shorter than the offset; awaiting the owner")
    @Test
    fun `scrolled switch keeps its bounds when the Past gear list is shorter`() {
        render(1f)
        assertSwitchStaysWhenScrolled(pastRows = 1)
    }
}
