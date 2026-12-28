package dev.divehub.android.ui.logbook

import android.os.Looper
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.components.ProgressBarTag
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemSite
import dev.divehub.api.models.DiveListViewMonthsItem
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.shared.ApiClient
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.LogbookPaging
import dev.divehub.shared.logbook.LogbookRepository
import dev.divehub.shared.logbook.ProviderDirectory
import dev.divehub.shared.logbook.StoreLogbook
import dev.divehub.shared.store.Dive
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.SyncState
import dev.divehub.shared.sync.SyncProgress
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.util.Collections
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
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
        compose.onNodeWithTag(ProgressBarTag)
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
    }

    @Test
    fun `sync progress reaches TalkBack at the start, each tenth and the end, while the focused title keeps the exact count`() {
        assertSyncAnnouncements(
            total = 20,
            crossings = listOf(2, 4, 6, 8, 10, 12, 14, 16, 18, 20),
            starting = "Syncing your dives…",
            progress = { done, total -> "Syncing your dives… $done\u00A0of\u00A0$total" },
        )
    }

    @Test
    fun `sync announcements round a tenth up to the next whole dive when the total is not a multiple of ten`() {
        assertSyncAnnouncements(
            total = 117,
            crossings = listOf(12, 24, 36, 47, 59, 71, 82, 94, 106, 117),
            starting = "Syncing your dives…",
            progress = { done, total -> "Syncing your dives… $done\u00A0of\u00A0$total" },
        )
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `in German sync progress reaches TalkBack at the start, each tenth and the end, while the focused title keeps the exact count`() {
        assertSyncAnnouncements(
            total = 20,
            crossings = listOf(2, 4, 6, 8, 10, 12, 14, 16, 18, 20),
            starting = "Deine Tauchgänge werden synchronisiert…",
            progress = { done, total -> "Deine Tauchgänge werden synchronisiert… $done\u00A0von\u00A0$total" },
        )
    }

    private fun assertSyncAnnouncements(
        starting: String,
        total: Int,
        crossings: List<Int>,
        progress: (Int, Int) -> String,
    ) {
        var current by mutableStateOf(
            LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = total.toLong(), detailedDives = 0),
            ),
        )
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                LogbookScreen(
                    state = current,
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
        compose.mainClock.advanceTimeBy(250)
        val announced = mutableListOf<String>()
        for (done in 0..total) {
            if (done > 0) {
                current = current.copy(
                    syncProgress = SyncProgress.EMPTY.copy(
                        syncing = true,
                        storedDives = total.toLong(),
                        detailedDives = done.toLong(),
                    ),
                )
                compose.waitForIdle()
            }
            val liveMatcher = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            compose.onAllNodes(liveMatcher, useUnmergedTree = true).assertCountEquals(1)
            val live = compose.onNode(liveMatcher, useUnmergedTree = true)
            announced += live.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
            val crossing = crossings.lastOrNull { it <= done }
            val expectedAnnouncement = if (crossing == null) starting else progress(crossing, total)
            compose.onAllNodesWithContentDescription(expectedAnnouncement).assertCountEquals(1)
            val bar = compose.onNodeWithTag(ProgressBarTag)
                .assert(liveMatcher)
                .assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ContentDescription,
                        listOf(expectedAnnouncement),
                    ),
                )
            assertEquals("announcement at $done", expectedAnnouncement, announced[done])
            if (done == 0) {
                compose.onNodeWithText(starting)
                    .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
                bar.assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            } else {
                compose.onNodeWithText(progress(done, total))
                    .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
                bar.assert(
                    hasProgressBarRangeInfo(
                        ProgressBarRangeInfo((crossing ?: 0).toFloat(), 0f..total.toFloat()),
                    ),
                )
            }
        }

        assertEquals(starting, announced.first())
        assertEquals(progress(total, total), announced.last())
        assertEquals("starting value plus one per tenth", 11, announced.distinct().size)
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
    fun `the filter button is there before any dive arrives, disabled with its reason`() {
        render(LogbookUiState(loading = true))

        compose.onNodeWithContentDescription("Filters").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Filters").assertIsDisplayed()
        compose.onNodeWithContentDescription("Filters")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "No dives to filter yet"))
    }

    @Test
    fun `the filter button is enabled once there are dives`() {
        render(state(listOf(dive("apr", "2026-04-02T09:00:00Z", "April Reef"))))

        compose.onNodeWithContentDescription("Filters").assertIsEnabled()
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

    @Test
    fun `a server-answered filter with a slow response shows the skeleton after 150 ms and never blanks the list`() {
        Class.forName("org.sqlite.JDBC")
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        val gate = CompletableDeferred<Unit>()
        val requests = Collections.synchronizedList(mutableListOf<String>())
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Main
                addHandler { request ->
                    when (request.url.encodedPath) {
                        "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                        "/api/dives" -> {
                            requests += request.url.encodedQuery.orEmpty()
                            gate.await()
                            respond(filteredPageJson(), HttpStatusCode.OK, headers)
                        }
                        else -> respond("{}", HttpStatusCode.OK, headers)
                    }
                }
            },
        )
        val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
            it.baseUrl = "http://test"
        }
        val viewModel = LogbookViewModel(
            store = StoreLogbook(store),
            api = LogbookRepository(api),
            revision = MutableStateFlow(0L),
            offlineState = MutableStateFlow(false),
            connectedState = MutableStateFlow(false),
            syncProgress = MutableStateFlow(SyncProgress.EMPTY),
            refreshSync = {},
            ioDispatcher = Dispatchers.Main,
        )
        try {
            store.upsertDive(storedDive("stored-1", "2026-10-01T10:00:00.000Z"))
            store.saveSyncState(SyncState(lastFullSyncAt = "2026-11-19T10:00:00Z", schemaVersion = DiveStore.schemaVersion))
            viewModel.start("diver-1")
            var uiState by mutableStateOf(LogbookUiState())
            compose.setContent {
                DiveHubTheme(darkTheme = false) {
                    LogbookScreen(
                        state = uiState,
                        units = "metric",
                        onRefresh = {},
                        onRetry = {},
                        onShowAll = {},
                        onLoadMore = {},
                        onToggleFilter = viewModel::toggle,
                        onOpenDive = {},
                    )
                }
            }
            compose.waitForIdle()
            uiState = viewModel.state.value
            compose.waitForIdle()
            assertEquals(1, uiState.data?.total)

            compose.mainClock.autoAdvance = false
            viewModel.toggle(LogbookFilter.NOT_AT_PROVIDER)
            compose.waitForIdle()
            awaitState({ "the filter read to reach the API; state=${viewModel.state.value}, requests=${requests.size}" }) {
                requests.size == 1
            }
            uiState = viewModel.state.value
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeByFrame()
            val startedAt = compose.mainClock.currentTime
            fun elapsed() = compose.mainClock.currentTime - startedAt
            fun advance(ms: Long) {
                compose.mainClock.advanceTimeBy(ms)
            }

            fun assertNotBlank() {
                val loading = compose.onAllNodesWithContentDescription("Loading…").fetchSemanticsNodes().isNotEmpty()
                val skeleton = compose.onAllNodesWithTag(LogbookLoadingSkeletonTag).fetchSemanticsNodes().isNotEmpty()
                val list = compose.onAllNodesWithText("DIVES").fetchSemanticsNodes().isNotEmpty()
                val content = compose.onAllNodesWithText("Filtered Reef").fetchSemanticsNodes().isNotEmpty()
                assertTrue(
                    "the logbook is blank ${elapsed()} ms into the filter read: ${viewModel.state.value}",
                    loading || skeleton || list || content,
                )
            }

            fun skeletonBars() =
                compose.onAllNodesWithTag(LogbookLoadingSkeletonTag).fetchSemanticsNodes().isNotEmpty()

            assertNotBlank()
            assertTrue("a filter toggle shows loading while the read drops the old list", viewModel.state.value.loading)
            assertTrue("the skeleton must wait 150 ms", !skeletonBars())
            while (elapsed() < 149) {
                advance(minOf(10, 149 - elapsed()))
                assertNotBlank()
                assertTrue("the skeleton must wait 150 ms, shown at ${elapsed()} ms", !skeletonBars())
            }
            advance(2)
            assertNotBlank()
            assertTrue("the skeleton must show after 150 ms", skeletonBars())

            // The response lands well inside the 400 ms minimum; the skeleton must stay until it is met.
            while (elapsed() < 250) {
                advance(minOf(20, 250 - elapsed()))
                assertNotBlank()
                assertTrue("the skeleton must show after 150 ms", skeletonBars())
            }
            gate.complete(Unit)
            awaitState({ "the delayed response to land; state=${viewModel.state.value}" }) {
                viewModel.state.value.data != null
            }
            uiState = viewModel.state.value
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeByFrame()
            assertNotBlank()
            assertTrue("the skeleton must hold for at least 400 ms", skeletonBars())

            while (elapsed() < 549) {
                advance(minOf(20, 549 - elapsed()))
                assertNotBlank()
                assertTrue("the skeleton must hold for at least 400 ms once shown", skeletonBars())
                assertTrue(
                    "the new rows must not replace the skeleton before 400 ms",
                    compose.onAllNodesWithText("Filtered Reef").fetchSemanticsNodes().isEmpty(),
                )
            }
            repeat(6) {
                advance(50)
                assertNotBlank()
            }
            compose.onNodeWithText("Filtered Reef").assertIsDisplayed()
            assertTrue("the skeletons must clear once the rows arrive", !skeletonBars())
        } finally {
            viewModel.forget()
            driver.close()
        }
    }

    private fun awaitState(describe: () -> String, condition: () -> Boolean) {
        repeat(100) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("timed out waiting for ${describe()}", condition())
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

    private fun filteredPageJson(): String = Json.encodeToString(
        DiveListView(
            dives = listOf(dive("filtered", "2026-11-01T10:00:00Z", "Filtered Reef")),
            total = 1,
            counts = DiveListViewCounts(0, 0, 0, 0, 0),
            totals = DiveListViewTotals(
                dives = 1,
                durationSeconds = 3_000.0,
                deepestM = 20.0,
                lastDiveAt = "2026-11-01T10:00:00Z",
            ),
            months = listOf(DiveListViewMonthsItem("2026-11", 1, 3_000.0)),
        ),
    )

    private fun storedDive(id: String, startsAt: String) = Dive(
        id = id,
        diverId = "diver-1",
        version = 1,
        startsAt = startsAt,
        durationSeconds = 3_000,
        maxDepthM = 20.0,
        utcOffsetSeconds = 3_600,
        utcOffsetSource = "device",
    )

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
