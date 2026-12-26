package dev.divehub.shared.store

import dev.divehub.api.models.SiteView
import kotlinx.serialization.json.Json

/**
 * One row of the offline store's `dive` table: the columns the logbook list and the detail screen read, plus the
 * server's identity/version/tombstone fields the later sync and change feed need (ADR 0075).
 *
 * Timestamps are the API's ISO-8601 strings; JSON columns are the API's JSON payloads unchanged, so a client parses
 * them with the generated API models instead of a second hand-written mapping.
 */
data class Dive(
    val id: String,
    val diverId: String,
    val version: Long? = null,
    val deletedAt: String? = null,
    val startsAt: String,
    val utcOffsetSeconds: Long? = null,
    val utcOffsetSource: String? = null,
    val durationSeconds: Long? = null,
    val maxDepthM: Double? = null,
    val avgDepthM: Double? = null,
    val siteId: String? = null,
    val waterType: String? = null,
    val fromProvider: String? = null,
    val notes: String? = null,
    val suitJson: String? = null,
    val weightingFeedbackJson: String? = null,
    val leadJson: String? = null,
    val leadTotalKg: Double? = null,
    val sacLitresPerMinute: Double? = null,
    val sacBarPerMinute: Double? = null,
    val sacMissing: String? = null,
    val number: Long? = null,
    val findingsCount: Long? = null,
    val summaryJson: String? = null,
    /** The API's own list row (`GET /api/dives`), so the logbook screen draws exactly what the server sent. */
    val listJson: String? = null,
    /** The API's own Dive view (`GET /api/dives/{id}`), so the dive page draws exactly what the server sent. */
    val detailJson: String? = null,
)

data class Recording(
    val id: String,
    val diveId: String,
    val isPrimary: Boolean,
    val deviceJson: String? = null,
    val startsAt: String,
    val durationSeconds: Long,
    val maxDepthM: Double? = null,
    val parser: String,
    val partOf: String? = null,
    val deletedAt: String? = null,
    val summaryJson: String = "{}",
    val channelsJson: String = "[]",
)

/** One channel's samples, as the API sent them: offsets in milliseconds and integer values, both JSON arrays. */
data class RecordingSeries(
    val recordingId: String,
    val channel: String,
    val offsetsMsJson: String,
    val valuesJson: String,
    val fetchedAt: String,
)

data class Cylinder(
    val diveId: String,
    val position: Long,
    val volumeL: Double? = null,
    val material: String? = null,
    val o2: Double? = null,
    val he: Double? = null,
    val startPressureBar: Double? = null,
    val endPressureBar: Double? = null,
    val fromPod: Boolean = false,
    val seriesJson: String? = null,
)

data class DiveSite(
    val id: String,
    val version: Long? = null,
    val name: String,
    val waterType: String? = null,
    val positionJson: String? = null,
    val countryCode: String? = null,
    val mergedInto: String? = null,
    val deletedAt: String? = null,
    val payloadJson: String = "{}",
)

data class DiveCentre(
    val id: String,
    val version: Long,
    val name: String,
    val displayName: String,
    val deletedAt: String? = null,
    val payloadJson: String = "{}",
)

/** A site's place values for a picker row: the stored country code and the water body from its API view. */
data class SitePlace(
    val country: String?,
    val waterBody: String?,
)

private val SITE_PAYLOAD_JSON = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** The stored [SiteView]'s place values; the row's country column wins, and a payload-less row falls back to it. */
fun DiveSite.place(): SitePlace? {
    val view = runCatching { SITE_PAYLOAD_JSON.decodeFromString(SiteView.serializer(), payloadJson) }.getOrNull()
    val country = countryCode?.takeIf { it.isNotBlank() } ?: view?.country?.takeIf { it.isNotBlank() }
    val waterBody = view?.waterBody?.takeIf { it.isNotBlank() }
    return if (country == null && waterBody == null) null else SitePlace(country, waterBody)
}

data class Diver(
    val id: String,
    val name: String,
    val isOwn: Boolean,
    val external: Boolean,
    val apneaCounts: Boolean,
    val divesBefore: Long,
    val mergedInto: String? = null,
    val deletedAt: String? = null,
    val payloadJson: String = "{}",
)

