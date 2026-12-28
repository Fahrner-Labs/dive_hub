package dev.divehub.shared.diagnostics

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.ApiClient
import dev.divehub.shared.store.db.DiveHubDatabase
import io.ktor.client.engine.mock.MockEngine
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** FAH-1012: navigation trail entries live in their own small ring and always reach the export. */
class DiagnosticsTrailTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = false }
    private val buffer = DiveHubDatabase.Schema.create(driver).let { DiagnosticsBuffer(DiveHubDatabase(driver)) }
    private var tick = 0
    private val diagnostics: Diagnostics = Diagnostics(
        buffer,
        ApiClient(
            engine = MockEngine { error("no request expected") },
            versionName = "1",
            token = { "t" },
            onUnauthorized = {},
            json = json,
        ),
        versionName = "1",
        json = json,
        clock = { Instant.fromEpochSeconds(1_800_000_000L + tick++) },
    )

    @AfterTest
    fun close() = driver.close()

    private fun codes() = diagnostics.exportNdjson().trimEnd('\n').lines().filter { it.isNotBlank() }
        .map { Json.parseToJsonElement(it).jsonObject["code"]!!.jsonPrimitive.content }

    @Test
    fun `200 trail entries do not evict an error entry from the shared ring`() {
        diagnostics.capture(DiagnosticLevel.ERROR, code = "boom")
        repeat(200) { diagnostics.recordTrail("nav.bar_tap", "tap $it") }

        assertEquals(1, diagnostics.count())
        assertEquals("boom", diagnostics.preview(1).single().code)
        assertEquals(1, codes().count { it == "boom" })
    }

    @Test
    fun `the trail keeps the last 20 entries and the export contains them oldest first`() {
        repeat(30) { diagnostics.recordTrail("nav.bar_tap", "tap $it") }

        val lines = diagnostics.exportNdjson().trimEnd('\n').lines().map { Json.parseToJsonElement(it).jsonObject }
        assertEquals(20, lines.size)
        assertEquals("tap 10", lines.first()["message"]!!.jsonPrimitive.content)
        assertEquals("tap 29", lines.last()["message"]!!.jsonPrimitive.content)
    }

    @Test
    fun `once-per-process trail entry is written a single time`() {
        diagnostics.recordTrail("nav.start", "Home", oncePerProcess = true)
        diagnostics.recordTrail("nav.start", "Home", oncePerProcess = true)

        assertEquals(listOf("nav.start"), codes())
    }

    @Test
    fun `export merges trail and shared entries by time`() {
        diagnostics.recordTrail("nav.start", "Home")
        diagnostics.capture(DiagnosticLevel.ERROR, code = "boom")
        diagnostics.recordTrail("nav.bar_tap", "tap")

        assertEquals(listOf("nav.start", "boom", "nav.bar_tap"), codes())
        assertTrue(diagnostics.count() == 1)
    }

    @Test
    fun `export orders sub-second timestamps by time, not by text`() {
        buffer.capture(DiagnosticEntry("2026-11-20T12:00:00.500Z", DiagnosticLevel.ERROR, code = "half"))
        buffer.capture(DiagnosticEntry("2026-11-20T12:00:00Z", DiagnosticLevel.ERROR, code = "whole"))

        assertEquals(listOf("whole", "half"), codes())
    }
}
