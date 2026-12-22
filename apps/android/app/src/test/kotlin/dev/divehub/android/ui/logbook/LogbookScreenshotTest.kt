package dev.divehub.android.ui.logbook

import android.provider.Settings
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemGasesItem
import dev.divehub.api.models.DiveListViewDivesItemParticipantsItem
import dev.divehub.api.models.DiveListViewDivesItemSite
import dev.divehub.api.models.DiveListViewMonthsItem
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.api.models.DiveProfileView
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.ProviderDirectory
import dev.divehub.shared.logbook.toggleFilter
import dev.divehub.shared.sync.SyncProgress
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.util.TimeZone
import javax.imageio.ImageIO
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The contract-visible logbook states as pictures (ADR 0040): the "Show only" filters in their sheet, a row without a
 * Recording, and the states that have no list. They are rendered from a fixed state, so a drawing change shows up as a
 * changed image.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class LogbookScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        // A still skeleton: the pulse is ADR 0064 motion, and a moving bar is not a stable golden.
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(previousZone)
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun `filter counts`() {
        render(page(dives = listOf(reef), filters = emptySet()))
        compose.onNodeWithText("No recording\u00A03").assertDoesNotExist()
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("No recording\u00A03").assertIsDisplayed()
        capture("logbook_filters.png")
    }

    @Test
    fun `an applied filter is visible while the sheet is closed`() {
        render(
            page(
                dives = listOf(withFindings),
                filters = setOf(LogbookFilter.WITH_FINDINGS, LogbookFilter.CHANGED_SINCE_SENT),
                matching = 3,
            ),
        )
        compose.onNodeWithText("With findings\u00A02").assertIsSelected()
        compose.onAllNodesWithText("With findings\u00A02").onFirst().assertIsDisplayed()
        compose.onNodeWithContentDescription("Filters, 2 selected").assertIsDisplayed()
        capture("logbook_filter_badge.png")
    }

    @Test
    fun `an applied filter is checked in the sheet`() {
        render(page(dives = listOf(noRecording), filters = setOf(LogbookFilter.NO_RECORDING), matching = 3))
        compose.onNodeWithContentDescription("Filters, 1 selected").performClick()
        compose.onAllNodesWithText("No recording\u00A03").onLast().assertIsSelected()
        compose.onNodeWithText("Show 3 dives").assertIsDisplayed()
        compose.onNodeWithText("Clear all").assertIsDisplayed()
        capture("logbook_filters_applied.png")
    }

    @Test
    fun `the offline filter note lives in the sheet`() {
        render(
            page(dives = listOf(reef), filters = emptySet())
                .copy(paged = false, filterUnavailable = true),
        )
        val note = "This filter needs a connection. Showing the dives synced on this device."
        compose.onNodeWithText(note).assertDoesNotExist()
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText(note).assertIsDisplayed()
        compose.onNodeWithText("Not in SSI\u00A05").assertIsNotEnabled()
        capture("logbook_filters_offline.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the action and the sheet in the dark scheme`() {
        val state = page(
            dives = listOf(withFindings),
            filters = setOf(LogbookFilter.WITH_FINDINGS, LogbookFilter.CHANGED_SINCE_SENT),
            matching = 3,
        )
        render(state, darkTheme = true)
        compose.onNodeWithContentDescription("Filters, 2 selected").assertIsDisplayed()
        capture("logbook_filter_badge_dark.png")
        compose.onNodeWithContentDescription("Filters, 2 selected").performClick()
        compose.onAllNodesWithText("With findings\u00A02").onLast().assertIsSelected()
        capture("logbook_filters_dark.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w320dp-h640dp-xxhdpi", fontScale = 2f)
    fun `the sheet at 320 dp and 200 percent text in German`() {
        render(page(dives = listOf(reef), filters = setOf(LogbookFilter.NO_RECORDING), matching = 3))
        compose.onNodeWithContentDescription("Filter, 1 ausgewählt").assertIsDisplayed()
        capture("logbook_filter_badge_narrow_de.png")
        compose.onNodeWithContentDescription("Filter, 1 ausgewählt").performClick()
        val chip = compose.onAllNodesWithText("Keine Aufzeichnung\u00A03").onLast()
        chip.performScrollTo().assertIsDisplayed().assertIsSelected()
        chip.assertHeightIsAtLeast(48.dp)
        capture("logbook_filters_narrow_de.png")
        val action = compose.onNodeWithText("3 Tauchgänge zeigen")
        action.performScrollTo().assertIsDisplayed()
        val root = compose.onAllNodes(isRoot()).onLast().getBoundsInRoot()
        val bounds = action.getBoundsInRoot()
        assertTrue(
            "expected the primary action inside the sheet: $bounds in $root",
            bounds.top >= 0.dp && bounds.bottom <= root.bottom + 0.5.dp,
        )
        capture("logbook_filters_narrow_de_action.png")
    }

    @Test
    fun `the sheet stays open while a filter read clears the page`() {
        var state by mutableStateOf(page(dives = listOf(reef), filters = emptySet()))
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LogbookScreen(
                    state = state,
                    units = "metric",
                    onRefresh = {},
                    onRetry = {},
                    onShowAll = {},
                    onLoadMore = {},
                    onToggleFilter = { filter ->
                        state = state.copy(
                            loading = false,
                            data = null,
                            filters = toggleFilter(state.filters, filter),
                        )
                    },
                    onOpenDive = {},
                )
            }
        }
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("No recording\u00A03").performClick()
        compose.onNodeWithText("Show only").assertIsDisplayed()
        compose.onNodeWithContentDescription("Filters, 1 selected").assertExists()
    }

    @Test
    fun `the sheet does not reopen when counts return`() {
        var state by mutableStateOf(page(dives = listOf(reef), filters = emptySet()))
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LogbookScreen(
                    state = state,
                    units = "metric",
                    onRefresh = {},
                    onRetry = {},
                    onShowAll = {},
                    onLoadMore = {},
                    onToggleFilter = {},
                    onOpenDive = {},
                )
            }
        }
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("Show only").assertIsDisplayed()

        val noCounts = DiveListViewCounts(0, 0, 0, 0, 0)
        state = state.copy(data = state.data!!.copy(counts = noCounts), lastCounts = noCounts)
        compose.onNodeWithText("Show only").assertDoesNotExist()

        state = page(dives = listOf(reef), filters = emptySet())
        compose.onNodeWithText("Show only").assertDoesNotExist()
    }

    @Test
    fun `the chips follow the page the list is showing`() {
        val seenCounts = DiveListViewCounts(0, 0, 0, 0, 0)
        render(page(dives = listOf(reef), filters = emptySet()).copy(lastCounts = seenCounts))
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("No recording\u00A03").assertIsDisplayed()
    }

    @Test
    fun `a row without a recording`() {
        render(page(dives = listOf(noRecording), filters = setOf(LogbookFilter.NO_RECORDING)))
        compose.onNodeWithContentDescription("No recording", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("from SSI", substring = true, useUnmergedTree = true).assertIsDisplayed()
        capture("logbook_no_recording_row.png")
    }

    @Test
    fun `a row whose Dive has findings carries no findings text`() {
        render(page(dives = listOf(withFindings), filters = setOf(LogbookFilter.WITH_FINDINGS)))
        compose.onNodeWithText("2 findings").assertDoesNotExist()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        capture("logbook_row_with_findings.png")
    }

    @Test
    fun `a server-answered filter shows a loading row while the next page appends`() {
        render(
            page(dives = listOf(reef), filters = setOf(LogbookFilter.CHANGED_SINCE_SENT), matching = 7)
                .copy(loadingPage = true),
        )
        compose.onNodeWithText("7 of 312 dives").assertIsDisplayed()
        compose.onNodeWithText("Loading more dives…").assertIsDisplayed()
        capture("logbook_appending.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the appending row in dark`() {
        render(
            page(dives = listOf(reef), filters = setOf(LogbookFilter.CHANGED_SINCE_SENT), matching = 7)
                .copy(loadingPage = true),
            darkTheme = true,
        )
        compose.onNodeWithText("Loading more dives…").assertIsDisplayed()
        capture("logbook_appending_dark.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the appending row at 320 dp and 200 percent in German`() {
        render(
            page(dives = listOf(reef), filters = setOf(LogbookFilter.CHANGED_SINCE_SENT), matching = 7)
                .copy(loadingPage = true),
            fontScale = 2f,
        )
        compose.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Weitere Tauchgänge werden geladen…"))
        compose.onNodeWithText("Weitere Tauchgänge werden geladen…").assertIsDisplayed()
        capture("logbook_appending_narrow_de.png")
    }

    @Test
    fun `a failed page keeps the rows and offers a retry inline`() {
        render(
            page(dives = listOf(reef), filters = setOf(LogbookFilter.CHANGED_SINCE_SENT), matching = 7)
                .copy(pageError = true),
        )
        compose.onNodeWithText("7 of 312 dives").assertIsDisplayed()
        compose.onNodeWithText("Lighthouse Reef").assertIsDisplayed()
        compose.onNodeWithText("Couldn’t load more dives.").assertIsDisplayed()
        compose.onNodeWithText("The dives already shown stay on screen.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsDisplayed()
        capture("logbook_page_error.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the failed page in dark`() {
        render(
            page(dives = listOf(reef), filters = setOf(LogbookFilter.CHANGED_SINCE_SENT), matching = 7)
                .copy(pageError = true),
            darkTheme = true,
        )
        compose.onNodeWithText("Couldn’t load more dives.").assertIsDisplayed()
        capture("logbook_page_error_dark.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the failed page at 320 dp and 200 percent in German`() {
        render(
            page(dives = listOf(reef), filters = setOf(LogbookFilter.CHANGED_SINCE_SENT), matching = 7)
                .copy(pageError = true),
            fontScale = 2f,
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        compose.onNodeWithText("Weitere Tauchgänge konnten nicht geladen werden.").assertExists()
        capture("logbook_page_error_narrow_de.png")
    }

    @Test
    fun `the end of a server-answered list states its total`() {
        render(
            page(
                dives = sevenMatching,
                filters = setOf(LogbookFilter.CHANGED_SINCE_SENT),
                total = 7,
                matching = 7,
            ),
        )
        compose.onNodeWithText("7 of 312 dives").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("7 dives in all"))
        compose.onNodeWithText("7 dives in all").assertIsDisplayed()
        capture("logbook_page_end.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the end of the list in dark`() {
        render(
            page(
                dives = sevenMatching,
                filters = setOf(LogbookFilter.CHANGED_SINCE_SENT),
                total = 7,
                matching = 7,
            ),
            darkTheme = true,
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("7 dives in all"))
        compose.onNodeWithText("7 dives in all").assertIsDisplayed()
        capture("logbook_page_end_dark.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the end of the list at 320 dp and 200 percent in German`() {
        render(
            page(
                dives = sevenMatching,
                filters = setOf(LogbookFilter.CHANGED_SINCE_SENT),
                total = 7,
                matching = 7,
            ),
            fontScale = 2f,
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("7 Tauchgänge insgesamt"))
        compose.onNodeWithText("7 Tauchgänge insgesamt").assertIsDisplayed()
        capture("logbook_page_end_narrow_de.png")
    }

    @Test
    fun `the sync line says it is polling and when the store was last filled`() {
        render(page(dives = listOf(reef), filters = emptySet()).copy(syncedAt = "2026-11-18T12:00:00Z"))
        compose.onNodeWithText("Polling — last synced 18 Nov 2026, 13:00.").assertIsDisplayed()
        capture("logbook_synced.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the polling sync line at 320 dp and 200 percent`() {
        render(
            page(dives = listOf(reef), filters = emptySet()).copy(syncedAt = "2026-11-18T12:00:00Z"),
            fontScale = 2f,
        )
        compose.onNodeWithText("Polling — last synced 18 Nov 2026, 13:00.").assertIsDisplayed()
        capture("logbook_polling_narrow_2x.png")
    }

    @Test
    fun `while connected the sync line stays quiet`() {
        render(
            page(dives = listOf(reef), filters = emptySet()).copy(
                syncedAt = "2026-11-18T12:00:00Z",
                connected = true,
            ),
        )
        compose.onNodeWithText("Polling", substring = true).assertDoesNotExist()
    }

    @Test
    fun `offline with a cache shows the stored dives and their age`() {
        render(page(dives = listOf(reef), filters = emptySet()).copy(syncedAt = "2026-11-18T12:00:00Z", offline = true))
        compose.onNodeWithText("No connection. Showing dives synced as of 18 Nov 2026, 13:00.").assertIsDisplayed()
        compose.onNodeWithText("Lighthouse Reef").assertIsDisplayed()
        capture("logbook_offline_cached.png")
    }

    @Test
    fun `offline before the first sync is an empty state, not a stale list`() {
        render(LogbookUiState(loading = false, offline = true))
        compose.onNodeWithText("Check your connection and try again.").assertIsDisplayed()
        capture("logbook_offline_empty.png")
    }

    @Test
    fun `the pre-sync loading state counts the dives being synced`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = 130, detailedDives = 42),
            ),
        )
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Syncing your dives… 42\u00A0of\u00A0130").assertIsDisplayed()
        capture("logbook_sync_progress.png")
    }

    @Test
    fun `the syncing state before any dive count is known`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true),
            ),
        )
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Syncing your dives…").assertIsDisplayed()
        compose.onNodeWithText("You can leave this screen; the sync continues.").assertIsDisplayed()
        capture("logbook_sync_starting.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the syncing state before any dive count in dark`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true),
            ),
            darkTheme = true,
        )
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Syncing your dives…").assertIsDisplayed()
        capture("logbook_sync_starting_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the counted sync progress in dark`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = 130, detailedDives = 42),
            ),
            darkTheme = true,
        )
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Syncing your dives… 42\u00A0of\u00A0130").assertIsDisplayed()
        capture("logbook_sync_progress_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the syncing state before any dive count at 320 dp and 200 percent in German`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true),
            ),
            fontScale = 2f,
        )
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Deine Tauchgänge werden synchronisiert…").assertIsDisplayed()
        capture("logbook_sync_starting_narrow_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the counted sync progress at 320 dp and 200 percent in German`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = 130, detailedDives = 42),
            ),
            fontScale = 2f,
        )
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Deine Tauchgänge werden synchronisiert… 42\u00A0von\u00A0130").assertIsDisplayed()
        capture("logbook_sync_progress_narrow_de.png")
    }

    @Test
    fun `a dive whose profiles are still syncing carries its own marker`() {
        render(page(dives = listOf(reef), filters = emptySet()).copy(profilePending = setOf(reef.id)))
        compose.onNodeWithContentDescription("Profile syncing", substring = true, useUnmergedTree = true).assertIsDisplayed()
        capture("logbook_profile_pending.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the logbook in dark`() {
        render(page(dives = listOf(reef), filters = emptySet()), darkTheme = true)
        compose.onNodeWithText("Lighthouse Reef").assertIsDisplayed()
        capture("logbook_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the dark summary golden is drawn in the theme text tone`() {
        render(page(dives = listOf(reef), filters = emptySet()), darkTheme = true)
        compose.onNodeWithTag("logbook-summary").captureRoboImage("src/test/screenshots/logbook_dark_summary.png")
        val image = ImageIO.read(File("src/test/screenshots/logbook_dark_summary.png"))
        var brightest = 0.0
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val rgb = image.getRGB(x, y)
                val luminance = listOf(16, 8, 0).mapIndexed { index, shift ->
                    val channel = ((rgb shr shift) and 0xFF) / 255.0
                    val linear = if (channel <= 0.04045) channel / 12.92 else Math.pow((channel + 0.055) / 1.055, 2.4)
                    linear * listOf(0.2126, 0.7152, 0.0722)[index]
                }.sum()
                if (luminance > brightest) brightest = luminance
            }
        }
        assertTrue(
            "dark summary figures should reach the theme text tone; brightest pixel was $brightest",
            brightest > 0.6,
        )
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the logbook at 320 dp and 200 percent`() {
        render(page(dives = crowded, filters = emptySet()), fontScale = 2f)
        compose.onNodeWithText("Tauchplatz an der Steilküste von Gozo").assertIsDisplayed()
        compose.onNodeWithContentDescription("Filters").assertIsDisplayed()
        capture("logbook_narrow_2x.png")
    }

    @Test
    fun `dive numbers and their figures line up down the list`() {
        render(page(dives = numbers, filters = emptySet()))
        compose.onNodeWithText("1000").assertIsDisplayed()
        capture("logbook_numbers.png")
    }

    @Test
    fun `an empty logbook offers the way on`() {
        var refreshed = 0
        render(emptyLogbook(), onRefresh = { refreshed++ })
        compose.onNodeWithText("No dives yet").assertIsDisplayed()
        compose.onNodeWithText("Refresh").performClick()
        assert(refreshed == 1) { "Refresh calls the screen's onRefresh, not another action" }
        capture("logbook_empty.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `a filtered logbook with no match says why under the summary`() {
        render(
            page(dives = emptyList(), filters = setOf(LogbookFilter.WITH_FINDINGS), total = 0),
            fontScale = 2f,
        )
        compose.onNodeWithText("No dives match these filters: With findings.").assertIsDisplayed()
        compose.onNodeWithText("Show all dives").assertIsDisplayed()
        capture("logbook_no_match.png")
    }

    @Test
    fun `a server error says what happened`() {
        render(LogbookUiState(loading = false, error = ErrorCodes.SERVER_ERROR))
        compose.onNodeWithText("The instance had a problem. Try again later.").assertIsDisplayed()
        capture("logbook_error.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the dark error state`() {
        render(LogbookUiState(loading = false, error = ErrorCodes.SERVER_ERROR), darkTheme = true)
        compose.onNodeWithText("The instance had a problem. Try again later.").assertIsDisplayed()
        capture("logbook_dark_error.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the german logbook at 320 dp and 200 percent with crowded names`() {
        render(page(dives = crowded, filters = emptySet()), fontScale = 2f)
        compose.onNodeWithContentDescription("Filter").assertIsDisplayed()
        compose.onNodeWithText("Tauchplatz an der Steilküste von Gozo").assertIsDisplayed()
        capture("logbook_de_narrow_2x.png")
    }

    @Test
    fun `the list scrolls under a stuck month heading`() {
        val dives = (1..16).map { index ->
            val april = index <= 8
            val month = if (april) "04" else "03"
            val day = if (april) 9 - index else 25 - index
            dive(
                id = "d$index",
                number = index,
                startsAt = "2026-$month-%02dT09:00:00Z".format(day),
                site = "Site $index",
                maxDepthM = 20.0,
                profile = null,
            )
        }
        render(list(dives), initialFirstVisibleItemIndex = 4)
        compose.waitForIdle()

        compose.onNodeWithText("Site 1").assertDoesNotExist()
        compose.onNodeWithText("March 2026").assertIsDisplayed()
        capture("logbook_scrolled.png")
    }

    @Test
    fun `the refresh spinner is drawn only for the user gesture`() {
        render(page(dives = listOf(reef), filters = emptySet()).copy(refreshing = true))
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun `a sync write does not put the refresh spinner on screen`() {
        render(page(dives = listOf(reef), filters = emptySet()))
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Test
    fun `the logbook while it loads`() {
        render(LogbookUiState(loading = true))
        compose.mainClock.advanceTimeBy(250)
        compose.onAllNodesWithContentDescription("Loading…").onFirst().assertExists()
        capture("logbook_loading.png")
    }

    @Test
    fun `the default logbook in light`() {
        render(page(dives = listOf(reef), filters = emptySet()))
        compose.onNodeWithText("Lighthouse Reef").assertIsDisplayed()
        capture("logbook_default_light.png")
    }

    @Test
    fun `a failed refresh keeps the list and says so`() {
        render(page(dives = listOf(reef), filters = emptySet()).copy(error = ErrorCodes.SERVER_ERROR))
        compose.onNodeWithText("The list could not be refreshed.").assertIsDisplayed()
        compose.onNodeWithText("Showing the last sync.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsDisplayed()
        capture("logbook_refresh_error.png")
    }

    private fun render(
        state: LogbookUiState,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        onRefresh: () -> Unit = {},
        listState: LazyListState? = null,
        initialFirstVisibleItemIndex: Int = 0,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    LogbookScreen(
                        state = state,
                        units = "metric",
                        onRefresh = onRefresh,
                        onRetry = {},
                        onShowAll = {},
                        onLoadMore = {},
                        onToggleFilter = {},
                        onOpenDive = {},
                        listState = listState
                            ?: rememberLazyListState(initialFirstVisibleItemIndex = initialFirstVisibleItemIndex),
                    )
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }

    private fun numberDive(
        id: String,
        number: Int,
        startsAt: String,
        site: String,
        maxDepthM: Double,
        durationSeconds: Double,
    ) = dive(
        id = id,
        number = number,
        startsAt = startsAt,
        site = site,
        maxDepthM = maxDepthM,
        durationSeconds = durationSeconds,
        profile = DiveProfileView(
            depthsM = listOf(0.0, maxDepthM / 2, maxDepthM, maxDepthM / 3, 0.0),
            spanSeconds = durationSeconds,
            ascentBands = emptyList(),
        ),
    )

    private fun emptyLogbook() = LogbookUiState(
        loading = false,
        data = DiveListView(
            dives = emptyList(),
            total = 0,
            counts = DiveListViewCounts(
                noRecording = 0,
                noSite = 0,
                withFindings = 0,
                notAtProvider = 0,
                changedSinceSent = 0,
            ),
            totals = DiveListViewTotals(dives = 0, durationSeconds = 0.0, deepestM = null, lastDiveAt = null),
            months = emptyList(),
        ),
    )

    private fun list(dives: List<DiveListViewDivesItem>): LogbookUiState {
        val months = dives.groupBy { it.startsAt.substring(0, 7) }
            .map { (month, rows) -> DiveListViewMonthsItem(month, rows.size, rows.sumOf { it.durationSeconds }) }
        val data = DiveListView(
            dives = dives,
            total = dives.size,
            counts = DiveListViewCounts(0, 0, 0, 0, 0),
            totals = DiveListViewTotals(
                dives = dives.size,
                durationSeconds = dives.sumOf { it.durationSeconds },
                deepestM = dives.maxOfOrNull { it.maxDepthM ?: 0.0 },
                lastDiveAt = dives.firstOrNull()?.startsAt,
            ),
            months = months,
        )
        return LogbookUiState(
            loading = false,
            filters = emptySet(),
            data = data,
            lastCounts = data.counts,
        )
    }

    private fun page(
        dives: List<DiveListViewDivesItem>,
        filters: Set<LogbookFilter>,
        total: Int = 312,
        matching: Int = total,
    ): LogbookUiState {
        val data = DiveListView(
            dives = dives,
            total = matching,
            counts = DiveListViewCounts(
                noRecording = 3,
                noSite = 1,
                withFindings = 2,
                notAtProvider = 5,
                changedSinceSent = 7,
            ),
            totals = DiveListViewTotals(
                dives = 312,
                durationSeconds = 648_000.0,
                deepestM = 40.2,
                lastDiveAt = "2026-04-02T09:00:00Z",
            ),
            months = listOf(
                DiveListViewMonthsItem("2026-04", 9, 27_000.0),
                DiveListViewMonthsItem("2026-03", 12, 36_000.0),
            ),
        )
        return LogbookUiState(
            loading = false,
            // The two Push-backed filters are answered by the API, which appends pages; the others are the store's.
            paged = filters.any { filter ->
                filter == LogbookFilter.CHANGED_SINCE_SENT || filter == LogbookFilter.NOT_AT_PROVIDER
            },
            filters = filters,
            data = data,
            lastCounts = data.counts,
            providers = ProviderDirectory(names = mapOf("ssi" to "SSI"), connected = listOf("SSI")),
        )
    }

    private val reef = dive(
        id = "reef",
        number = 42,
        startsAt = "2026-04-02T09:00:00Z",
        site = "Lighthouse Reef",
        maxDepthM = 24.3,
        gases = listOf(DiveListViewDivesItemGasesItem(o2 = 32.0, he = 0.0)),
        participants = listOf(
            DiveListViewDivesItemParticipantsItem("diver-2", "Ada Byron", "buddy"),
            DiveListViewDivesItemParticipantsItem("diver-3", "Bo Chen", "guide"),
        ),
        profile = DiveProfileView(
            depthsM = listOf(0.0, 5.0, 14.0, 24.3, 18.0, 9.0, 3.0, 0.0),
            spanSeconds = 3_000.0,
            ascentBands = listOf(
                listOf(JsonPrimitive(2_400.0), JsonPrimitive(2_700.0), JsonPrimitive(2)),
            ),
        ),
    )

    private val sevenMatching = (1..7).map { index ->
        dive(
            id = "match-$index",
            number = 43 - index,
            startsAt = "2026-04-%02dT09:00:00Z".format(9 - index),
            site = if (index == 1) "Lighthouse Reef" else "Site $index",
            maxDepthM = 24.3 - index,
            profile = null,
        )
    }

    private val noRecording = dive(
        id = "typed",
        number = 9,
        startsAt = "2026-03-30T11:00:00Z",
        site = null,
        recordings = 0,
        fromProvider = "ssi",
        maxDepthM = 12.0,
        profile = null,
    )

    private val numbers = listOf(
        numberDive("nine", 9, "2026-04-02T09:00:00Z", "Lighthouse Reef", 8.4, 1_500.0),
        numberDive("forty-two", 42, "2026-04-10T10:30:00Z", "Blue Hole", 12.0, 3_000.0),
        numberDive("seventy-seven", 77, "2026-04-18T14:00:00Z", "Lighthouse Reef", 24.3, 4_200.0),
        dive(
            id = "thousand",
            number = 1_000,
            startsAt = "2026-04-26T16:15:00Z",
            site = "Blue Hole",
            maxDepthM = 40.2,
            durationSeconds = 5_400.0,
            participants = listOf(
                DiveListViewDivesItemParticipantsItem("diver-2", "Anneliese Bergström", "buddy"),
                DiveListViewDivesItemParticipantsItem("diver-3", "Maximilian von Hohenstein", "guide"),
                DiveListViewDivesItemParticipantsItem("diver-4", "Charlotte Wilhelmine", "buddy"),
                DiveListViewDivesItemParticipantsItem("diver-5", "Friedrich-Alexander", "buddy"),
            ),
            profile = DiveProfileView(
                depthsM = listOf(0.0, 20.0, 40.2, 18.0, 0.0),
                spanSeconds = 5_400.0,
                ascentBands = emptyList(),
            ),
        ),
    )

    private val crowded = listOf(
        dive(
            id = "crowded",
            number = 1_000,
            startsAt = "2026-04-02T09:00:00Z",
            site = "Tauchplatz an der Steilküste von Gozo",
            maxDepthM = 40.2,
            durationSeconds = 5_400.0,
            participants = listOf(
                DiveListViewDivesItemParticipantsItem("diver-2", "Anneliese Bergström", "buddy"),
                DiveListViewDivesItemParticipantsItem("diver-3", "Maximilian von Hohenstein", "guide"),
                DiveListViewDivesItemParticipantsItem("diver-4", "Charlotte Wilhelmine", "buddy"),
                DiveListViewDivesItemParticipantsItem("diver-5", "Friedrich-Alexander", "buddy"),
            ),
            profile = DiveProfileView(
                depthsM = listOf(0.0, 12.0, 28.0, 40.2, 20.0, 6.0, 0.0),
                spanSeconds = 5_400.0,
                ascentBands = emptyList(),
            ),
        ),
    )

    private val withFindings = dive(
        id = "findings",
        number = 77,
        startsAt = "2026-03-12T14:30:00Z",
        site = "Blue Hole",
        maxDepthM = 31.4,
        findings = 2,
        surfaceIntervalSeconds = 1_800.0,
        profile = DiveProfileView(
            depthsM = listOf(0.0, 10.0, 20.0, 31.4, 12.0, 0.0),
            spanSeconds = 2_400.0,
            ascentBands = emptyList(),
        ),
    )

    private fun dive(
        id: String,
        number: Int,
        startsAt: String,
        site: String?,
        maxDepthM: Double,
        recordings: Int = 1,
        durationSeconds: Double = 3_000.0,
        fromProvider: String? = null,
        findings: Int = 0,
        surfaceIntervalSeconds: Double? = null,
        gases: List<DiveListViewDivesItemGasesItem> = emptyList(),
        participants: List<DiveListViewDivesItemParticipantsItem> = emptyList(),
        profile: DiveProfileView?,
    ) = DiveListViewDivesItem(
        id = id,
        diverId = "diver",
        number = number,
        startsAt = startsAt,
        utcOffsetSeconds = 7_200,
        utcOffsetSource = "device",
        durationSeconds = durationSeconds,
        maxDepthM = maxDepthM,
        avgDepthM = maxDepthM / 2,
        site = site?.let { DiveListViewDivesItemSite(id = "site-$id", name = it) },
        findings = findings,
        recordings = recordings,
        fromProvider = fromProvider,
        gases = gases,
        surfaceIntervalSeconds = surfaceIntervalSeconds,
        participants = participants,
        waiting = emptyList(),
        profile = profile,
    )
}
