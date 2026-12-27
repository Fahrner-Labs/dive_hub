package dev.divehub.android.ui.gear

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.api.models.EquipmentItem
import dev.divehub.shared.equipment.GearSnapshot
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GearScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
    }

    @After
    fun restore() {
        TimeZone.setDefault(previousZone)
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    private fun snapshot(items: List<EquipmentItem>): GearSnapshot =
        gearSnapshot(gearDiver("diver-1", "Mira", items))

    private fun loaded(
        items: List<EquipmentItem>,
        tab: GearTab = GearTab.InUse,
        snapshot: GearSnapshot = snapshot(items),
        selected: Set<String> = setOf("diver-1"),
    ) = GearUiState(
        loading = false,
        snapshot = snapshot,
        tab = tab,
        selectedDiverIds = selected,
    )

    @Test
    fun `mixed in light`() {
        render(loaded(gearMixedItems()))
        capture("gear_mixed_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `mixed in dark`() {
        render(loaded(gearMixedItems()), darkTheme = true)
        capture("gear_mixed_dark.png")
    }

    @Test
    fun `due soon`() {
        val items = listOf(
            gearItem(
                id = "item-1",
                name = "Scubapro MK25 EVO",
                serial = "8841",
                schedules = listOf(gearMonthsSchedule("due_soon", "2027-03-15", remainingDays = 20, reason = "due 2027-03")),
            ),
            gearItem(
                id = "item-2",
                name = "Faber 12 L steel",
                category = "cylinder",
                serial = "5567",
                schedules = listOf(gearDivesSchedule("due_soon", used = 96, remaining = 4, reason = "4 dives to go")),
            ),
            gearItem(
                id = "item-3",
                name = "Shearwater Perdix 2",
                category = "dive_computer",
                serial = "7710",
                schedules = listOf(gearSchedule("ok")),
            ),
            gearItem(id = "item-4", name = "Halcyon Eclipse", category = "backplate"),
        )
        render(loaded(items))
        capture("gear_soon.png")
    }

    @Test
    fun `all clear`() {
        val items = listOf(
            gearItem(id = "item-1", name = "Scubapro MK25 EVO", serial = "8841", schedules = listOf(gearSchedule("ok"))),
            gearItem(
                id = "item-2",
                name = "Faber 12 L steel",
                category = "cylinder",
                serial = "5567",
                schedules = listOf(gearSchedule("ok")),
            ),
            gearItem(
                id = "item-3",
                name = "Shearwater Perdix 2",
                category = "dive_computer",
                serial = "7710",
                schedules = listOf(gearSchedule("ok")),
            ),
            gearItem(id = "item-4", name = "Halcyon Eclipse", category = "backplate"),
        )
        render(loaded(items))
        capture("gear_allok.png")
    }

    @Test
    fun `several divers`() {
        val multi = gearSnapshot(
            gearDiver("diver-1", "Mira", gearMixedItems()),
            gearDiver(
                "diver-2",
                "Jonas",
                listOf(gearItem(id = "j1", name = "Dive Rite XT", diverId = "diver-2")),
            ),
        )
        render(loaded(emptyList(), snapshot = multi, selected = setOf("diver-1")))
        capture("gear_multi.png")
    }

    @Test
    fun `past gear`() {
        val items = listOf(
            gearItem(id = "p1", name = "Apeks XTX50", serial = "3120", status = "sold", inUseUntil = "2026-03-12"),
            gearItem(
                id = "p2",
                name = "Halcyon Eclipse",
                category = "backplate",
                status = "lost",
                inUseUntil = "2025-06-20",
            ),
            gearItem(
                id = "p3",
                name = "Santi E.motion",
                category = "drysuit",
                status = "retired",
                inUseUntil = "2025-11-03",
            ),
        )
        render(loaded(items, tab = GearTab.PastGear))
        capture("gear_retired.png")
    }

    @Test
    fun `loading`() {
        render(GearUiState(loading = true))
        compose.mainClock.advanceTimeBy(250)
        capture("gear_loading.png")
    }

    @Test
    fun `empty`() {
        render(loaded(emptyList()))
        capture("gear_empty.png")
    }

    @Test
    fun `never loaded`() {
        render(GearUiState(loading = false, never = true))
        capture("gear_never.png")
    }

    @Test
    fun `error`() {
        render(GearUiState(loading = false, error = true))
        capture("gear_error.png")
    }

    @Test
    fun `offline cached`() {
        render(loaded(gearMixedItems()).copy(offline = true, syncedAt = "2026-12-19T13:02:00Z"))
        capture("gear_offline.png")
    }

    @Test
    fun `long text`() {
        val items = listOf(
            gearItem(
                id = "item-1",
                name = "Scubapro MK25 EVO / S620Ti regulator set with octopus and console",
                serial = "8841-B / 6620-17 / 19-004412",
                schedules = listOf(
                    gearSchedule(
                        state = "overdue",
                        intervalMonths = 12,
                        intervalDives = 100,
                        months = dueMonths("due", "2026-11-15", remainingDays = 0),
                        dives = dueDives("overdue", used = 101, remaining = -1),
                        reason = "100 dives reached",
                    ),
                ),
            ),
            gearItem(
                id = "item-2",
                name = "Faber 12 L steel",
                category = "cylinder",
                serial = "5567",
                schedules = listOf(gearDivesSchedule("due_soon", used = 96, remaining = 4, reason = "4 dives to go")),
            ),
            gearItem(
                id = "item-3",
                name = "Shearwater Perdix 2",
                category = "dive_computer",
                serial = "7710",
                schedules = listOf(gearSchedule("ok")),
            ),
        )
        render(loaded(items))
        capture("gear_long.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `German at 320 dp and 200 percent`() {
        render(loaded(gearMixedItems()), fontScale = 2f)
        assertSummaryKeepsNameWhole("Scubapro")
        capture("gear_de_narrow_2x.png")
    }

    /** FAH-1010: a user-entered gear name is never hyphenated; the German text around it may be. */
    private fun assertSummaryKeepsNameWhole(name: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onAllNodes(hasText("Überfällig: ", substring = true), useUnmergedTree = true).onLast()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map {
            text.substring(layout.getLineStart(it), layout.getLineEnd(it)).replace("\u00AD", "")
        }
        assertTrue("the summary wraps: $lines", layout.lineCount > 1)
        assertTrue("the name stays whole: $lines", lines.any { it.contains(name) })
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `German at normal width shows due soon and overdue rows`() {
        render(loaded(gearMixedItems()))
        capture("gear_de.png")
    }

    private fun render(state: GearUiState, darkTheme: Boolean = false, fontScale: Float? = null) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                    LocalAccountMenu provides AccountMenuModel(
                        name = "Mara Tauber",
                        email = "mara@example.org",
                        instanceUrl = "https://dive.example",
                    ),
                ) {
                    GearScreen(state = state, onRetry = {}, onSelectTab = {}, onToggleDiver = {})
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
