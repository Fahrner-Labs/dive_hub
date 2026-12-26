package dev.divehub.shared.equipment

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.api.models.EquipmentItem
import dev.divehub.api.models.ServiceSchedule
import dev.divehub.api.models.ServiceScheduleDue
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.Diver
import dev.divehub.shared.store.EquipmentItemRow
import dev.divehub.shared.store.SyncCheckpoint
import dev.divehub.shared.store.SyncState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val JSON = Json { ignoreUnknownKeys = true; explicitNulls = false }

private fun item(id: String = "item-1", diverId: String = "diver-1") = EquipmentItem(
    id = id,
    diverId = diverId,
    category = "regulator",
    name = "Scubapro MK25 EVO",
    maker = null,
    model = null,
    serial = "8841",
    purchaseDate = null,
    notes = null,
    equipmentStatus = "in_use",
    onEveryDive = false,
    inUseFrom = "2026-01-01",
    inUseUntil = null,
    version = 3,
    createdAt = "2026-01-01T00:00:00Z",
    updatedAt = "2026-01-01T00:00:00Z",
    deviceId = null,
    schedules = listOf(
        ServiceSchedule(
            id = "schedule-1",
            itemId = id,
            name = "Annual",
            intervalMonths = 12,
            intervalDives = null,
            intervalHours = null,
            startDate = "2026-01-01",
            active = true,
            version = 1,
            due = ServiceScheduleDue("2026-01-01", "ok", null, null, null, null),
        ),
    ),
)

private fun row(item: EquipmentItem) = EquipmentItemRow(
    id = item.id,
    diverId = item.diverId,
    version = item.version.toLong(),
    category = item.category,
    equipmentStatus = item.equipmentStatus,
    payloadJson = JSON.encodeToString(item),
)

class StoreGearTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val store = DiveStore.create(driver)

    @AfterTest
    fun close() = driver.close()

    private fun seedDiver() {
        store.upsertDiver(Diver("diver-1", "Mira", isOwn = true, external = false, apneaCounts = false, divesBefore = 0))
    }

    @Test
    fun `an upgraded store with a full-sync stamp but no equipment checkpoint has no gear yet`() {
        seedDiver()
        store.saveSyncState(SyncState(lastFullSyncAt = "2026-12-01T10:00:00Z", schemaVersion = store.syncState().schemaVersion))

        val read = StoreGear(store).read()

        assertNull(read.syncedAt)
        assertEquals(emptyList(), read.snapshot.divers.single().items)
    }

    @Test
    fun `reads the equipment snapshot with the equipment checkpoint time and skips a corrupt payload`() {
        seedDiver()
        val good = item()
        store.replaceEquipment(listOf(row(good), row(item(id = "bad")).copy(payloadJson = "not json")))
        store.saveCheckpoint(
            SyncCheckpoint("equipment", "meta", done = true, updatedAt = "2026-12-19T13:02:00Z"),
        )

        val read = StoreGear(store).read()

        assertEquals("2026-12-19T13:02:00Z", read.syncedAt)
        val diver = read.snapshot.divers.single()
        assertEquals("Mira", diver.name)
        assertEquals(listOf("item-1"), diver.items.map { it.id })
        assertEquals("8841", diver.items.single().serial)
        assertEquals("ok", diver.items.single().schedules.single().due?.state)
    }
}
