package dev.divehub.android.ui.places

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.places.StorePlaces
import dev.divehub.shared.store.DiveCentre
import dev.divehub.shared.store.DiveSite
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.SyncCheckpoint
import dev.divehub.shared.store.SyncState
import dev.divehub.shared.sync.SyncProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val store = DiveStore.create(driver)
    private val revision = MutableStateFlow(0L)
    private val offline = MutableStateFlow(false)
    private val progress = MutableStateFlow(SyncProgress.EMPTY)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private fun seedSite(id: String = "site-1", name: String = "Blue Hole", deletedAt: String? = null) {
        store.upsertDiveSite(
            DiveSite(
                id = id,
                version = 1,
                name = name,
                countryCode = "EG",
                deletedAt = deletedAt,
                payloadJson = """{"id":"$id","name":"$name","position":null,"country":"EG",
                    "waterBody":"Red Sea","description":null,"maxDepthM":30,"waterType":"salt",
                    "externalIds":[],"version":1,"diveCount":31,"inUse":true,"canDelete":false,
                    "mergedInto":null}""",
            ),
        )
    }

    private fun seedCentre(id: String = "centre-1", displayName: String = "Red Sea Divers", siteIds: List<String> = listOf("site-1")) {
        store.upsertDiveCentre(
            DiveCentre(
                id = id,
                version = 1,
                name = "$displayName, Dahab",
                displayName = displayName,
                payloadJson = """{"id":"$id","name":"$displayName, Dahab","displayName":"$displayName",
                    "externalIds":[],"sites":[${siteIds.joinToString(",") { """{"id":"$it","name":"Site"}""" }}],
                    "verificationCode":null,"version":1,"canDelete":false}""",
            ),
        )
    }

    private fun seed(
        syncedAt: String? = "2026-12-19T13:02:00Z",
        sitesDone: Boolean = true,
        centresDone: Boolean = true,
    ) {
        seedSite()
        seedCentre()
        if (syncedAt != null) {
            store.saveSyncState(SyncState(lastFullSyncAt = syncedAt, schemaVersion = store.syncState().schemaVersion))
            if (sitesDone) store.saveCheckpoint(SyncCheckpoint("dive_sites", "meta", done = true, updatedAt = syncedAt))
            if (centresDone) store.saveCheckpoint(SyncCheckpoint("dive_centres", "meta", done = true, updatedAt = syncedAt))
        }
    }

    private fun viewModel(refreshSync: suspend () -> Unit = {}) = PlacesViewModel(
        store = StorePlaces(store),
        revision = revision,
        offlineState = offline,
        syncProgress = progress,
        refreshSync = refreshSync,
        ioDispatcher = dispatcher,
    )

    @Test
    fun `start reads cached sites and centres and does not refresh when both are synced`() = runTest(dispatcher) {
        seed()
        var refreshes = 0
        val viewModel = viewModel { refreshes += 1 }

        viewModel.start("user-1")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("2026-12-19T13:02:00Z", state.syncedAt)
        assertEquals(listOf("Blue Hole"), state.sites.map { it.name })
        assertEquals(listOf("Red Sea Divers"), state.centres.map { it.displayName })
        assertFalse(state.loading)
        assertEquals(0, refreshes)

        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(0, refreshes)
    }

    @Test
    fun `start whose load is superseded by the observer still refreshes when a list is not synced`() = runTest(dispatcher) {
        seed(centresDone = false)
        progress.value = SyncProgress.EMPTY.copy(storedDiveSites = 1, storedDiveCentres = 1)
        var refreshes = 0
        val viewModel = viewModel {
            refreshes += 1
            store.saveCheckpoint(SyncCheckpoint("dive_centres", "meta", done = true, updatedAt = "2026-12-19T13:02:00Z"))
            revision.value += 1
        }

        viewModel.start("user-1")
        advanceUntilIdle()

        assertEquals(1, refreshes)
    }

    @Test
    fun `start whose load is superseded by the observer does not refresh when both lists are synced`() = runTest(dispatcher) {
        seed()
        progress.value = SyncProgress.EMPTY.copy(storedDiveSites = 1, storedDiveCentres = 1)
        var refreshes = 0
        val viewModel = viewModel { refreshes += 1 }

        viewModel.start("user-1")
        advanceUntilIdle()

        assertEquals(0, refreshes)
    }

    @Test
    fun `offline with nothing stored shows the never-loaded state`() = runTest(dispatcher) {
        offline.value = true
        var refreshes = 0
        val viewModel = viewModel { refreshes += 1 }

        viewModel.start("user-1")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.never)
        assertFalse(viewModel.state.value.error)
        assertNull(viewModel.state.value.syncedAt)
        assertFalse(viewModel.state.value.loading)
        assertEquals(0, refreshes)
    }

    @Test
    fun `a failed first sync shows the error state and try again recovers`() = runTest(dispatcher) {
        var succeed = false
        var refreshes = 0
        val viewModel = viewModel {
            refreshes += 1
            if (succeed) {
                seed()
                revision.value += 1
            }
        }

        viewModel.start("user-1")
        advanceUntilIdle()
        assertTrue(viewModel.state.value.error)
        assertFalse(viewModel.state.value.never)

        succeed = true
        viewModel.retry()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.error)
        assertEquals(1, viewModel.state.value.sites.size)
        assertEquals(2, refreshes)
    }

    @Test
    fun `offline with cached data keeps the per-segment sync time and shows offline`() = runTest(dispatcher) {
        seed()
        store.saveCheckpoint(SyncCheckpoint("dive_centres", "meta", done = true, updatedAt = "2026-12-20T08:30:00Z"))
        offline.value = true
        val viewModel = viewModel()

        viewModel.start("user-1")
        advanceUntilIdle()

        val sites = viewModel.state.value
        assertTrue(sites.offline)
        assertEquals("2026-12-19T13:02:00Z", sites.syncedAt)
        assertFalse(sites.never)

        viewModel.selectSegment(PlacesSegment.Centres)
        val centres = viewModel.state.value
        assertTrue(centres.offline)
        assertEquals("2026-12-20T08:30:00Z", centres.syncedAt)
        assertEquals(listOf("Red Sea Divers"), centres.centres.map { it.displayName })
    }

    @Test
    fun `segment and query stay in state and forget clears them`() = runTest(dispatcher) {
        seed()
        val viewModel = viewModel()
        viewModel.start("user-1")
        advanceUntilIdle()

        viewModel.selectSegment(PlacesSegment.Centres)
        viewModel.setQuery("reef")
        assertEquals(PlacesSegment.Centres, viewModel.state.value.segment)
        assertEquals("reef", viewModel.state.value.query)

        viewModel.forget()
        assertEquals(PlacesUiState(), viewModel.state.value)
    }

    @Test
    fun `forget cancels an in-flight start read`() = runTest(dispatcher) {
        seed()
        val viewModel = viewModel()

        viewModel.start("user-1")
        viewModel.forget()
        advanceUntilIdle()

        assertEquals(PlacesUiState(), viewModel.state.value)
    }

    @Test
    fun `mid first sync shows the syncing count over rows already held and stops when done`() = runTest(dispatcher) {
        seed(sitesDone = true, centresDone = true)
        store.saveCheckpoint(SyncCheckpoint("dive_sites", "meta", done = false, updatedAt = "2026-12-19T13:01:00Z"))
        progress.value = SyncProgress.EMPTY.copy(syncing = true, storedDiveSites = 1, totalDiveSites = 142)
        var refreshes = 0
        val viewModel = viewModel { refreshes += 1 }

        viewModel.start("user-1")
        advanceUntilIdle()

        val syncing = viewModel.state.value
        assertTrue(syncing.syncing)
        assertEquals(1, syncing.syncingDone)
        assertEquals(142, syncing.syncingTotal)
        assertFalse(syncing.loading)
        assertEquals(0, refreshes)

        store.saveCheckpoint(SyncCheckpoint("dive_sites", "meta", done = true, updatedAt = "2026-12-19T13:02:00Z"))
        progress.value = SyncProgress.EMPTY.copy(syncing = false, storedDiveSites = 1)
        revision.value += 1
        advanceUntilIdle()

        assertFalse(viewModel.state.value.syncing)
        assertFalse(viewModel.state.value.error)
    }

    @Test
    fun `a store without the centres checkpoint refreshes and fills the centres`() = runTest(dispatcher) {
        seed(centresDone = false)
        var refreshes = 0
        val viewModel = viewModel {
            refreshes += 1
            seedCentre(id = "centre-2", displayName = "Blue Lagoon Dive Centre", siteIds = emptyList())
            store.saveCheckpoint(SyncCheckpoint("dive_centres", "meta", done = true, updatedAt = "2026-12-19T13:02:00Z"))
            revision.value += 1
        }

        viewModel.start("user-1")
        advanceUntilIdle()

        assertEquals(1, refreshes)
        assertEquals(
            listOf("Blue Lagoon Dive Centre", "Red Sea Divers"),
            viewModel.state.value.centres.map { it.displayName },
        )
    }
}
