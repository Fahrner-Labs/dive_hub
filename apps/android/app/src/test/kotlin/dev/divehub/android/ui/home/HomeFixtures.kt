package dev.divehub.android.ui.home

import dev.divehub.android.ui.logbook.LogbookUiState
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemGasesItem
import dev.divehub.api.models.DiveListViewDivesItemParticipantsItem
import dev.divehub.api.models.DiveListViewDivesItemSite
import dev.divehub.api.models.DiveListViewMonthsItem
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.api.models.DiveProfileView
import dev.divehub.api.models.EquipmentDue
import dev.divehub.api.models.EquipmentDueDue
import dev.divehub.api.models.EquipmentDueDueDives
import dev.divehub.api.models.EquipmentDueDueHours
import dev.divehub.api.models.EquipmentDueDueMonths

internal fun homeDive(
    id: String,
    number: Int,
    site: String?,
    startsAt: String = "2026-12-12T09:41:00Z",
    maxDepthM: Double = 38.2,
    durationSeconds: Double = 3_120.0,
    recordings: Int = 1,
    fromProvider: String? = null,
    gases: List<DiveListViewDivesItemGasesItem> = listOf(DiveListViewDivesItemGasesItem(o2 = 32.0, he = 0.0)),
    participants: List<DiveListViewDivesItemParticipantsItem> = emptyList(),
    profile: DiveProfileView? = DiveProfileView(
        depthsM = listOf(0.0, 4.0, 18.0, maxDepthM, 20.0, 6.0, 0.0),
        spanSeconds = durationSeconds,
        ascentBands = emptyList(),
    ),
): DiveListViewDivesItem = DiveListViewDivesItem(
    id = id,
    diverId = "diver",
    number = number,
    startsAt = startsAt,
    utcOffsetSeconds = 3_600,
    utcOffsetSource = "device",
    durationSeconds = durationSeconds,
    maxDepthM = maxDepthM,
    avgDepthM = maxDepthM / 2,
    site = site?.let { DiveListViewDivesItemSite(id = "site-$id", name = it) },
    findings = 0,
    recordings = recordings,
    fromProvider = fromProvider,
    gases = gases,
    surfaceIntervalSeconds = null,
    participants = participants,
    waiting = emptyList(),
    profile = profile,
)

internal val homeRecent = listOf(
    homeDive(
        id = "dive-46",
        number = 46,
        site = "Blue Hole",
        participants = listOf(
            DiveListViewDivesItemParticipantsItem("diver-2", "Mara Tauber", "buddy"),
            DiveListViewDivesItemParticipantsItem("diver-3", "Jonas Klein", "guide"),
        ),
    ),
    homeDive(
        id = "dive-45",
        number = 45,
        site = "Canyon",
        startsAt = "2026-12-11T10:12:00Z",
        maxDepthM = 27.4,
        durationSeconds = 2_880.0,
        gases = listOf(DiveListViewDivesItemGasesItem(o2 = 21.0, he = 0.0)),
        participants = listOf(DiveListViewDivesItemParticipantsItem("diver-2", "Mara Tauber", "buddy")),
    ),
    homeDive(
        id = "dive-44",
        number = 44,
        site = null,
        startsAt = "2026-12-09T14:30:00Z",
        maxDepthM = 18.9,
        durationSeconds = 3_660.0,
        recordings = 0,
        fromProvider = "ssi",
        gases = listOf(DiveListViewDivesItemGasesItem(o2 = 21.0, he = 0.0)),
        profile = null,
    ),
)

internal fun homeLogbook(
    dives: List<DiveListViewDivesItem> = homeRecent,
    total: Int = 142,
    loading: Boolean = false,
    error: String? = null,
    offline: Boolean = false,
    syncedAt: String? = "2026-12-12T14:02:00Z",
    profilePending: Set<String> = emptySet(),
    hasData: Boolean = error == null && !loading,
): LogbookUiState {
    val data = if (!hasData) null else DiveListView(
        dives = dives,
        total = total,
        counts = DiveListViewCounts(3, 1, 0, 0, 0),
        totals = DiveListViewTotals(
            dives = total,
            durationSeconds = 345_600.0,
            deepestM = 41.2,
            lastDiveAt = dives.firstOrNull()?.startsAt,
        ),
        months = listOf(DiveListViewMonthsItem("2026-12", dives.size, dives.sumOf { it.durationSeconds })),
    )
    return LogbookUiState(
        loading = loading,
        data = data,
        lastCounts = data?.counts,
        error = error,
        offline = offline,
        syncedAt = syncedAt,
        profilePending = profilePending,
    )
}

internal fun homeDueItem(
    itemName: String = "Regulator",
    scheduleName: String = "service",
    category: String = "regulator",
    state: String = "due_soon",
    reason: String? = "8 dives to go",
    months: EquipmentDueDueMonths? = EquipmentDueDueMonths("2027-01-15", 20, state),
    dives: EquipmentDueDueDives? = EquipmentDueDueDives(92, 8, state),
    hours: EquipmentDueDueHours? = null,
): EquipmentDue = EquipmentDue(
    itemId = "item-$itemName",
    itemName = itemName,
    category = category,
    diverId = "diver-1",
    diverName = "Mara Tauber",
    scheduleId = "schedule-$itemName",
    scheduleName = scheduleName,
    due = EquipmentDueDue(
        anchor = "2026-01-01",
        state = state,
        reason = reason,
        months = months,
        dives = dives,
        hours = hours,
    ),
)
