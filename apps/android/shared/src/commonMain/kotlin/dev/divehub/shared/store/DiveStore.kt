package dev.divehub.shared.store

import app.cash.sqldelight.db.SqlDriver
import dev.divehub.shared.PendingWriteQueue
import dev.divehub.shared.UserScopedStore
import dev.divehub.shared.store.db.Body_weight
import dev.divehub.shared.store.db.Cylinder as CylinderRow
import dev.divehub.shared.store.db.Dive as DiveRow
import dev.divehub.shared.store.db.DiveHubDatabase
import dev.divehub.shared.store.db.Dive_centre
import dev.divehub.shared.store.db.Dive_site
import dev.divehub.shared.store.db.Diver as DiverRow
import dev.divehub.shared.store.db.Equipment_item
import dev.divehub.shared.store.db.Pending_write
import dev.divehub.shared.store.db.Recording as RecordingRow
import dev.divehub.shared.store.db.Recording_series
import dev.divehub.shared.store.db.Scan_result
import dev.divehub.shared.store.db.Sync_checkpoint
import dev.divehub.shared.store.db.Sync_state

/**
 * The offline read store (ADR 0075): the single source for the UI's logbook reads.
 *
 * The facade wraps SQLDelight's generated queries in typed models and owns the transaction boundaries: a sync page or
 * a wipe is one transaction, so a crash never leaves half a page or half a wipe behind. It is synchronous by design;
 * the sync engine and the screens call it off the main thread.
 */
class DiveStore internal constructor(private val database: DiveHubDatabase) : UserScopedStore, PendingWriteQueue {
    private val queries = database.diveHubQueries

    /** The logbook's dive; a tombstone is not part of the logbook (the sync reads [diveIncludingDeleted]). */
    fun dive(id: String): Dive? = queries.selectDiveById(id).executeAsOneOrNull()?.toModel()

    fun diveIncludingDeleted(id: String): Dive? = queries.selectAnyDiveById(id).executeAsOneOrNull()?.toModel()

    /** The logbook page, newest start first, without tombstones (the list's normal order). */
    fun dives(limit: Long = DEFAULT_PAGE_SIZE, offset: Long = 0): List<Dive> =
        queries.selectDivesPage(limit, offset).executeAsList().map(DiveRow::toModel)

    /** Every row, tombstones included: the sync's view, not the logbook's. */
    fun allDives(): List<Dive> = queries.selectAllDives().executeAsList().map(DiveRow::toModel)

    fun diveCount(): Long = queries.selectDiveCount().executeAsOne()

    /** Live (non-tombstoned) Dives per site, for Places' site counts (A-20). */
    fun liveDiveCountsBySite(): Map<String, Int> =
        queries.selectLiveDiveCountsBySite().executeAsList().associate { it.siteId.orEmpty() to it.diveCount.toInt() }

    fun activeDiveCount(): Long = queries.selectActiveDiveCount().executeAsOne()

    fun detailedDiveCount(): Long = queries.selectDetailedDiveCount().executeAsOne()

    fun divesAwaitingProfilesCount(profileEntityPrefix: String, profilePhase: String): Long =
        queries.selectDivesAwaitingProfilesCount(profileEntityPrefix, profilePhase).executeAsOne()

    fun upsertDive(dive: Dive) {
        queries.upsertDive(
            id = dive.id,
            diverId = dive.diverId,
            version = dive.version,
            deletedAt = dive.deletedAt,
            startsAt = dive.startsAt,
            utcOffsetSeconds = dive.utcOffsetSeconds,
            utcOffsetSource = dive.utcOffsetSource,
            durationSeconds = dive.durationSeconds,
            maxDepthM = dive.maxDepthM,
            avgDepthM = dive.avgDepthM,
            siteId = dive.siteId,
            waterType = dive.waterType,
            fromProvider = dive.fromProvider,
            notes = dive.notes,
            suitJson = dive.suitJson,
            weightingFeedbackJson = dive.weightingFeedbackJson,
            leadJson = dive.leadJson,
            leadTotalKg = dive.leadTotalKg,
            sacLitresPerMinute = dive.sacLitresPerMinute,
            sacBarPerMinute = dive.sacBarPerMinute,
            sacMissing = dive.sacMissing,
            number = dive.number,
            findingsCount = dive.findingsCount,
            summaryJson = dive.summaryJson,
            listJson = dive.listJson,
            detailJson = dive.detailJson,
        )
    }

