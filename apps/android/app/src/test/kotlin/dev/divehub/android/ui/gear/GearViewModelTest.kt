package dev.divehub.android.ui.gear

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.equipment.StoreGear
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.Diver
import dev.divehub.shared.store.EquipmentItemRow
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GearViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val store = DiveStore.create(driver)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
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

    private fun seed(syncedAt: String? = "2026-12-19T13:02:00Z", withItems: Boolean = true) {
        store.upsertDiver(Diver("diver-1", "Mira", isOwn = true, external = false, apneaCounts = false, divesBefore = 0))
        store.upsertDiver(Diver("diver-2", "Jonas", isOwn = false, external = false, apneaCounts = false, divesBefore = 0))
        val items = if (withItems) gearMixedItems() else emptyList()
        store.replaceEquipment(
            items.map {
                EquipmentItemRow(
                    id = it.id,
                    diverId = it.diverId,
                    version = it.version.toLong(),
                    category = it.category,
                    equipmentStatus = it.equipmentStatus,
                    payloadJson = json.encodeToString(it),
                )
            },
        )
        if (syncedAt != null) {
            store.saveSyncState(SyncState(lastFullSyncAt = syncedAt, schemaVersion = store.syncState().schemaVersion))
            store.saveCheckpoint(SyncCheckpoint("equipment", "meta", done = true, updatedAt = syncedAt))
        }
    }

    private fun viewModel(refreshSync: suspend () -> Unit = {}) = GearViewModel(
        store = StoreGear(store),
        revision = revision,
        offlineState = offline,
        syncProgress = progress,
        refreshSync = refreshSync,
        ioDispatcher = dispatcher,
    )

    @Test
    fun `start reads cached gear from the store and selects every diver`() = runTest(dispatcher) {
        seed()
        var refreshes = 0
        val viewModel = viewModel { refreshes += 1 }

        viewModel.start("user-1")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("2026-12-19T13:02:00Z", state.syncedAt)
        assertEquals(setOf("Mira", "Jonas"), state.snapshot?.divers?.map { it.name }?.toSet())
        assertEquals(gearMixedItems().size, state.snapshot?.divers?.first { it.id == "diver-1" }?.items?.size)
        assertEquals(setOf("diver-1", "diver-2"), state.selectedDiverIds)
        assertFalse(state.loading)
        assertEquals(0, refreshes)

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
        assertNull(viewModel.state.value.snapshot)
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
        assertNotNull(viewModel.state.value.snapshot)
        assertEquals(2, refreshes)
    }

    @Test
    fun `offline with stored gear shows it with its sync time`() = runTest(dispatcher) {
        seed()
        offline.value = true
        val viewModel = viewModel()

        viewModel.start("user-1")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNotNull(state.snapshot)
        assertTrue(state.offline)
        assertEquals("2026-12-19T13:02:00Z", state.syncedAt)
        assertFalse(state.never)
        assertFalse(state.error)
        assertFalse(state.loading)
    }

    @Test
    fun `tab and diver filter changes stay in state and forget clears them`() = runTest(dispatcher) {
        seed()
        val viewModel = viewModel()
        viewModel.start("user-1")
        advanceUntilIdle()

        viewModel.selectTab(GearTab.PastGear)
        viewModel.toggleDiver("diver-2")
        assertEquals(GearTab.PastGear, viewModel.state.value.tab)
        assertEquals(setOf("diver-1"), viewModel.state.value.selectedDiverIds)

        viewModel.forget()
        assertEquals(GearUiState(), viewModel.state.value)
    }
}
