package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentItem

/** How an in-use item's worst service schedule reads in its row's status line. */
enum class GearItemStatus { Overdue, Due, Soon, Ok, None }

/** The due dimension a reason part comes from (F8: months, dives or hours). */
enum class GearDueDimension { Months, Dives, Hours }

/**
 * One non-ok dimension of the worst service schedule, with the structured parts the screen formats in the UI language
 * (FAH-941 critique: never the server's English `reason`). [interval] is the schedule's interval, [used] and
 * [remaining] come from the due numbers, and [dueMonth] is YYYY-MM for the months dimension.
 */
data class GearDuePart(
    val dimension: GearDueDimension,
    val state: String,
    val interval: Double,
    val used: Double,
    val remaining: Double,
    val dueMonth: String? = null,
)

data class GearRow(
    val item: EquipmentItem,
    val status: GearItemStatus,
    val parts: List<GearDuePart>,
) {
    val severity: Int
        get() = when (status) {
            GearItemStatus.Overdue -> 4
            GearItemStatus.Due -> 3
            GearItemStatus.Soon -> 2
            GearItemStatus.Ok -> 1
            GearItemStatus.None -> 0
        }
}

data class GearGroup(val category: String, val rows: List<GearRow>)

data class GearServiceStatus(val status: GearItemStatus, val parts: List<GearDuePart>)

/** The frame's category order (F8): Regulators, Cylinders, Dive computers, Backplates, then the rest. */
private val CategoryOrder = listOf(
    "regulator",
    "cylinder",
    "dive_computer",
    "backplate",
    "bcd",
    "wing",
    "drysuit",
    "wetsuit",
    "transmitter",
    "light",
    "camera",
    "fins",
    "other",
)
private val KnownCategories = CategoryOrder.toSet()

/**
 * The number of schedules that are overdue, due or due soon across the snapshot's Divers: the navigation's count
 * (ADR 0034, FAH-959), the same length as the web's `GET /api/equipment/due`.
 */
fun GearSnapshot.dueServiceCount(): Int = divers.sumOf { diver ->
    diver.items.sumOf { item ->
        item.schedules.count { it.active && it.due != null && it.due.state != "ok" }
    }
}

/** Groups the items by category, categories in the frame's order and due items first inside each tile. */
fun gearGroups(items: List<EquipmentItem>): List<GearGroup> = items
    .map { item ->
        val status = gearStatus(item)
        GearRow(item, status.status, status.parts)
    }
    .groupBy { if (it.item.category in KnownCategories) it.item.category else "other" }
    .entries
    .sortedBy { CategoryOrder.indexOf(it.key) }
    .map { (category, rows) ->
        GearGroup(
            category = category,
            rows = rows.sortedWith(compareByDescending<GearRow> { it.severity }),
        )
    }

/** The item's worst active schedule and each non-ok dimension of it, worst first; no active schedule means no line. */
fun gearStatus(item: EquipmentItem): GearServiceStatus {
    val worst = item.schedules
        .filter { it.active && it.due != null }
        .maxByOrNull { dueRank(it.due!!.state) }
        ?: return GearServiceStatus(GearItemStatus.None, emptyList())
    val due = worst.due ?: return GearServiceStatus(GearItemStatus.None, emptyList())
    val status = when (due.state) {
        "overdue" -> GearItemStatus.Overdue
        "due" -> GearItemStatus.Due
        "due_soon" -> GearItemStatus.Soon
        else -> GearItemStatus.Ok
    }
    if (status == GearItemStatus.Ok) return GearServiceStatus(status, emptyList())
    val parts = buildList {
        worst.intervalMonths?.let { interval ->
            due.months?.takeIf { it.state != "ok" }?.let { months ->
                add(
                    GearDuePart(
                        dimension = GearDueDimension.Months,
                        state = months.state,
                        interval = interval.toDouble(),
                        used = 0.0,
                        remaining = months.remainingDays.toDouble(),
                        dueMonth = months.dueDate.take(7),
                    ),
                )
            }
        }
        worst.intervalDives?.let { interval ->
            due.dives?.takeIf { it.state != "ok" }?.let { dives ->
                add(
                    GearDuePart(
                        dimension = GearDueDimension.Dives,
                        state = dives.state,
                        interval = interval.toDouble(),
                        used = dives.used.toDouble(),
                        remaining = dives.remaining.toDouble(),
                    ),
                )
            }
        }
        worst.intervalHours?.let { interval ->
            due.hours?.takeIf { it.state != "ok" }?.let { hours ->
                add(
                    GearDuePart(
                        dimension = GearDueDimension.Hours,
                        state = hours.state,
                        interval = interval,
                        used = hours.used,
                        remaining = hours.remaining,
                    ),
                )
            }
        }
    }.sortedByDescending { dueRank(it.state) }
    return GearServiceStatus(status, parts)
}

private fun dueRank(state: String): Int = when (state) {
    "overdue" -> 3
    "due" -> 2
    "due_soon" -> 1
    else -> 0
}