    /**
     * Write a deletion tombstone without touching the row's detail: a Dive deleted elsewhere leaves the logbook but
     * keeps its cached values, and is never hard-deleted locally (sync slice D3). An unknown id writes nothing.
     */
    fun markDiveDeleted(id: String, deletedAt: String, version: Long? = null) {
        queries.markDiveDeleted(deletedAt = deletedAt, version = version, id = id)
    }

    fun recording(id: String): Recording? = queries.selectRecordingById(id).executeAsOneOrNull()?.toModel()

    fun recordingIncludingDeleted(id: String): Recording? =
        queries.selectAnyRecordingById(id).executeAsOneOrNull()?.toModel()

    fun recordings(diveId: String): List<Recording> =
        queries.selectRecordingsByDive(diveId).executeAsList().map(RecordingRow::toModel)

    fun allRecordings(): List<Recording> = queries.selectAllRecordings().executeAsList().map(RecordingRow::toModel)

    /** Every Recording of a Dive, tombstones included: the detail pass reconciles what the server still lists. */
    fun allRecordingsForDive(diveId: String): List<Recording> =
        queries.selectAnyRecordingsByDive(diveId).executeAsList().map(RecordingRow::toModel)

    fun deleteRecording(id: String) {
        queries.deleteRecording(id)
    }

    fun upsertRecording(recording: Recording) {
        queries.upsertRecording(
            id = recording.id,
            diveId = recording.diveId,
            isPrimary = recording.isPrimary.toLong(),
            deviceJson = recording.deviceJson,
            startsAt = recording.startsAt,
            durationSeconds = recording.durationSeconds,
            maxDepthM = recording.maxDepthM,
            parser = recording.parser,
            partOf = recording.partOf,
            deletedAt = recording.deletedAt,
            summaryJson = recording.summaryJson,
            channelsJson = recording.channelsJson,
        )
    }

    fun series(recordingId: String): List<RecordingSeries> =
        queries.selectSeries(recordingId).executeAsList().map(Recording_series::toModel)

    fun series(recordingId: String, channel: String): RecordingSeries? =
        queries.selectSeriesFor(recordingId, channel).executeAsOneOrNull()?.toModel()

    fun allSeries(): List<RecordingSeries> = queries.selectAllSeries().executeAsList().map(Recording_series::toModel)

    fun upsertSeries(series: RecordingSeries) {
        queries.upsertSeries(
            recordingId = series.recordingId,
            channel = series.channel,
            offsetsMsJson = series.offsetsMsJson,
            valuesJson = series.valuesJson,
            fetchedAt = series.fetchedAt,
        )
    }

    /** Drop a Recording's series before a refetch writes the channels the server now reports. */
    fun deleteSeries(recordingId: String) {
        queries.deleteSeriesFor(recordingId)
    }

    fun cylinders(diveId: String): List<Cylinder> =
        queries.selectCylindersByDive(diveId).executeAsList().map(CylinderRow::toModel)

    fun allCylinders(): List<Cylinder> = queries.selectAllCylinders().executeAsList().map(CylinderRow::toModel)

    fun deleteCylinders(diveId: String) {
        queries.deleteCylindersForDive(diveId)
    }

    fun upsertCylinder(cylinder: Cylinder) {
        queries.upsertCylinder(
            diveId = cylinder.diveId,
            position = cylinder.position,
            volumeL = cylinder.volumeL,
            material = cylinder.material,
            o2 = cylinder.o2,
            he = cylinder.he,
            startPressureBar = cylinder.startPressureBar,
            endPressureBar = cylinder.endPressureBar,
            fromPod = cylinder.fromPod.toLong(),
            seriesJson = cylinder.seriesJson,
        )
    }

    fun diveSite(id: String): DiveSite? = queries.selectDiveSiteById(id).executeAsOneOrNull()?.toModel()

    fun diveSiteIncludingDeleted(id: String): DiveSite? =
        queries.selectAnyDiveSiteById(id).executeAsOneOrNull()?.toModel()

    fun diveSites(): List<DiveSite> = queries.selectLiveDiveSites().executeAsList().map(Dive_site::toModel)

    fun allDiveSites(): List<DiveSite> = queries.selectAllDiveSites().executeAsList().map(Dive_site::toModel)

