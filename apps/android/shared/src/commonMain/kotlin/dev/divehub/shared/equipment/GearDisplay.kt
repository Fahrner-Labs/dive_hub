package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentItem

/** How an in-use item's worst service schedule reads in its row's status line. */
enum class GearItemStatus { Overdue, Due, Soon, Ok, None }

data class GearRow(
    val item: EquipmentItem,
    val status: GearItemStatus,
    val reason: String?,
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

/** Groups the items by category, categories in the frame's order and due items first inside each tile. */
fun gearGroups(items: List<EquipmentItem>): List<GearGroup> = items
    .map { item ->
        val (status, reason) = gearStatus(item)
        GearRow(item, status, reason)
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

/** The item's worst active schedule; an item with no active schedule has no service line. */
fun gearStatus(item: EquipmentItem): Pair<GearItemStatus, String?> {
    val dues = item.schedules.filter { it.active }.mapNotNull { it.due }
    if (dues.isEmpty()) return GearItemStatus.None to null
    val worst = dues.maxByOrNull { dueRank(it.state) } ?: return GearItemStatus.None to null
    return when (worst.state) {
        "overdue" -> GearItemStatus.Overdue
        "due" -> GearItemStatus.Due
        "due_soon" -> GearItemStatus.Soon
        else -> GearItemStatus.Ok
    } to worst.reason
}

private fun dueRank(state: String): Int = when (state) {
    "overdue" -> 3
    "due" -> 2
    "due_soon" -> 1
    else -> 0
}
