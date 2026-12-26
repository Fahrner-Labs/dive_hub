package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentItem
import dev.divehub.api.models.ServiceSchedule
import dev.divehub.api.models.ServiceScheduleDue
import dev.divehub.api.models.ServiceScheduleDueDives
import dev.divehub.api.models.ServiceScheduleDueHours
import dev.divehub.api.models.ServiceScheduleDueMonths
import kotlin.test.Test
import kotlin.test.assertEquals

private fun due(
    state: String,
    months: ServiceScheduleDueMonths? = null,
    dives: ServiceScheduleDueDives? = null,
    hours: ServiceScheduleDueHours? = null,
    reason: String? = null,
) = ServiceScheduleDue(
    anchor = "2026-01-01",
    state = state,
    reason = reason,
    months = months,
    dives = dives,
    hours = hours,
)

private fun schedule(
    state: String,
    id: String = "schedule-$state",
    active: Boolean = true,
    intervalMonths: Int? = null,
    intervalDives: Int? = null,
    intervalHours: Double? = null,
    months: ServiceScheduleDueMonths? = null,
    dives: ServiceScheduleDueDives? = null,
    hours: ServiceScheduleDueHours? = null,
) = ServiceSchedule(
    id = id,
    itemId = "item",
    name = "Service",
    intervalMonths = intervalMonths,
    intervalDives = intervalDives,
    intervalHours = intervalHours,
    startDate = "2026-01-01",
    active = active,
    version = 1,
    due = due(state, months, dives, hours),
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
    fun `the worst active schedule decides the item status and its due parts`() {
        val regulator = item(
            id = "item-1",
            name = "Regulator",
            schedules = listOf(
                schedule("ok"),
                schedule(
                    "due_soon",
                    id = "months",
                    intervalMonths = 12,
                    months = ServiceScheduleDueMonths(dueDate = "2027-03-15", remainingDays = 20, state = "due_soon"),
                ),
                schedule(
                    "overdue",
                    id = "dives",
                    intervalDives = 100,
                    dives = ServiceScheduleDueDives(used = 101, remaining = -1, state = "overdue"),
                ),
            ),
        )

        val result = gearStatus(regulator)

        assertEquals(GearItemStatus.Overdue, result.status)
        assertEquals(
            listOf(
                GearDuePart(
                    dimension = GearDueDimension.Dives,
                    state = "overdue",
                    interval = 100.0,
                    used = 101.0,
                    remaining = -1.0,
                ),
            ),
            result.parts,
        )
    }

    @Test
    fun `every non-ok dimension of the worst schedule is a part, worst first`() {
        val regulator = item(
            id = "item-1",
            name = "Regulator",
            schedules = listOf(
                schedule(
                    "overdue",
                    intervalMonths = 12,
                    intervalDives = 100,
                    intervalHours = 10.0,
                    months = ServiceScheduleDueMonths(dueDate = "2026-11-15", remainingDays = 0, state = "due"),
                    dives = ServiceScheduleDueDives(used = 101, remaining = -1, state = "overdue"),
                    hours = ServiceScheduleDueHours(used = 5.0, remaining = 5.0, state = "ok"),
                ),
            ),
        )

        val result = gearStatus(regulator)

        assertEquals(GearItemStatus.Overdue, result.status)
        assertEquals(listOf(GearDueDimension.Dives, GearDueDimension.Months), result.parts.map { it.dimension })
        assertEquals("2026-11", result.parts[1].dueMonth)
        assertEquals(12.0, result.parts[1].interval)
    }

    @Test
    fun `an item without an active schedule has no service line`() {
        val inactive = item(
            id = "item-1",
            name = "BCD",
            schedules = listOf(
                schedule(
                    "overdue",
                    active = false,
                    intervalDives = 100,
                    dives = ServiceScheduleDueDives(used = 101, remaining = -1, state = "overdue"),
                ),
            ),
        )

        assertEquals(GearServiceStatus(GearItemStatus.None, emptyList()), gearStatus(inactive))
        assertEquals(GearServiceStatus(GearItemStatus.None, emptyList()), gearStatus(item(id = "item-2", name = "Backplate")))
    }

    @Test
    fun `an up-to-date schedule has no due parts`() {
        val regulator = item(
            id = "item-1",
            name = "Regulator",
            schedules = listOf(
                schedule(
                    "ok",
                    intervalMonths = 12,
                    months = ServiceScheduleDueMonths(dueDate = "2027-06-15", remainingDays = 170, state = "ok"),
                ),
            ),
        )

        assertEquals(GearServiceStatus(GearItemStatus.Ok, emptyList()), gearStatus(regulator))
    }

    @Test
    fun `groups follow the frame order and put due items first inside each group`() {
        val overdue = schedule(
            "overdue",
            intervalDives = 100,
            dives = ServiceScheduleDueDives(used = 101, remaining = -1, state = "overdue"),
        )
        val dueSoon = schedule(
            "due_soon",
            intervalMonths = 12,
            months = ServiceScheduleDueMonths(dueDate = "2027-03-15", remainingDays = 20, state = "due_soon"),
        )
        val items = listOf(
            item(id = "bp", name = "Backplate", category = "backplate"),
            item(id = "dc", name = "Computer", category = "dive_computer", schedules = listOf(schedule("ok"))),
            item(id = "cyl", name = "Cylinder", category = "cylinder", schedules = listOf(dueSoon)),
            item(id = "reg-ok", name = "Regulator OK", schedules = listOf(schedule("ok"))),
            item(id = "reg-overdue", name = "Regulator overdue", schedules = listOf(overdue)),
        )

        val groups = gearGroups(items)

        assertEquals(listOf("regulator", "cylinder", "dive_computer", "backplate"), groups.map { it.category })
        assertEquals(listOf("reg-overdue", "reg-ok"), groups.first().rows.map { it.item.id })
    }

    @Test
    fun `the due count counts every due, due soon and overdue schedule across the snapshot`() {
        val snapshot = GearSnapshot(
            listOf(
                GearDiver(
                    id = "diver-1",
                    name = "Mira",
                    items = listOf(
                        item(
                            id = "reg",
                            name = "Regulator",
                            schedules = listOf(
                                schedule("overdue"),
                                schedule("due", id = "second"),
                                schedule("ok", id = "third"),
                                schedule("due_soon", id = "inactive", active = false),
                            ),
                        ),
                        item(id = "bp", name = "Backplate"),
                    ),
                ),
                GearDiver(
                    id = "diver-2",
                    name = "Jonas",
                    items = listOf(
                        item(
                            id = "cyl",
                            name = "Cylinder",
                            schedules = listOf(schedule("due_soon"), schedule("ok")),
                        ),
                    ),
                ),
            ),
        )

        assertEquals(3, snapshot.dueServiceCount())
    }
}