    fun liveDiveSiteCount(): Long = queries.selectLiveDiveSiteCount().executeAsOne()

    /** Hide a site the feed reported gone: a tombstone, never a hard delete (ADR 0083 D1). */
    fun markDiveSiteDeleted(id: String, deletedAt: String) {
        queries.markDiveSiteDeleted(deletedAt = deletedAt, id = id)
    }

    fun upsertDiveSite(site: DiveSite) {
        queries.upsertDiveSite(
            id = site.id,
            version = site.version,
            name = site.name,
            waterType = site.waterType,
            positionJson = site.positionJson,
            countryCode = site.countryCode,
            mergedInto = site.mergedInto,
            deletedAt = site.deletedAt,
            payloadJson = site.payloadJson,
        )
    }

    fun diveCentre(id: String): DiveCentre? = queries.selectDiveCentreById(id).executeAsOneOrNull()?.toModel()

    fun diveCentreIncludingDeleted(id: String): DiveCentre? =
        queries.selectAnyDiveCentreById(id).executeAsOneOrNull()?.toModel()

    fun diveCentres(): List<DiveCentre> = queries.selectLiveDiveCentres().executeAsList().map(Dive_centre::toModel)

    fun allDiveCentres(): List<DiveCentre> = queries.selectAllDiveCentres().executeAsList().map(Dive_centre::toModel)

    fun liveDiveCentreCount(): Long = queries.selectLiveDiveCentreCount().executeAsOne()

    /** Hide a centre reported gone; the cache keeps a tombstone, never a hard delete. */
    fun markDiveCentreDeleted(id: String, deletedAt: String) {
        queries.markDiveCentreDeleted(deletedAt = deletedAt, id = id)
    }

    fun upsertDiveCentre(centre: DiveCentre) {
        queries.upsertDiveCentre(
            id = centre.id,
            version = centre.version,
            name = centre.name,
            displayName = centre.displayName,
            deletedAt = centre.deletedAt,
            payloadJson = centre.payloadJson,
        )
    }

    fun diver(id: String): Diver? = queries.selectDiverById(id).executeAsOneOrNull()?.toModel()

    fun diverIncludingDeleted(id: String): Diver? =
        queries.selectAnyDiverById(id).executeAsOneOrNull()?.toModel()

    fun divers(): List<Diver> = queries.selectLiveDivers().executeAsList().map(DiverRow::toModel)

    fun allDivers(): List<Diver> = queries.selectAllDivers().executeAsList().map(DiverRow::toModel)

    fun liveDiverCount(): Long = queries.selectLiveDiverCount().executeAsOne()

    /** Hide a Diver the feed reported gone: a tombstone, never a hard delete (ADR 0083 D1). */
    fun markDiverDeleted(id: String, deletedAt: String) {
        queries.markDiverDeleted(deletedAt = deletedAt, id = id)
    }

    fun upsertDiver(diver: Diver) {
        queries.upsertDiver(
            id = diver.id,
            name = diver.name,
            isOwn = diver.isOwn.toLong(),
            external = diver.external.toLong(),
            apneaCounts = diver.apneaCounts.toLong(),
            divesBefore = diver.divesBefore,
            mergedInto = diver.mergedInto,
            deletedAt = diver.deletedAt,
            payloadJson = diver.payloadJson,
        )
    }

    fun bodyWeights(diverId: String): List<BodyWeight> =
        queries.selectBodyWeights(diverId).executeAsList().map(Body_weight::toModel)

    fun allBodyWeights(): List<BodyWeight> = queries.selectAllBodyWeights().executeAsList().map(Body_weight::toModel)

    fun bodyWeightCount(): Long = queries.selectBodyWeightCount().executeAsOne()

    fun upsertBodyWeight(weight: BodyWeight) {
        queries.upsertBodyWeight(weight.diverId, weight.date, weight.kg)
    }

    fun equipmentItems(): List<EquipmentItemRow> =
        queries.selectAllEquipmentItems().executeAsList().map(Equipment_item::toModel)

    /** Replace the whole equipment snapshot in one transaction, so items deleted or moved on the server vanish. */
    fun replaceEquipment(items: List<EquipmentItemRow>) {
        queries.deleteAllEquipmentItems()
        items.forEach { item ->
            queries.upsertEquipmentItem(
                id = item.id,
                diverId = item.diverId,
                version = item.version,
                category = item.category,
                equipmentStatus = item.equipmentStatus,
                payloadJson = item.payloadJson,
            )
        }
    }

