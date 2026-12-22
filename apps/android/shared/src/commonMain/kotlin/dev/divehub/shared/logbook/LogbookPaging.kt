package dev.divehub.shared.logbook

import dev.divehub.api.models.DiveListView

/** A logbook page holds 25 Dives (ADR 0040); paging is offset based (ADR 0017). */
const val LOGBOOK_PAGE_SIZE: Int = 25

/**
 * The offset paging the server-answered logbook filters (`changed-since-sent`, `not-at-provider`) still need; the
 * stored list is read whole. Pages are 1-based in the client.
 */
object LogbookPaging {
    fun offset(page: Int): Int = (page.coerceAtLeast(1) - 1) * LOGBOOK_PAGE_SIZE

    /** The 1-based page to request after [loadedRows] rows have been appended to the list. */
    fun nextPage(loadedRows: Int): Int =
        (loadedRows.coerceAtLeast(0) + LOGBOOK_PAGE_SIZE - 1) / LOGBOOK_PAGE_SIZE + 1

    /**
     * Appends a later page to the rows already shown, skipping a Dive that an offset shift repeated. Totals and counts
     * describe the whole query, so the newer page carries them; months keep the figures of all matching Dives, so a
     * month spanning two pages stays one heading.
     */
    fun append(loaded: DiveListView, next: DiveListView): DiveListView {
        val knownIds = loaded.dives.mapTo(mutableSetOf()) { it.id }
        val knownMonths = loaded.months.mapTo(mutableSetOf()) { it.month }
        return loaded.copy(
            dives = loaded.dives + next.dives.filter { knownIds.add(it.id) },
            total = next.total,
            counts = next.counts,
            totals = next.totals,
            months = loaded.months + next.months.filter { it.month !in knownMonths },
        )
    }
}
