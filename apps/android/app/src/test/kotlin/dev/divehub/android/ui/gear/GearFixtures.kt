package dev.divehub.android.ui.gear

import dev.divehub.api.models.EquipmentItem
import dev.divehub.api.models.ServiceSchedule
import dev.divehub.api.models.ServiceScheduleDue
import dev.divehub.api.models.ServiceScheduleDueDives
import dev.divehub.api.models.ServiceScheduleDueHours
import dev.divehub.api.models.ServiceScheduleDueMonths
import dev.divehub.shared.equipment.GearDiver
import dev.divehub.shared.equipment.GearSnapshot

internal fun dueMonths(state: String, dueDate: String, remainingDays: Int = 0): ServiceScheduleDueMonths =
    ServiceScheduleDueMonths(dueDate = dueDate, remainingDays = remainingDays, state = state)

internal fun dueDives(state: String, used: Int, remaining: Int): ServiceScheduleDueDives =
    ServiceScheduleDueDives(used = used, remaining = remaining, state = state)

internal fun dueHours(state: String, used: Double, remaining: Double): ServiceScheduleDueHours =
    ServiceScheduleDueHours(used = used, remaining = remaining, state = state)

internal fun gearSchedule(
    state: String,
    id: String = "schedule-$state",
    active: Boolean = true,
    intervalMonths: Int? = null,
    intervalDives: Int? = null,
    intervalHours: Double? = null,
    months: ServiceScheduleDueMonths? = null,
    dives: ServiceScheduleDueDives? = null,
    hours: ServiceScheduleDueHours? = null,
    reason: String? = null,
): ServiceSchedule = ServiceSchedule(
    id = id,
    itemId = "item",
    name = "Service",
    intervalMonths = intervalMonths,
    intervalDives = intervalDives,
    intervalHours = intervalHours,
    startDate = "2026-01-01",
    active = active,
    version = 1,
    due = ServiceScheduleDue(
        anchor = "2026-01-01",
        state = state,
        reason = reason,
        months = months,
        dives = dives,
        hours = hours,
    ),
)

internal fun gearMonthsSchedule(
    state: String,
    dueDate: String,
    remainingDays: Int,
    interval: Int = 12,
    id: String = "schedule-$state",
    reason: String? = null,
): ServiceSchedule = gearSchedule(
    state = state,
    id = id,
    intervalMonths = interval,
    months = dueMonths(state, dueDate, remainingDays),
    reason = reason,
)

internal fun gearDivesSchedule(
    state: String,
    used: Int,
    remaining: Int,
    interval: Int = 100,
    id: String = "schedule-$state",
    reason: String? = null,
): ServiceSchedule = gearSchedule(
    state = state,
    id = id,
    intervalDives = interval,
    dives = dueDives(state, used, remaining),
    reason = reason,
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
        schedules = listOf(gearDivesSchedule("overdue", used = 101, remaining = -1, reason = "100 dives reached")),
    ),
    gearItem(
        id = "item-2",
        name = "Apeks XTX50",
        category = "regulator",
        serial = "3120",
        schedules = listOf(gearMonthsSchedule("due_soon", "2027-03-15", remainingDays = 20, reason = "due 2027-03")),
    ),
    gearItem(
        id = "item-3",
        name = "Faber 12 L steel",
        category = "cylinder",
        serial = "5567",
        schedules = listOf(gearDivesSchedule("due_soon", used = 96, remaining = 4, reason = "4 dives to go")),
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
