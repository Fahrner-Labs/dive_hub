package dev.divehub.android.ui.navigation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.android.ui.gear.gearItem
import dev.divehub.android.ui.gear.gearMixedItems
import dev.divehub.android.ui.gear.gearSchedule
import dev.divehub.api.models.EquipmentDue
import dev.divehub.api.models.EquipmentDueDue
import dev.divehub.api.models.EquipmentItem
import dev.divehub.shared.equipment.StoreGear
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.Diver
import dev.divehub.shared.store.EquipmentItemRow
import dev.divehub.shared.store.SyncCheckpoint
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GearDueCountViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val store = DiveStore.create(driver)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val revision = MutableStateFlow(0L)
    private val offline = MutableStateFlow(false)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private fun seed(items: List<EquipmentItem> = gearMixedItems(), syncedAt: String? = "2026-12-19T13:02:00Z") {
        store.upsertDiver(Diver("diver-1", "Mira", isOwn = true, external = false, apneaCounts = false, divesBefore = 0))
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
            store.saveCheckpoint(SyncCheckpoint("equipment", "meta", done = true, updatedAt = syncedAt))
        }
    }

    private fun dueEntries(count: Int): List<EquipmentDue> = List(count) { index ->
        EquipmentDue(
            itemId = "item-$index",
            itemName = "Item $index",
            category = "regulator",
            diverId = "diver-1",
            diverName = "Mira",
            scheduleId = "schedule-$index",
            scheduleName = "Service",
            due = EquipmentDueDue(
                anchor = "2026-01-01",
                state = "due",
                reason = null,
                months = null,
                dives = null,
                hours = null,
            ),
        )
    }

    private fun viewModel(fetchDue: suspend () -> List<EquipmentDue> = { emptyList() }) = GearDueCountViewModel(
        store = StoreGear(store),
        fetchDue = fetchDue,
        revision = revision,
        offline = offline,
        ioDispatcher = dispatcher,
    )

    @Test
    fun `there is no count before the first load`() = runTest(dispatcher) {
        seed()
        val viewModel = viewModel()

        assertNull(viewModel.dueCount.value)
    }

    @Test
    fun `offline reads the stored gear and makes no due request`() = runTest(dispatcher) {
        seed()
        offline.value = true
        var requests = 0
        val viewModel = viewModel { requests += 1; emptyList() }

        viewModel.start("user-1")
        advanceUntilIdle()

        assertEquals(3, viewModel.dueCount.value)
        assertEquals(0, requests)
    }

    @Test
    fun `the online due list gives the count and a failed request falls back to stored gear`() = runTest(dispatcher) {
        seed()
        var requests = 0
        var fail = false
        val viewModel = viewModel {
            requests += 1
            if (fail) throw IllegalStateException("offline")
            dueEntries(5)
        }

        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(5, viewModel.dueCount.value)
        assertEquals(1, requests)

        fail = true
        revision.value += 1
        advanceUntilIdle()
        assertEquals(3, viewModel.dueCount.value)
        assertEquals(2, requests)
    }

    @Test
    fun `nothing due shows zero`() = runTest(dispatcher) {
        seed(items = listOf(gearItem(id = "ok", name = "Regulator", schedules = listOf(gearSchedule("ok")))))
        offline.value = true
        val viewModel = viewModel()

        viewModel.start("user-1")
        advanceUntilIdle()

        assertEquals(0, viewModel.dueCount.value)
    }

    @Test
    fun `never synced offline shows no count`() = runTest(dispatcher) {
        seed(syncedAt = null)
        offline.value = true
        val viewModel = viewModel()

        viewModel.start("user-1")
        advanceUntilIdle()

        assertNull(viewModel.dueCount.value)
    }

    @Test
    fun `a sync that changes the due list updates the count`() = runTest(dispatcher) {
        seed()
        offline.value = true
        val viewModel = viewModel()
        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(3, viewModel.dueCount.value)

        seed(
            items = listOf(
                gearItem(
                    id = "one",
                    name = "Regulator",
                    schedules = listOf(gearSchedule("overdue")),
                ),
            ),
        )
        revision.value += 1
        advanceUntilIdle()

        assertEquals(1, viewModel.dueCount.value)
    }

    @Test
    fun `going offline switches from the online count to the stored gear`() = runTest(dispatcher) {
        seed()
        val viewModel = viewModel { dueEntries(5) }
        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(5, viewModel.dueCount.value)

        offline.value = true
        advanceUntilIdle()

        assertEquals(3, viewModel.dueCount.value)
    }

    @Test
    fun `forget clears the count and stops following the sync`() = runTest(dispatcher) {
        seed()
        offline.value = true
        val viewModel = viewModel()
        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(3, viewModel.dueCount.value)

        viewModel.forget()
        assertNull(viewModel.dueCount.value)

        seed(items = listOf(gearItem(id = "one", name = "Regulator", schedules = listOf(gearSchedule("overdue")))))
        revision.value += 1
        advanceUntilIdle()

        assertNull(viewModel.dueCount.value)
    }
}
