package dev.divehub.android.ui.gear

import dev.divehub.api.models.EquipmentItem
import dev.divehub.api.models.ServiceSchedule
import dev.divehub.api.models.ServiceScheduleDue
import dev.divehub.shared.equipment.GearDiver
import dev.divehub.shared.equipment.GearSnapshot

internal fun gearDue(state: String, reason: String? = null): ServiceScheduleDue = ServiceScheduleDue(
    anchor = "2026-01-01",
    state = state,
    reason = reason,
    months = null,
    dives = null,
    hours = null,
)

internal fun gearSchedule(
    state: String,
    reason: String? = null,
    id: String = "schedule-$state",
    active: Boolean = true,
): ServiceSchedule = ServiceSchedule(
    id = id,
    itemId = "item",
    name = "Service",
    intervalMonths = 12,
    intervalDives = 100,
    intervalHours = null,
    startDate = "2026-01-01",
    active = active,
    version = 1,
    due = gearDue(state, reason),
)

internal fun gearItem(
    id: String,
    name: String,
    category: String = "regulator",
    diverId: String = "diver-1",
    serial: String? = null,
    status: String = "in_use",
    inUseUntil: String? = null,
    schedules: List<ServiceSchedule> = emptyList(),
): EquipmentItem = EquipmentItem(
    id = id,
    diverId = diverId,
    category = category,
    name = name,
    maker = null,
    model = null,
    serial = serial,
    purchaseDate = null,
    notes = null,
    equipmentStatus = status,
    onEveryDive = false,
    inUseFrom = "2026-01-01",
    inUseUntil = inUseUntil,
    version = 1,
    createdAt = "2026-01-01T00:00:00Z",
    updatedAt = "2026-01-01T00:00:00Z",
    deviceId = null,
    schedules = schedules,
)

internal fun gearSnapshot(vararg divers: GearDiver): GearSnapshot = GearSnapshot(divers.toList())

internal fun gearDiver(id: String, name: String, items: List<EquipmentItem>): GearDiver = GearDiver(id, name, items)

internal fun gearMixedItems(): List<EquipmentItem> = listOf(
    gearItem(
        id = "item-1",
        name = "Scubapro MK25 EVO",
        category = "regulator",
        serial = "8841",
        schedules = listOf(gearSchedule("overdue", "100 dives reached")),
    ),
    gearItem(
        id = "item-2",
        name = "Apeks XTX50",
        category = "regulator",
        serial = "3120",
        schedules = listOf(gearSchedule("due_soon", "due 2027-03")),
    ),
    gearItem(
        id = "item-3",
        name = "Faber 12 L steel",
        category = "cylinder",
        serial = "5567",
        schedules = listOf(gearSchedule("due_soon", "96 of 100 dives")),
    ),
    gearItem(
        id = "item-4",
        name = "Shearwater Perdix 2",
        category = "dive_computer",
        serial = "7710",
        schedules = listOf(gearSchedule("ok")),
    ),
    gearItem(id = "item-5", name = "Halcyon Eclipse", category = "backplate"),
)
