package dev.divehub.android.ui.gear

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GearScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
    }

    @After
    fun restore() {
        TimeZone.setDefault(previousZone)
    }

    private fun state(
        snapshot: dev.divehub.shared.equipment.GearSnapshot? = null,
        tab: GearTab = GearTab.InUse,
        selected: Set<String> = emptySet(),
    ) = GearUiState(
        loading = false,
        snapshot = snapshot,
        tab = tab,
        selectedDiverIds = selected,
    )

    private fun render(
        state: GearUiState,
        onRetry: () -> Unit = {},
        onSelectTab: (GearTab) -> Unit = {},
        onToggleDiver: (String) -> Unit = {},
        fontScale: Float? = null,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                    LocalAccountMenu provides AccountMenuModel(
                        name = "Mara Tauber",
                        email = "mara@example.org",
                        instanceUrl = "https://dive.example",
                    ),
                ) {
                    GearScreen(state, onRetry = onRetry, onSelectTab = onSelectTab, onToggleDiver = onToggleDiver)
                }
            }
        }
    }

    @Test
    fun `mixed gear shows the summary, the category groups and each service line`() {
        render(state(gearSnapshot(gearDiver("diver-1", "Mira", gearMixedItems())), selected = setOf("diver-1")))

        compose.onNodeWithText("Gear").assertIsDisplayed()
        compose.onNodeWithText("1 item needs service").assertIsDisplayed()
        compose.onNodeWithText("Overdue: Scubapro MK25 EVO. 2 more are due soon.").assertIsDisplayed()
        compose.onNodeWithText("Regulators").assertIsDisplayed()
        compose.onNodeWithText("Cylinders").assertIsDisplayed()
        compose.onNodeWithText("Dive computers").assertIsDisplayed()
        compose.onNodeWithText("Backplates").assertIsDisplayed()
        compose.onNodeWithText("Serial 8841").assertIsDisplayed()
        compose.onNodeWithText("Overdue \u00b7 100 dives reached").assertIsDisplayed()
        compose.onNodeWithText("Due soon \u00b7 96 of 100 dives").assertIsDisplayed()
        compose.onNodeWithText("Service up to date").assertIsDisplayed()
        compose.onNodeWithText("No service schedule").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `German service lines format the due dimensions with German strings and plurals`() {
        render(state(gearSnapshot(gearDiver("diver-1", "Mira", gearMixedItems())), selected = setOf("diver-1")))

        compose.onNodeWithText("Überfällig \u00b7 100 Tauchgänge erreicht").assertIsDisplayed()
        compose.onNodeWithText("Bald fällig \u00b7 fällig 2027-03").assertIsDisplayed()
        compose.onNodeWithText("Bald fällig \u00b7 96 von 100 Tauchgängen").assertIsDisplayed()
        compose.onNodeWithText("Aktiv").assertIsDisplayed()
        compose.onNodeWithText("Früheres").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `German segment labels stay on one line at 320 dp and 200 percent`() {
        render(
            state(gearSnapshot(gearDiver("diver-1", "Mira", gearMixedItems())), selected = setOf("diver-1")),
            fontScale = 2f,
        )

        val active = compose.onNodeWithText("Aktiv").fetchSemanticsNode().boundsInRoot
        val past = compose.onNodeWithText("Früheres").fetchSemanticsNode().boundsInRoot

        assertEquals(active.height, past.height, 0.5f)
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `German long reason names both due dimensions in German`() {
        val items = listOf(
            gearItem(
                id = "item-1",
                name = "Scubapro MK25 EVO",
                schedules = listOf(
                    gearSchedule(
                        state = "overdue",
                        intervalMonths = 12,
                        intervalDives = 100,
                        months = dueMonths("due", "2026-11-15", remainingDays = 0),
                        dives = dueDives("overdue", used = 101, remaining = -1),
                        reason = "100 dives reached and annual service due 2026-11",
                    ),
                ),
            ),
        )
        render(state(gearSnapshot(gearDiver("diver-1", "Mira", items)), selected = setOf("diver-1")))

        compose.onNodeWithText(
            "Überfällig \u00b7 100 Tauchgänge erreicht und Jahreswartung fällig 2026-11 (der frühere Wert zählt)",
        ).assertIsDisplayed()
    }

    @Test
    fun `past gear shows the left status and date and no summary`() {
        val past = listOf(
            gearItem(id = "p1", name = "Apeks XTX50", serial = "3120", status = "sold", inUseUntil = "2026-03-12"),
            gearItem(id = "p2", name = "Santi E.motion", category = "drysuit", status = "retired", inUseUntil = "2025-11-03"),
            gearItem(id = "p3", name = "Halcyon Eclipse", category = "backplate", status = "lost", inUseUntil = "2025-06-20"),
        )
        render(state(gearSnapshot(gearDiver("diver-1", "Mira", past)), tab = GearTab.PastGear, selected = setOf("diver-1")))

        compose.onNodeWithText("Sold 12 Mar 2026").assertIsDisplayed()
        compose.onNodeWithText("Retired 3 Nov 2025").assertIsDisplayed()
        compose.onNodeWithText("Lost 20 Jun 2025").assertIsDisplayed()
        compose.onNodeWithText("No service due.").assertDoesNotExist()
        compose.onNodeWithText("Service up to date").assertDoesNotExist()
    }

    @Test
    fun `the segment tab selection is reported`() {
        var selected: GearTab? = null
        render(
            state(gearSnapshot(gearDiver("diver-1", "Mira", gearMixedItems())), selected = setOf("diver-1")),
            onSelectTab = { selected = it },
        )

        compose.onNodeWithText("Past gear").performClick()

        assertEquals(GearTab.PastGear, selected)
    }

    @Test
    fun `diver chips filter the list and report the toggle`() {
        val snapshot = gearSnapshot(
            gearDiver("diver-1", "Mira", listOf(gearItem(id = "m1", name = "Mira's Regulator", diverId = "diver-1"))),
            gearDiver("diver-2", "Jonas", listOf(gearItem(id = "j1", name = "Jonas's BCD", category = "bcd", diverId = "diver-2"))),
        )
        var toggled: String? = null
        render(state(snapshot, selected = setOf("diver-1")), onToggleDiver = { toggled = it })

        compose.onNodeWithText("Mira").assertIsDisplayed()
        compose.onNodeWithText("Jonas").assertIsDisplayed()
        compose.onNodeWithText("Mira's Regulator").assertIsDisplayed()
        compose.onNodeWithText("Jonas's BCD").assertDoesNotExist()

        compose.onNodeWithText("Jonas").performClick()

        assertEquals("diver-2", toggled)
    }

    @Test
    fun `all clear shows the calm check line`() {
        val items = listOf(gearItem(id = "ok", name = "Regulator", schedules = listOf(gearSchedule("ok"))))
        render(state(gearSnapshot(gearDiver("diver-1", "Mira", items)), selected = setOf("diver-1")))

        compose.onNodeWithText("No service due.").assertIsDisplayed()
        compose.onNodeWithText("items due soon", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the error state offers try again and reports the retry`() {
        var retries = 0
        render(GearUiState(loading = false, error = true), onRetry = { retries += 1 })

        compose.onNodeWithText("Gear could not be loaded.").assertIsDisplayed()
        compose.onNodeWithText("Check the connection and try again.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun `never loaded disables try again with the reason as text`() {
        render(GearUiState(loading = false, never = true))

        compose.onNodeWithText("Offline. Nothing loaded yet.").assertIsDisplayed()
        compose.onNodeWithText("Gear loads with your first sync. Connect to start it.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsNotEnabled()
        compose.onNodeWithText("Needs a connection.").assertIsDisplayed()
    }

    @Test
    fun `the empty state says where gear is added and offers no button`() {
        val empty = gearSnapshot(gearDiver("diver-1", "Mira", emptyList()))
        render(state(empty, selected = setOf("diver-1")))

        compose.onNodeWithText("No gear yet").assertIsDisplayed()
        compose.onNodeWithText("Gear you add in Dive Hub on the web shows here, with its service dates.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithText("In use").assertDoesNotExist()
    }

    @Test
    fun `offline shows the cached line with its sync time`() {
        val cached = state(gearSnapshot(gearDiver("diver-1", "Mira", gearMixedItems())), selected = setOf("diver-1"))
            .copy(offline = true, syncedAt = "2026-12-19T13:02:00Z")
        render(cached)

        compose.onNodeWithText("Offline \u00b7 showing gear from 19 Dec 2026, 14:02").assertIsDisplayed()
        compose.onNodeWithText("1 item needs service").assertIsDisplayed()
    }

    @Test
    fun `loading shows the segment and the loading label after the skeleton delay`() {
        render(GearUiState(loading = true))
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithText("In use").assertIsDisplayed()
        compose.onNodeWithText("Past gear").assertIsDisplayed()
        compose.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }
}