    fun checkpoint(entity: String, phase: String): SyncCheckpoint? =
        queries.selectCheckpoint(entity, phase).executeAsOneOrNull()?.toModel()

    fun checkpoints(): List<SyncCheckpoint> =
        queries.selectAllCheckpoints().executeAsList().map(Sync_checkpoint::toModel)

    fun doneCheckpointCount(phase: String, entity1: String, entity2: String, entity3: String, entity4: String): Long =
        queries.countDoneCheckpoints(phase, entity1, entity2, entity3, entity4).executeAsOne()

    fun saveCheckpoint(checkpoint: SyncCheckpoint) {
        queries.upsertCheckpoint(
            entity = checkpoint.entity,
            phase = checkpoint.phase,
            cursor = checkpoint.cursor,
            pageOffset = checkpoint.pageOffset,
            done = checkpoint.done.toLong(),
            updatedAt = checkpoint.updatedAt,
        )
    }

    /** The singleton state, or the schema version with no sync recorded when no sync has written it yet. */
    fun syncState(): SyncState = queries.selectSyncState().executeAsOneOrNull()?.toModel()
        ?: SyncState(schemaVersion = schemaVersion)

    /** The schema version is the store's, never the caller's: it is what [migrate] advances. */
    fun saveSyncState(state: SyncState) {
        queries.upsertSyncState(state.lastFullSyncAt, state.lastHintAt, schemaVersion, state.countsJson, state.feedCursor)
    }

    /** The last list page's per-filter counts, kept so the chips survive offline; null before the first list sync. */
    fun saveLogbookCounts(countsJson: String) {
        val state = syncState()
        saveSyncState(state.copy(countsJson = countsJson))
    }

    /** Every queued write, oldest first: the queue's FIFO order (ADR 0084 D4). */
    fun pendingWrites(): List<PendingWrite> = queries.selectPendingWrites().executeAsList().map(Pending_write::toModel)

    /** The queued writes in one state; replay takes [PendingWriteStatus.Pending], the UI also asks for the others. */
    fun pendingWrites(status: PendingWriteStatus): List<PendingWrite> =
        queries.selectPendingWritesWithStatus(status.wire).executeAsList().map(Pending_write::toModel)

    /** The queued entry by its id, whatever its kind and state: a scan result points back at its read. */
    fun pendingWrite(id: Long): PendingWrite? =
        queries.selectPendingWriteById(id).executeAsOneOrNull()?.toModel()

    /** The one patch for an entity, whatever its state: coalescing and parking both work on it. */
    fun pendingPatch(entityType: String, entityId: String): PendingWrite? =
        queries.selectPendingPatchFor(entityType, entityId).executeAsOneOrNull()?.toModel()

    fun pendingWriteCount(): Long = queries.countPendingWrites().executeAsOne()

    fun pendingWriteCount(status: PendingWriteStatus): Long =
        queries.countPendingWritesWithStatus(status.wire).executeAsOne()

    /** The queue's size for the session lifecycle's sign-out guard (ADR 0084 D8). */
    override suspend fun queuedWriteCount(): Long = pendingWriteCount()

    /** Insert an entry and return it with the store's enqueue order as its id. */
    fun addPendingWrite(write: PendingWrite): PendingWrite {
        queries.insertPendingWrite(
            kind = write.kind.wire,
            entityType = write.entityType,
            entityId = write.entityId,
            payloadJson = write.payloadJson,
            baseVersion = write.baseVersion,
            baseJson = write.baseJson,
            status = write.status.wire,
            enqueuedAt = write.enqueuedAt,
            lastError = write.lastError,
            conflictJson = write.conflictJson,
        )
        return write.copy(id = queries.selectLastInsertRowId().executeAsOne())
    }

    fun updatePendingWrite(write: PendingWrite) {
        queries.updatePendingWrite(
            payloadJson = write.payloadJson,
            baseVersion = write.baseVersion,
            baseJson = write.baseJson,
            status = write.status.wire,
            lastError = write.lastError,
            conflictJson = write.conflictJson,
            id = write.id,
        )
    }

    fun deletePendingWrite(id: Long) {
        queries.deletePendingWrite(id)
    }

