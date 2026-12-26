package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentItem
import dev.divehub.shared.store.DiveStore
import kotlinx.serialization.json.Json

/** One Diver with their equipment items, as the Gear screen groups them (A-21, FAH-795). */
data class GearDiver(
    val id: String,
    val name: String,
    val items: List<EquipmentItem>,
)

/** Every managed Diver with their equipment, as the Gear screen reads it. */
data class GearSnapshot(val divers: List<GearDiver>)

/** What the Gear screen reads from the store: every managed Diver's items and the last successful sync time. */
data class GearRead(
    val snapshot: GearSnapshot,
    val syncedAt: String?,
)

/** The Gear screen's read side over the shared read store (ADR 0075): Divers and items, no API request. */
class StoreGear(private val store: DiveStore) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun read(): GearRead {
        val items = store.equipmentItems().mapNotNull { row ->
            runCatching { json.decodeFromString<EquipmentItem>(row.payloadJson) }.getOrNull()
        }
        val byDiver = items.groupBy { it.diverId }
        val divers = store.divers().map { diver -> GearDiver(diver.id, diver.name, byDiver[diver.id].orEmpty()) }
        // The equipment sync checkpoint (SyncEngine.ENTITY_EQUIPMENT, PHASE_META), not the logbook's last full sync:
        // a store upgraded before A-21 has a full-sync stamp but no equipment yet.
        val syncedAt = store.checkpoint(EQUIPMENT_ENTITY, META_PHASE)?.updatedAt
        return GearRead(GearSnapshot(divers), syncedAt)
    }

    private companion object {
        const val EQUIPMENT_ENTITY = "equipment"
        const val META_PHASE = "meta"
    }
}
