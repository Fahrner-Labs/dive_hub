package dev.divehub.android.ui.logbook

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemSite
import dev.divehub.api.models.DiveListViewMonthsItem
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.LogbookPaging
import dev.divehub.shared.logbook.ProviderDirectory
import dev.divehub.shared.sync.SyncProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The continuous logbook list (FAH-341, FAH-824): month headings separate the groups, a Dive the User came back from is
 * scrolled into view, and a server-answered filter appends pages, reports a failed page inline and states its end.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class LogbookScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `dives stand under their month headings`() {
        render(
            state(
                listOf(
                    dive("apr", "2026-04-02T09:00:00Z", "April Reef"),
                    dive("mar", "2026-03-02T09:00:00Z", "March Reef"),
                ),
            ),
        )

        compose.onNodeWithText("April 2026").assertIsDisplayed()
        compose.onNodeWithText("March 2026").assertIsDisplayed()
        compose.onNodeWithText("April Reef").assertIsDisplayed()
        compose.onNodeWithText("March Reef").assertIsDisplayed()
    }

    @Test
    fun `a dive returned to is scrolled into view under its month`() {
        var handled = false
        render(
            state(dives = fortyDives()),
            focusDiveId = "d31",
            onFocusHandled = { handled = true },
        )
        compose.waitForIdle()

        compose.onNodeWithText("Site 31").assertIsDisplayed()
        // The month heading sticks to the top, so the row still says which month it belongs to...
        val header = compose.onNodeWithText("March 2026").getBoundsInRoot()
        // ...and the returned row starts below it instead of under the pinned heading.
        val row = compose.onNodeWithText("Site 31").getBoundsInRoot()
        assertTrue("row top ${row.top} above header bottom ${header.bottom}", row.top >= header.bottom)
        assertTrue(handled)
    }

    @Test
    fun `the list scroll position survives a saved-state restore`() {
        val restoration = StateRestorationTester(compose)
        val state = state(dives = fortyDives())
        restoration.setContent {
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
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToIndex(4)
        compose.waitForIdle()
        compose.onNodeWithText("Site 1").assertDoesNotExist()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        compose.onNodeWithText("Site 1").assertDoesNotExist()
    }

    @Test
    fun `a focus the filter does not show is cleared without a scroll`() {
        var handled = false
        render(
            state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef"))),
            focusDiveId = "missing",
            onFocusHandled = { handled = true },
        )
        compose.waitForIdle()

        assertTrue(handled)
    }

    @Test
    fun `a server-answered filter loads up to the dive's row before scrolling`() {
        val first = state(monthDives(1..25), total = 60, paged = true, filters = setOf(LogbookFilter.CHANGED_SINCE_SENT))
        var current by mutableStateOf(first)
        var handled = false
        var calls = 0
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LogbookScreen(
                    state = current,
                    units = "metric",
                    onRefresh = {},
                    onRetry = {},
                    onShowAll = {},
                    onLoadMore = {
                        calls += 1
                        val next = state(
                            monthDives(26..50),
                            total = 60,
                            paged = true,
                            filters = setOf(LogbookFilter.CHANGED_SINCE_SENT),
                        )
                        current = current.copy(data = LogbookPaging.append(current.data!!, next.data!!))
                    },
                    onToggleFilter = {},
                    onOpenDive = {},
                    focusDiveId = "d30",
                    focusPosition = 30,
                    onFocusHandled = { handled = true },
                )
            }
        }
        compose.waitForIdle()

        assertEquals(1, calls)
        assertTrue(handled)
        compose.onNodeWithText("Site 30").assertIsDisplayed()
    }

    @Test
    fun `a server-answered filter appends the next page when the list is scrolled to its end`() {
        val filters = setOf(LogbookFilter.CHANGED_SINCE_SENT)
        val first = state(monthDives(1..25), total = 50, paged = true, filters = filters)
        var current by mutableStateOf(first)
        var calls = 0
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LogbookScreen(
                    state = current,
                    units = "metric",
                    onRefresh = {},
                    onRetry = {},
                    onShowAll = {},
                    onLoadMore = {
                        calls += 1
                        val next = state(monthDives(26..50), total = 50, paged = true, filters = filters)
                        current = current.copy(data = LogbookPaging.append(current.data!!, next.data!!))
                    },
                    onToggleFilter = {},
                    onOpenDive = {},
                )
            }
        }
        compose.waitForIdle()
        assertEquals(25, current.data?.dives?.size)

        compose.onNode(hasScrollAction()).performScrollToIndex(3)
        compose.waitForIdle()

        assertEquals(1, calls)
        assertEquals(50, current.data?.dives?.size)
        compose.onNode(hasScrollAction()).performScrollToIndex(2)
        compose.onNodeWithText("Site 26").assertExists()
        compose.onNode(hasScrollAction()).performScrollToIndex(3)
        compose.onNodeWithText("50 dives in all").assertIsDisplayed()
    }

    @Test
    fun `a server-answered filter states the end of the list with its total`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 1, paged = true))

        compose.onNodeWithText("1 dive in all").assertExists()
        compose.onNodeWithText("Loading more dives…").assertDoesNotExist()
    }

    @Test
    fun `a failed page keeps the rows already shown and offers a retry`() {
        var retried = 0
        render(
            state(
                listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")),
                total = 60,
                paged = true,
            ).copy(pageError = true),
            onLoadMore = { retried++ },
        )

        compose.onNodeWithText("April Reef").assertIsDisplayed()
        compose.onNodeWithText("Couldn’t load more dives.").assertIsDisplayed()
        compose.onNodeWithText("The dives already shown stay on screen.").assertIsDisplayed()
        val retry = compose.onNodeWithText("Try again")
        retry.assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, retried)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the failed page retry keeps a 48 dp target at 200 percent text`() {
        render(
            state(
                listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")),
                total = 60,
                paged = true,
            ).copy(pageError = true),
        )

        compose.onNodeWithText("Erneut versuchen").performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `a server-answered filter shows a loading row while the next page is in flight`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60, paged = true).copy(loadingPage = true))

        compose.onNodeWithText("Loading more dives…").assertIsDisplayed()
    }

    @Test
    fun `a paged list counts the server total, not the rows loaded after a repeat was skipped`() {
        val base = state(
            monthDives(1..49),
            total = 60,
            paged = true,
            filters = setOf(LogbookFilter.CHANGED_SINCE_SENT),
        )
        val data = requireNotNull(base.data).let { it.copy(totals = it.totals.copy(dives = 312)) }
        render(base.copy(data = data, nextPageOffset = 75))

        compose.onNodeWithText("60 of 312 dives").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("60 dives in all"))
        compose.onNodeWithText("60 dives in all").assertIsDisplayed()
    }

    @Test
    fun `the syncing state shows before any dive count is known`() {
        render(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true),
            ),
        )
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithText("Syncing your dives…").assertIsDisplayed()
        compose.onNodeWithText("You can leave this screen; the sync continues.").assertIsDisplayed()
    }

    @Test
    fun `a state without a list draws the loading skeleton and never an empty background`() {
        render(LogbookUiState(loading = false, data = null))
        compose.mainClock.advanceTimeBy(250)

        compose.onAllNodesWithContentDescription("Loading…").onFirst().assertExists()
    }

    @Test
    fun `the stored list has no page footer`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60))

        compose.onNodeWithText("Loading more dives…").assertDoesNotExist()
        compose.onNodeWithText("60 dives in all").assertDoesNotExist()
    }

    @Test
    fun `the summary card shows the logbook's four figures`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef"))))

        compose.onNodeWithText("DIVES").assertIsDisplayed()
        compose.onNodeWithText("UNDER WATER").assertIsDisplayed()
        compose.onNodeWithText("DEEPEST").assertIsDisplayed()
        compose.onNodeWithText("LAST DIVE").assertIsDisplayed()
        compose.onNodeWithText("20.0").assertIsDisplayed()
    }

    @Test
    fun `applied filters show as selected chips above the summary`() {
        render(
            state(
                listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")),
                filters = setOf(dev.divehub.shared.logbook.LogbookFilter.WITH_FINDINGS),
            ),
        )

        compose.onNodeWithText("With findings\u00A02").assertIsSelected()
        compose.onNodeWithText("DIVES").assertIsDisplayed()
    }

    @Test
    fun `the filter sheet shows the result count and closes from its primary action`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60))

        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("Show only").assertIsDisplayed()
        compose.onNodeWithText("All 60 dives").assertIsDisplayed()
        compose.onNodeWithText("Show all dives").performClick()
        compose.onNodeWithText("Show only").assertDoesNotExist()
    }

    @Test
    fun `applied filters in the sheet offer clear all and a primary action naming the count`() {
        var cleared = 0
        val base = state(
            listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")),
            total = 3,
            filters = setOf(dev.divehub.shared.logbook.LogbookFilter.WITH_FINDINGS),
        )
        val data = requireNotNull(base.data)
        render(base.copy(data = data.copy(totals = data.totals.copy(dives = 312))), onShowAll = { cleared++ })

        compose.onNodeWithContentDescription("Filters, 1 selected").performClick()
        compose.onAllNodesWithText("3 of 312 dives").assertCountEquals(2)
        compose.onNodeWithText("Clear all").performClick()
        assertEquals(1, cleared)
        compose.onNodeWithText("Show 3 dives").assertIsDisplayed()
    }

    @Test
    fun `the offline filter sheet disables a filter that needs a connection`() {
        render(
            state(
                listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")),
                counts = DiveListViewCounts(0, 0, 0, 5, 0),
            ).copy(offline = true),
        )

        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("This filter needs a connection. Showing the dives synced on this device.").assertIsDisplayed()
        compose.onNodeWithText("Not in the service\u00A05").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the filter sheet actions wrap inside the narrow German sheet`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60))

        compose.onNodeWithContentDescription("Filter").performClick()
        val action = compose.onNodeWithText("Alle Tauchgänge zeigen")
        action.performScrollTo().assertIsDisplayed()
        val bounds = action.getBoundsInRoot()
        assertTrue("expected the action inside the screen: $bounds", bounds.left >= 0.dp && bounds.right <= 320.dp)
    }

    private fun render(
        state: LogbookUiState,
        focusDiveId: String? = null,
        focusPosition: Int? = null,
        onFocusHandled: () -> Unit = {},
        onLoadMore: () -> Unit = {},
        onShowAll: () -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LogbookScreen(
                    state = state,
                    units = "metric",
                    onRefresh = {},
                    onRetry = {},
                    onShowAll = onShowAll,
                    onLoadMore = onLoadMore,
                    onToggleFilter = {},
                    onOpenDive = {},
                    focusDiveId = focusDiveId,
                    focusPosition = focusPosition,
                    onFocusHandled = onFocusHandled,
                )
            }
        }
    }

    private fun state(
        dives: List<DiveListViewDivesItem>,
        total: Int = dives.size,
        paged: Boolean = false,
        filters: Set<dev.divehub.shared.logbook.LogbookFilter> = emptySet(),
        counts: DiveListViewCounts = DiveListViewCounts(3, 1, 2, 5, 7),
    ): LogbookUiState {
        val months = dives.groupBy { it.startsAt.substring(0, 7) }
            .map { (month, rows) -> DiveListViewMonthsItem(month, rows.size, rows.sumOf { it.durationSeconds }) }
        return LogbookUiState(
            loading = false,
            paged = paged,
            filters = filters,
            lastCounts = counts,
            data = DiveListView(
                dives = dives,
                total = total,
                counts = counts,
                totals = DiveListViewTotals(
                    dives = total,
                    durationSeconds = dives.sumOf { it.durationSeconds },
                    deepestM = dives.maxOfOrNull { it.maxDepthM ?: 0.0 },
                    lastDiveAt = dives.firstOrNull()?.startsAt,
                ),
                months = months,
            ),
            providers = ProviderDirectory.EMPTY,
        )
    }

    private fun fortyDives(): List<DiveListViewDivesItem> = (1..40).map { index ->
        val april = index <= 20
        val month = if (april) "04" else "03"
        val day = if (april) 21 - index else 41 - index
        dive("d$index", "2026-$month-%02dT09:00:00Z".format(day), "Site $index")
    }

    private fun monthDives(range: IntRange): List<DiveListViewDivesItem> = range.map { index ->
        dive("d$index", "2026-04-%02dT09:00:00Z".format(28 - index.coerceAtMost(27)), "Site $index")
    }

    private fun dive(id: String, startsAt: String, site: String) = DiveListViewDivesItem(
        id = id,
        diverId = "diver",
        number = null,
        startsAt = startsAt,
        utcOffsetSeconds = 0,
        utcOffsetSource = "device",
        durationSeconds = 3_000.0,
        maxDepthM = 20.0,
        avgDepthM = 10.0,
        site = DiveListViewDivesItemSite(id = "site-$id", name = site),
        findings = 0,
        recordings = 1,
        fromProvider = null,
        gases = emptyList(),
        surfaceIntervalSeconds = null,
        participants = emptyList(),
        waiting = emptyList(),
        profile = null,
    )
}