    /** What replayed scans resolved to, newest first (T11). */
    fun scanResults(): List<ScanResult> = queries.selectScanResults().executeAsList().map(Scan_result::toModel)

    /** Record a resolved scan and keep the screen's list short: the queue is the data, this is its outcome. */
    fun addScanResult(result: ScanResult): ScanResult {
        queries.insertScanResult(
            at = result.at,
            status = result.status.wire,
            kind = result.kind,
            name = result.name,
            entityId = result.entityId,
            detailJson = result.detailJson,
            errorCode = result.errorCode,
            actionId = result.actionId,
        )
        val id = queries.selectLastInsertRowId().executeAsOne()
        queries.trimScanResults(SCAN_RESULT_KEEP)
        // A read's text lives only in its queued action (ADR 0043). Trimming its result would otherwise leave that
        // action awaiting a decision no screen can show any more, so it goes with the row.
        queries.deleteOrphanedAwaitingActions()
        return result.copy(id = id)
    }

    fun deleteScanResult(id: Long) {
        queries.deleteScanResult(id)
    }

    /**
     * One write transaction: a sync page and its checkpoint, or any other group that must not half-happen. A throw
     * inside the block rolls the whole block back.
     */
    fun <T> transaction(block: DiveStore.() -> T): T =
        database.transactionWithResult { this@DiveStore.block() }

    /**
     * Forget everything cached for a User: sign-in as someone else and sign-out must leave nothing of the previous
     * person (client contract §1). The schema version stays; the next sync starts from scratch.
     */
    fun wipe() {
        database.transaction {
            queries.deleteAllDives()
            queries.deleteAllRecordings()
            queries.deleteAllSeries()
            queries.deleteAllCylinders()
            queries.deleteAllDiveSites()
            queries.deleteAllDiveCentres()
            queries.deleteAllDivers()
            queries.deleteAllBodyWeights()
            queries.deleteAllEquipmentItems()
            queries.deleteAllCheckpoints()
            queries.deleteAllSyncState()
            queries.deleteAllPendingWrites()
            queries.deleteAllScanResults()
            queries.upsertSyncState(
                lastFullSyncAt = null,
                lastHintAt = null,
                schemaVersion = schemaVersion,
                countsJson = null,
                feedCursor = null,
            )
        }
    }

    override suspend fun forget() = wipe()

    /** The schema is the source of truth; a driver may have migrated it before this store opened. */
    private fun reconcileSchemaVersion() {
        val state = syncState()
        if (state.schemaVersion != schemaVersion) {
            queries.upsertSyncState(state.lastFullSyncAt, state.lastHintAt, schemaVersion, state.countsJson, state.feedCursor)
        }
    }

    companion object {
        /** The API's list page for the offline meta phase ([ADR 0017]); the store's default page mirrors it. */
        const val DEFAULT_PAGE_SIZE = 200L

        /** How many resolved scans the scanner screen's list keeps; older outcomes fall off. */
        const val SCAN_RESULT_KEEP = 20L

        val schemaVersion: Long get() = DiveHubDatabase.Schema.version

        /** Open an existing store. Creating or migrating the schema is the driver owner's job, as in `app/`. */
        fun open(driver: SqlDriver): DiveStore =
            DiveStore(DiveHubDatabase(driver)).also(DiveStore::reconcileSchemaVersion)

        fun create(driver: SqlDriver): DiveStore {
            DiveHubDatabase.Schema.create(driver)
            return open(driver)
        }

        fun migrate(driver: SqlDriver, oldVersion: Long, newVersion: Long = schemaVersion) {
            DiveHubDatabase.Schema.migrate(driver, oldVersion, newVersion)
            val store = DiveStore(DiveHubDatabase(driver))
            store.saveSyncState(store.syncState())
        }
    }
}

private fun Long.toBoolean(): Boolean = this != 0L

private fun Boolean.toLong(): Long = if (this) 1L else 0L

