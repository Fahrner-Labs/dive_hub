package dev.divehub.android.ui.home

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.EquipmentDueDueMonths
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.sync.SyncProgress
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class HomeScreenTest {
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

    @Test
    fun `the default home shows the figures, the next due service and the latest three dives`() {
        var opened: String? = null
        var showedAll = 0
        render(
            logbook = homeLogbook(),
            due = HomeDueState(due = listOf(homeDueItem())),
            onOpenDive = { opened = it.id },
            onShowAll = { showedAll += 1 },
        )

        compose.onAllNodesWithText("142").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Next step").assertIsDisplayed()
        compose.onNodeWithText("Regulator: service due soon").assertIsDisplayed()
        compose.onNodeWithText("Due Jan 2027, 8 dives left on the interval.").assertIsDisplayed()
        compose.onNodeWithText("Record the service in the web app.").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithText("Canyon").assertIsDisplayed()

        compose.onNodeWithText("Blue Hole").performClick()
        compose.onNodeWithText("Show all dives").performScrollTo().performClick()
        assertEquals("dive-46", opened)
        assertEquals(1, showedAll)
    }

    @Test
    fun `only the latest three dives are shown`() {
        val fourth = homeDive(id = "dive-43", number = 43, site = "Shark Reef", startsAt = "2026-12-01T09:05:00Z")
        render(
            logbook = homeLogbook(dives = homeRecent + fourth),
            due = HomeDueState(),
        )

        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithText("Shark Reef").assertDoesNotExist()
    }

    @Test
    fun `nothing due leaves the next step block out`() {
        render(logbook = homeLogbook(), due = HomeDueState(due = emptyList()))

        compose.onNodeWithText("Next step").assertDoesNotExist()
        compose.onNodeWithText("Recent dives").assertIsDisplayed()
    }

    @Test
    fun `an overdue cylinder test is a danger notice with the safety sentence`() {
        val overdue = homeDueItem(
            itemName = "Cylinder",
            scheduleName = "test",
            category = "cylinder",
            state = "overdue",
            reason = "due 2026-11",
            months = EquipmentDueDueMonths("2026-11-15", -10, "overdue"),
            dives = null,
        )
        render(logbook = homeLogbook(), due = HomeDueState(due = listOf(overdue)))

        compose.onNodeWithText("Cylinder test overdue").assertIsDisplayed()
        compose.onNodeWithText("Due Nov 2026. Do not fill it until the test is done.").assertIsDisplayed()
    }

    @Test
    fun `more due services append their count to the body`() {
        render(
            logbook = homeLogbook(),
            due = HomeDueState(due = listOf(homeDueItem(), homeDueItem(itemName = "BCD"), homeDueItem(itemName = "Wing"))),
        )

        compose.onNodeWithText("Due Jan 2027, 8 dives left on the interval. 2 more services are due.").assertIsDisplayed()
    }

    @Test
    fun `a failed reminder read keeps the dives and offers try again`() {
        var retried = 0
        render(
            logbook = homeLogbook(),
            due = HomeDueState(error = true),
            onRetryDue = { retried += 1 },
        )

        compose.onNodeWithText("Service reminders could not be loaded.").assertIsDisplayed()
        compose.onNodeWithText("Your dives are up to date. Due services may be missing here.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        assertEquals(1, retried)
    }

    @Test
    fun `the loading state shows real labels and the skeleton after its delay`() {
        render(logbook = homeLogbook(loading = true, hasData = false), due = HomeDueState())

        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag(HomeLoadingSkeletonTag).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag(HomeLoadingSkeletonTag).assertIsDisplayed()
        compose.onNodeWithText("Recent dives").assertIsDisplayed()
        compose.onNodeWithText("142").assertDoesNotExist()
    }

    @Test
    fun `the first sync shows the same progress tile as the logbook`() {
        render(
            logbook = homeLogbook(loading = true).copy(
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = 142, detailedDives = 40),
            ),
            due = HomeDueState(),
        )

        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Syncing your dives… 40\u00A0of\u00A0142").assertIsDisplayed()
        compose.onNodeWithText("You can leave this screen; the sync continues.").assertIsDisplayed()
    }

    @Test
    fun `an empty logbook offers refresh`() {
        var refreshed = 0
        render(
            logbook = homeLogbook(dives = emptyList(), total = 0),
            due = HomeDueState(),
            onRefresh = { refreshed += 1 },
        )

        compose.onNodeWithText("No dives yet").assertIsDisplayed()
        compose.onNodeWithText("Dives appear here after the first sync.").assertIsDisplayed()
        compose.onNodeWithText("Refresh").performClick()
        assertEquals(1, refreshed)
    }

    @Test
    fun `offline with cached dives keeps the list and hides the reminders`() {
        render(
            logbook = homeLogbook(offline = true),
            due = HomeDueState(due = listOf(homeDueItem()), error = true),
        )

        compose.onNodeWithText("No connection. Showing dives synced as of 12 Dec 2026, 15:02.").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithText("Next step").assertDoesNotExist()
    }

    @Test
    fun `offline before the first sync is an empty state`() {
        var refreshed = 0
        render(
            logbook = homeLogbook(loading = false, offline = true, hasData = false),
            due = HomeDueState(),
            onRefresh = { refreshed += 1 },
        )

        compose.onNodeWithText("No connection").assertIsDisplayed()
        compose.onNodeWithText("Check your connection and try again.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, refreshed)
    }

    @Test
    fun `a server error says what happened`() {
        var refreshed = 0
        render(
            logbook = homeLogbook(loading = false, error = ErrorCodes.SERVER_ERROR),
            due = HomeDueState(),
            onRefresh = { refreshed += 1 },
        )

        compose.onNodeWithText("Something went wrong").assertIsDisplayed()
        compose.onNodeWithText("The instance had a problem. Try again later.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, refreshed)
    }

    @Test
    fun `a failed refresh keeps the dives and says so`() {
        var refreshed = 0
        render(
            logbook = homeLogbook().copy(error = ErrorCodes.SERVER_ERROR),
            due = HomeDueState(),
            onRefresh = { refreshed += 1 },
        )

        compose.onNodeWithText("Home could not be refreshed.").assertIsDisplayed()
        compose.onNodeWithText("Showing the dives from the last sync.").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        assertEquals(1, refreshed)
    }

    private fun render(
        logbook: dev.divehub.android.ui.logbook.LogbookUiState,
        due: HomeDueState,
        onRefresh: () -> Unit = {},
        onRetryDue: () -> Unit = {},
        onShowAll: () -> Unit = {},
        onOpenDive: (dev.divehub.api.models.DiveListViewDivesItem) -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale)) {
                    HomeScreen(
                        logbook = logbook,
                        due = due,
                        units = "metric",
                        onRefresh = onRefresh,
                        onRetryDue = onRetryDue,
                        onShowAll = onShowAll,
                        onOpenDive = onOpenDive,
                    )
                }
            }
        }
    }
}
