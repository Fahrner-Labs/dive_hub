package dev.divehub.android.ui.logbook

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemSite
import dev.divehub.api.models.DiveListViewMonthsItem
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.shared.logbook.ProviderDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The continuous logbook list (FAH-341): month headings separate the groups, a Dive the User came back from is scrolled
 * into view, and only the server-answered filters keep a pager.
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
                    onPage = {},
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
    fun `a server-answered filter returns to the dive's page`() {
        var handled = false
        var requested: Int? = null
        render(
            state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60, paged = true),
            focusDiveId = "on-page-3",
            focusPage = 3,
            onFocusHandled = { handled = true },
            onPage = { requested = it },
        )
        compose.waitForIdle()

        assertEquals(3, requested)
        assertTrue(handled)
    }

    @Test
    fun `the stored list has no pager`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60))

        compose.onNodeWithText("Next").assertDoesNotExist()
    }

    @Test
    fun `a server-answered filter keeps its pager`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60, paged = true))

        compose.onNodeWithText("Next").assertIsDisplayed()
        compose.onNodeWithText("Page 1 of 3").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the German pager keeps its buttons on one line and the counter legible`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef")), total = 60, paged = true))

        val previous = compose.onNodeWithText("Vorherige").assertIsDisplayed().getBoundsInRoot()
        val page = compose.onNodeWithText("Seite 1 von 3").assertIsDisplayed().getBoundsInRoot()
        val next = compose.onNodeWithText("Nächste").assertIsDisplayed().getBoundsInRoot()
        assertTrue("expected one-line Previous button: $previous", previous.bottom - previous.top <= 48.5.dp)
        assertTrue("expected one-line Next button: $next", next.bottom - next.top <= 48.5.dp)
        assertTrue("expected the page counter to have room: $page", page.right - page.left >= 60.dp)
        assertTrue("expected the page counter on one line: $page", page.bottom - page.top <= 22.dp)
        assertTrue("expected the counter between the buttons", previous.right <= page.left && page.right <= next.left)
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
        focusPage: Int? = null,
        onFocusHandled: () -> Unit = {},
        onPage: (Int) -> Unit = {},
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
                    onPage = onPage,
                    onToggleFilter = {},
                    onOpenDive = {},
                    focusDiveId = focusDiveId,
                    focusPage = focusPage,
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
