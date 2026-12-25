package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentItem
import dev.divehub.api.models.ServiceSchedule
import dev.divehub.api.models.ServiceScheduleDue
import kotlin.test.Test
import kotlin.test.assertEquals

private fun due(state: String, reason: String? = null) = ServiceScheduleDue(
    anchor = "2026-01-01",
    state = state,
    reason = reason,
    months = null,
    dives = null,
    hours = null,
)

private fun schedule(state: String, reason: String? = null, active: Boolean = true) = ServiceSchedule(
    id = "schedule-$state",
    itemId = "item",
    name = "Service",
    intervalMonths = 12,
    intervalDives = 100,
    intervalHours = null,
    startDate = "2026-01-01",
    active = active,
    version = 1,
    due = due(state, reason),
)

private fun item(id: String, name: String, category: String = "regulator", schedules: List<ServiceSchedule> = emptyList()) =
    EquipmentItem(
        id = id,
        diverId = "diver-1",
        category = category,
        name = name,
        maker = null,
        model = null,
        serial = null,
        purchaseDate = null,
        notes = null,
        equipmentStatus = "in_use",
        onEveryDive = false,
        inUseFrom = "2026-01-01",
        inUseUntil = null,
        version = 1,
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = "2026-01-01T00:00:00Z",
        deviceId = null,
        schedules = schedules,
    )

class GearDisplayTest {
    @Test
    fun `the worst active schedule decides the item status and reason`() {
        val regulator = item(
            id = "item-1",
            name = "Regulator",
            schedules = listOf(schedule("ok"), schedule("due_soon", "due 2027-03"), schedule("overdue", "100 dives reached")),
        )

        assertEquals(GearItemStatus.Overdue to "100 dives reached", gearStatus(regulator))
    }

    @Test
    fun `an item without an active schedule has no service line`() {
        val inactive = item(id = "item-1", name = "BCD", schedules = listOf(schedule("overdue", "100 dives reached", active = false)))

        assertEquals(GearItemStatus.None to null, gearStatus(inactive))
        assertEquals(GearItemStatus.None to null, gearStatus(item(id = "item-2", name = "Backplate")))
    }

    @Test
    fun `groups follow the frame order and put due items first inside each group`() {
        val items = listOf(
            item(id = "bp", name = "Backplate", category = "backplate"),
            item(id = "dc", name = "Computer", category = "dive_computer", schedules = listOf(schedule("ok"))),
            item(id = "cyl", name = "Cylinder", category = "cylinder", schedules = listOf(schedule("due_soon", "due 2027-03"))),
            item(id = "reg-ok", name = "Regulator OK", schedules = listOf(schedule("ok"))),
            item(id = "reg-overdue", name = "Regulator overdue", schedules = listOf(schedule("overdue", "100 dives reached"))),
        )

        val groups = gearGroups(items)

        assertEquals(listOf("regulator", "cylinder", "dive_computer", "backplate"), groups.map { it.category })
        assertEquals(listOf("reg-overdue", "reg-ok"), groups.first().rows.map { it.item.id })
    }
}