private fun DiveRow.toModel() = Dive(
    id = id,
    diverId = diverId,
    version = version,
    deletedAt = deletedAt,
    startsAt = startsAt,
    utcOffsetSeconds = utcOffsetSeconds,
    utcOffsetSource = utcOffsetSource,
    durationSeconds = durationSeconds,
    maxDepthM = maxDepthM,
    avgDepthM = avgDepthM,
    siteId = siteId,
    waterType = waterType,
    fromProvider = fromProvider,
    notes = notes,
    suitJson = suitJson,
    weightingFeedbackJson = weightingFeedbackJson,
    leadJson = leadJson,
    leadTotalKg = leadTotalKg,
    sacLitresPerMinute = sacLitresPerMinute,
    sacBarPerMinute = sacBarPerMinute,
    sacMissing = sacMissing,
    number = number,
    findingsCount = findingsCount,
    summaryJson = summaryJson,
    listJson = listJson,
    detailJson = detailJson,
)

private fun RecordingRow.toModel() = Recording(
    id = id,
    diveId = diveId,
    isPrimary = isPrimary.toBoolean(),
    deviceJson = deviceJson,
    startsAt = startsAt,
    durationSeconds = durationSeconds,
    maxDepthM = maxDepthM,
    parser = parser,
    partOf = partOf,
    deletedAt = deletedAt,
    summaryJson = summaryJson,
    channelsJson = channelsJson,
)

private fun Recording_series.toModel() = RecordingSeries(
    recordingId = recordingId,
    channel = channel,
    offsetsMsJson = offsetsMsJson,
    valuesJson = valuesJson,
    fetchedAt = fetchedAt,
)

private fun CylinderRow.toModel() = Cylinder(
    diveId = diveId,
    position = position,
    volumeL = volumeL,
    material = material,
    o2 = o2,
    he = he,
    startPressureBar = startPressureBar,
    endPressureBar = endPressureBar,
    fromPod = fromPod.toBoolean(),
    seriesJson = seriesJson,
)

private fun Dive_site.toModel() = DiveSite(
    id = id,
    version = version,
    name = name,
    waterType = waterType,
    positionJson = positionJson,
    countryCode = countryCode,
    mergedInto = mergedInto,
    deletedAt = deletedAt,
    payloadJson = payloadJson,
)

private fun Dive_centre.toModel() = DiveCentre(
    id = id,
    version = version,
    name = name,
    displayName = displayName,
    deletedAt = deletedAt,
    payloadJson = payloadJson,
)

private fun DiverRow.toModel() = Diver(
    id = id,
    name = name,
    isOwn = isOwn.toBoolean(),
    external = external_.toBoolean(),
    apneaCounts = apneaCounts.toBoolean(),
    divesBefore = divesBefore,
    mergedInto = mergedInto,
    deletedAt = deletedAt,
    payloadJson = payloadJson,
)

private fun Body_weight.toModel() = BodyWeight(diverId = diverId, date = date, kg = kg)

private fun Equipment_item.toModel() = EquipmentItemRow(
    id = id,
    diverId = diverId,
    version = version,
    category = category,
    equipmentStatus = equipmentStatus,
    payloadJson = payloadJson,
)

private fun Sync_checkpoint.toModel() = SyncCheckpoint(
    entity = entity,
    phase = phase,
    cursor = cursor,
    pageOffset = pageOffset,
    done = done.toBoolean(),
    updatedAt = updatedAt,
)

private fun Sync_state.toModel() = SyncState(
    lastFullSyncAt = lastFullSyncAt,
    lastHintAt = lastHintAt,
    schemaVersion = schemaVersion,
    countsJson = countsJson,
    feedCursor = feedCursor,
)

private fun Scan_result.toModel() = ScanResult(
    id = id,
    at = at,
    status = ScanStatus.fromWire(status),
    kind = kind,
    name = name,
    entityId = entityId,
    detailJson = detailJson,
    errorCode = errorCode,
    actionId = actionId,
)

private fun Pending_write.toModel() = PendingWrite(
    id = id,
    kind = PendingWriteKind.fromWire(kind),
    entityType = entityType,
    entityId = entityId,
    payloadJson = payloadJson,
    enqueuedAt = enqueuedAt,
    baseVersion = baseVersion,
    baseJson = baseJson,
    status = PendingWriteStatus.fromWire(status),
    lastError = lastError,
    conflictJson = conflictJson,
)

/** The sync checkpoint entity and phase names shared by the sync engine and the read models. */
internal object SyncCheckpointNames {
    const val PHASE_META = "meta"
    const val ENTITY_DIVE_SITES = "dive_sites"
    const val ENTITY_DIVE_CENTRES = "dive_centres"
    const val ENTITY_DIVES = "dives"
}
