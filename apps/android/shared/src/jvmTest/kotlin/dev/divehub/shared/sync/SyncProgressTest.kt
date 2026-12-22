package dev.divehub.shared.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.ApiClient
import dev.divehub.shared.store.BodyWeight
import dev.divehub.shared.store.Dive
import dev.divehub.shared.store.DiveSite
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.Diver
import dev.divehub.shared.store.SyncCheckpoint
import dev.divehub.shared.store.SyncState
import io.ktor.client.engine.mock.MockEngine
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncProgressTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val store: DiveStore = DiveStore.create(driver)

    @AfterTest
    fun close() = driver.close()

    private val engine = SyncEngine(
        api = ApiClient(
            engine = MockEngine { error("the progress test makes no request") },
            versionName = "0.1.0-dev",
            token = { "token" },
            onUnauthorized = {},
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
        ).apply { baseUrl = "https://dive.example" },
        store = store,
    )

    private fun dive(
        id: String,
        version: Long? = 1L,
        deletedAt: String? = null,
        detail: Boolean = version != null,
    ) = Dive(
        id = id,
        diverId = "diver-1",
        version = version,
        deletedAt = deletedAt,
        startsAt = "2026-11-01T10:00:00Z",
        detailJson = if (detail) """{"id":"$id"}""" else null,
    )

    private fun diver(id: String, deletedAt: String? = null) = Diver(
        id = id,
        name = id,
        isOwn = id == "diver-1",
        external = false,
        apneaCounts = false,
        divesBefore = 0,
        deletedAt = deletedAt,
    )

    private fun site(id: String, deletedAt: String? = null) = DiveSite(
        id = id,
        name = id,
        deletedAt = deletedAt,
    )

    private fun profileCheckpoint(diveId: String, done: Boolean) = SyncCheckpoint(
        entity = "profiles:$diveId",
        phase = "profiles",
        done = done,
        updatedAt = "2026-11-01T10:00:00Z",
    )

    private fun metaCheckpoints(done: Boolean = true) {
        listOf("divers", "body_weights", "dive_sites", "dives").forEach { entity ->
            store.saveCheckpoint(SyncCheckpoint(entity, "meta", done = done, updatedAt = "2026-11-01T10:00:00Z"))
        }
    }

    @Test
    fun `progress pins every field in a mixed store`() {
        store.saveSyncState(
            SyncState(
                lastFullSyncAt = "2026-11-01T10:00:00Z",
                lastHintAt = "2026-11-02T11:00:00Z",
                schemaVersion = store.syncState().schemaVersion,
            ),
        )
        metaCheckpoints()
        store.upsertDiver(diver("diver-1"))
        store.upsertDiver(diver("diver-2"))
        store.upsertDiver(diver("diver-3", deletedAt = "2026-11-03T10:00:00Z"))
        store.upsertBodyWeight(BodyWeight("diver-1", "2026-10-01", 75.5))
        store.upsertBodyWeight(BodyWeight("diver-1", "2026-10-15", 76.0))
        store.upsertBodyWeight(BodyWeight("diver-2", "2026-10-20", 80.0))
        store.upsertDiveSite(site("site-1"))
        store.upsertDiveSite(site("site-2"))
        store.upsertDiveSite(site("site-3", deletedAt = "2026-11-03T10:00:00Z"))
        store.upsertDive(dive("dive-done"))
        store.upsertDive(dive("dive-pending"))
        store.upsertDive(dive("dive-noprofile"))
        store.upsertDive(dive("dive-nodetail", version = null))
        store.upsertDive(dive("dive-tombstone", deletedAt = "2026-11-03T10:00:00Z", version = 4L, detail = false))
        store.saveCheckpoint(profileCheckpoint("dive-done", done = true))
        store.saveCheckpoint(profileCheckpoint("dive-pending", done = false))

        assertEquals(
            SyncProgress(
                lastFullSyncAt = "2026-11-01T10:00:00Z",
                lastHintAt = "2026-11-02T11:00:00Z",
                metaDone = true,
                detailsDone = false,
                profilesDone = false,
                storedDivers = 2L,
                storedBodyWeights = 3L,
                storedDiveSites = 2L,
                storedDives = 4L,
                detailedDives = 3L,
                divesAwaitingProfiles = 3L,
                syncing = false,
            ),
            engine.progress(),
        )
    }

    @Test
    fun `progress reports empty defaults on a fresh store`() {
        assertEquals(SyncProgress.EMPTY.copy(detailsDone = true, profilesDone = true), engine.progress())
    }

    @Test
    fun `progress reports meta only once all four meta checkpoints are done`() {
        store.saveCheckpoint(SyncCheckpoint("divers", "meta", done = true, updatedAt = "2026-11-01T10:00:00Z"))
        store.saveCheckpoint(SyncCheckpoint("body_weights", "meta", done = true, updatedAt = "2026-11-01T10:00:00Z"))
        store.saveCheckpoint(SyncCheckpoint("dive_sites", "meta", done = true, updatedAt = "2026-11-01T10:00:00Z"))
        store.saveCheckpoint(SyncCheckpoint("dives", "meta", done = false, updatedAt = "2026-11-01T10:00:00Z"))

        assertEquals(false, engine.progress().metaDone)

        store.saveCheckpoint(SyncCheckpoint("dives", "meta", done = true, updatedAt = "2026-11-01T10:00:00Z"))

        assertEquals(true, engine.progress().metaDone)
    }

    @Test
    fun `progress reports details and profiles done when every active Dive has both`() {
        store.upsertDive(dive("dive-done"))
        store.upsertDive(dive("dive-tombstone", deletedAt = "2026-11-03T10:00:00Z", version = null))
        store.saveCheckpoint(profileCheckpoint("dive-done", done = true))

        val progress = engine.progress()

        assertEquals(true, progress.detailsDone)
        assertEquals(true, progress.profilesDone)
        assertEquals(1L, progress.storedDives)
        assertEquals(1L, progress.detailedDives)
        assertEquals(0L, progress.divesAwaitingProfiles)
    }
}