data class BodyWeight(
    val diverId: String,
    val date: String,
    val kg: Double,
)

/** One row of `equipment_item`: identity columns plus the API's EquipmentItem JSON (schedules and due inside). */
data class EquipmentItemRow(
    val id: String,
    val diverId: String,
    val version: Long,
    val category: String,
    val equipmentStatus: String,
    val payloadJson: String = "{}",
)

/** Resume state of one sync phase (entity + phase), advanced inside the phase's write transaction. */
data class SyncCheckpoint(
    val entity: String,
    val phase: String,
    val cursor: String? = null,
    val pageOffset: Long? = null,
    val done: Boolean = false,
    val updatedAt: String,
)

/** The singleton sync state the staleness label reads. */
data class SyncState(
    val lastFullSyncAt: String? = null,
    val lastHintAt: String? = null,
    val schemaVersion: Long,
    /** The last list page's per-filter counts, JSON as `DiveListViewCounts`; null before the first list sync. */
    val countsJson: String? = null,
    /**
     * The change feed's durable position (ADR 0083 D6), opaque (`<xid>:<seq>`); null until a feed-capable server is
     * bootstrapped, and while only a pre-feed server has answered. The next refresh follows it.
     */
    val feedCursor: String? = null,
)

/** A pending write's kind (ADR 0084 D4): a field patch that merges, or a deferred action that replays verbatim. */
enum class PendingWriteKind(val wire: String) {
    Patch("patch"),
    Action("action"),
    ;

    companion object {
        fun fromWire(value: String): PendingWriteKind = entries.firstOrNull { it.wire == value } ?: Patch
    }
}

/**
 * Where an entry stands: waiting, read and waiting for the User's decision (a scan), parked as a conflict, or failed
 * with a reason the UI can show. [Awaiting] is never replayed until the User acts; the queue still holds its payload.
 */
enum class PendingWriteStatus(val wire: String) {
    Pending("pending"),
    Awaiting("awaiting"),
    Conflicted("conflicted"),
    Failed("failed"),
    ;

    companion object {
        fun fromWire(value: String): PendingWriteStatus = entries.firstOrNull { it.wire == value } ?: Pending
    }
}

/** What a replayed scan resolved to (T11): the code was read, or became a Diver or a centre, or was refused. */
enum class ScanStatus(val wire: String) {
    /** The server read the code but nothing was written: the screen shows what it is and asks what to do. */
    Read("read"),

    /** The write made a new Diver or Dive centre. */
    Created("created"),

    /** The write found the person or centre already here and brought it up to date. */
    Existing("existing"),

    /** The server refused the scan; [ScanResult.errorCode] names why. */
    Failed("failed"),
    ;

    companion object {
        fun fromWire(value: String): ScanStatus = entries.firstOrNull { it.wire == value } ?: Failed
    }
}

/**
 * One resolved scan on the scanner screen (T11). [detailJson] is the API's own answer for a [ScanStatus.Read] (a
 * centre's fields, or a person's and what taking the code would change); [entityId] is the Diver or centre it names,
 * or for a centre not here yet the client uuid its create will carry. [actionId] is the queued read the result came
 * from: taking a person's code needs that action's text, which stays in the queue, never in this table. Acting or
 * dismissing deletes the action and the row.
 */
data class ScanResult(
    val id: Long,
    val at: String,
    val status: ScanStatus,
    val kind: String? = null,
    val name: String? = null,
    val entityId: String? = null,
    val detailJson: String? = null,
    val errorCode: String? = null,
    val actionId: Long? = null,
)

/**
 * One queued write (ADR 0084 D4). A patch carries the field→value body a replay sends, the `baseVersion` it started
 * from and the stored API payload it was made against (`baseJson`); the three-way merge needs all three. `conflictJson`
 * holds a parked entry's per-field base/server/local values for the resolution surface (T6b).
 */
data class PendingWrite(
    val id: Long,
    val kind: PendingWriteKind,
    val entityType: String,
    val entityId: String,
    val payloadJson: String,
    val enqueuedAt: String,
    val baseVersion: Long? = null,
    val baseJson: String? = null,
    val status: PendingWriteStatus = PendingWriteStatus.Pending,
    val lastError: String? = null,
    val conflictJson: String? = null,
)
