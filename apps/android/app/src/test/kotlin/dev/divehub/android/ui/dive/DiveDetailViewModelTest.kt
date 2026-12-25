package dev.divehub.android.ui.dive

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.ApiClient
import dev.divehub.shared.dive.DiveRepository
import dev.divehub.shared.logbook.StoreLogbook
import dev.divehub.shared.store.Dive
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.Recording
import dev.divehub.shared.store.RecordingSeries
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.coroutines.CoroutineContext

/** A sync running while the Dive page is open must update it in place, never put the loading state back (FAH-333). */
@OptIn(ExperimentalCoroutinesApi::class)
class DiveDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `sync writes reread the open dive without blanking the page`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(notes = "First"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("dive-1")
            advanceUntilIdle()
            assertEquals("First", viewModel.state.value.dive?.notes)
            assertFalse(viewModel.state.value.loading)
            val opened = states.size

            store.upsertDive(dive(notes = "Second"))
            for (value in 1L..5L) {
                revision.value = value
                advanceTimeBy(100)
            }
            advanceUntilIdle()

            assertEquals("Second", viewModel.state.value.dive?.notes)
            val followed = states.drop(opened)
            assertTrue(followed.isNotEmpty())
            assertTrue(followed.none { it.loading })
            assertTrue(followed.none { it.dive == null })
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a neighbour step publishes the neighbour from memory before its store read`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "d1", notes = "Newest", startsAt = "2026-11-01T12:00:00.000Z"))
            store.upsertDive(dive(id = "d2", notes = "Middle", startsAt = "2026-11-01T11:00:00.000Z"))
            store.upsertDive(dive(id = "d3", notes = "Oldest", startsAt = "2026-11-01T10:00:00.000Z"))
            store.upsertRecording(recording(id = "rec-d2", diveId = "d2"))
            store.upsertSeries(series(recordingId = "rec-d2"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val gate = GatedDispatcher(dispatcher)
            val viewModel = viewModel(StoreLogbook(store), revision, ioDispatcher = gate)
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("d1")
            advanceUntilIdle()
            assertEquals("d2", viewModel.state.value.nextDive?.dive?.id)
            val held = viewModel.state.value.nextDive!!
            val opened = states.size

            gate.hold()
            viewModel.openNeighbour("d2")
            runCurrent()

            // Published at once from the page the swipe dragged in, without waiting for the store.
            assertEquals("d2", viewModel.state.value.diveId)
            assertEquals("d2", viewModel.state.value.dive?.id)
            assertEquals("Middle", viewModel.state.value.dive?.notes)
            assertSame(held.profile.samples, viewModel.state.value.samples)
            assertEquals("d1", viewModel.state.value.previousDive?.dive?.id)
            assertNull(viewModel.state.value.nextDive)
            val published = states.drop(opened)
            assertTrue(published.isNotEmpty())
            assertTrue(published.none { it.loading })
            assertTrue(published.none { it.dive?.id == "d2" && it.nextDive?.dive?.id == "d2" })
            assertTrue(published.filter { it.dive?.id == "d2" }.all { it.previousDive?.dive?.id == "d1" && it.nextDive == null })

            gate.disarm()
            gate.release()
            advanceUntilIdle()
            assertEquals("d3", viewModel.state.value.nextDive?.dive?.id)
            assertEquals("d1", viewModel.state.value.previousDive?.dive?.id)
            assertEquals("Oldest", viewModel.state.value.nextDive?.dive?.notes)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a store write during the memory gap drops the optimistic neighbours and lands on the list's`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "d1", notes = "Newest", startsAt = "2026-11-01T12:00:00.000Z"))
            store.upsertDive(dive(id = "d2", notes = "Middle", startsAt = "2026-11-01T11:00:00.000Z"))
            store.upsertDive(dive(id = "d3", notes = "Oldest", startsAt = "2026-11-01T10:00:00.000Z"))
            store.upsertRecording(recording(id = "rec-d2", diveId = "d2"))
            store.upsertSeries(series(recordingId = "rec-d2"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val gate = GatedDispatcher(dispatcher)
            val viewModel = viewModel(StoreLogbook(store), revision, ioDispatcher = gate)
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("d1")
            advanceUntilIdle()
            assertEquals("d2", viewModel.state.value.nextDive?.dive?.id)

            gate.hold()
            viewModel.openNeighbour("d2")
            runCurrent()
            assertEquals("d2", viewModel.state.value.dive?.id)
            assertEquals("d1", viewModel.state.value.previousDive?.dive?.id)
            assertNull(viewModel.state.value.nextDive)
            assertTrue(viewModel.state.value.neighboursPending)

            // A sync lands during the gap: a newly stored Dive now sits between d1 and d2, so d1 is no longer d2's
            // previous in the list. The optimistic page must not be shown or opened as d2's neighbour (ADR 0042).
            store.upsertDive(dive(id = "dx", notes = "Inserted", startsAt = "2026-11-01T11:30:00.000Z"))
            val written = states.size
            revision.value = 1
            advanceTimeBy(300)
            runCurrent()

            assertEquals("d2", viewModel.state.value.dive?.id)
            assertNull(viewModel.state.value.previousDive)
            assertNull(viewModel.state.value.nextDive)
            assertNull(viewModel.state.value.neighbours)
            assertTrue(viewModel.state.value.neighboursPending)
            assertTrue(states.drop(written).none { it.previousDive?.dive?.id == "d1" || it.nextDive?.dive?.id == "d2" })

            gate.disarm()
            gate.release()
            advanceUntilIdle()

            assertEquals("dx", viewModel.state.value.previousDive?.dive?.id)
            assertEquals("d3", viewModel.state.value.nextDive?.dive?.id)
            assertEquals("dx", viewModel.state.value.neighbours?.previous?.id)
            assertEquals("d3", viewModel.state.value.neighbours?.next?.id)
            assertEquals(3, viewModel.state.value.neighbours?.position)
            assertEquals(4, viewModel.state.value.neighbours?.total)
            assertFalse(viewModel.state.value.neighboursPending)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a store write during the gap makes the list's next Dive the new current's next`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "d1", notes = "Newest", startsAt = "2026-11-01T12:00:00.000Z"))
            store.upsertDive(dive(id = "d2", notes = "Middle", startsAt = "2026-11-01T11:00:00.000Z"))
            store.upsertDive(dive(id = "d3", notes = "Oldest", startsAt = "2026-11-01T10:00:00.000Z"))
            store.upsertRecording(recording(id = "rec-d2", diveId = "d2"))
            store.upsertSeries(series(recordingId = "rec-d2"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val gate = GatedDispatcher(dispatcher)
            val viewModel = viewModel(StoreLogbook(store), revision, ioDispatcher = gate)
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("d1")
            advanceUntilIdle()
            assertEquals("d2", viewModel.state.value.nextDive?.dive?.id)

            gate.hold()
            viewModel.openNeighbour("d2")
            runCurrent()
            assertEquals("d2", viewModel.state.value.dive?.id)
            assertNull(viewModel.state.value.nextDive)

            // A sync lands during the gap with a Dive between d2 and d3: d2's next in the list is now dx, not d3.
            store.upsertDive(dive(id = "dx", notes = "Inserted", startsAt = "2026-11-01T10:30:00.000Z"))
            val written = states.size
            revision.value = 1
            advanceTimeBy(300)
            runCurrent()
            assertNull(viewModel.state.value.nextDive)

            gate.disarm()
            gate.release()
            advanceUntilIdle()

            assertEquals("dx", viewModel.state.value.nextDive?.dive?.id)
            assertEquals("dx", viewModel.state.value.neighbours?.next?.id)
            assertEquals("d1", viewModel.state.value.previousDive?.dive?.id)
            assertTrue(states.drop(written).none { it.dive?.id == "d2" && it.nextDive?.dive?.id == "d3" })
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a neighbour step never blanks the page and reads the adjacent pages ahead`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(notes = "First"))
            store.upsertDive(dive(id = "dive-2", notes = "Second"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("dive-1")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.previousDive?.dive?.id == "dive-2")
            assertEquals("First", viewModel.state.value.dive?.notes)
            assertEquals("2026-11-01T12:00:00.000Z", viewModel.state.value.previousDive?.syncedAt)
            val opened = states.size

            viewModel.openNeighbour("dive-2")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.nextDive?.dive?.id == "dive-1")

            assertEquals("dive-2", viewModel.state.value.diveId)
            assertEquals("Second", viewModel.state.value.dive?.notes)
            val followed = states.drop(opened)
            assertTrue(followed.isNotEmpty())
            assertTrue(followed.none { it.loading })
            assertTrue(followed.none { it.dive == null })
            // The new Dive never goes out with the previous list's neighbours: they swap together.
            val swapped = followed.filter { it.dive?.id == "dive-2" }
            assertTrue(swapped.isNotEmpty())
            assertTrue(swapped.all { it.previousDive == null && it.nextDive?.dive?.id == "dive-1" })
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `adjacent pages carry each neighbour's stored profile and its pending state`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "dive-3", notes = "Previous"))
            store.upsertDive(dive(id = "dive-2", notes = "Current"))
            store.upsertDive(dive(id = "dive-1", notes = "Next"))
            store.upsertRecording(recording(id = "rec-3", diveId = "dive-3"))
            store.upsertSeries(series(recordingId = "rec-3"))
            store.upsertRecording(recording(id = "rec-1", diveId = "dive-1"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val viewModel = viewModel(StoreLogbook(store), MutableStateFlow(0L))

            viewModel.open("dive-2")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.dive?.id == "dive-3" &&
                    viewModel.state.value.nextDive?.dive?.id == "dive-1",
            )

            val previous = viewModel.state.value.previousDive?.profile
            assertNotNull(previous?.samples)
            assertFalse(previous?.samplesPending ?: true)
            assertNull(previous?.samplesError)
            val next = viewModel.state.value.nextDive?.profile
            assertNull(next?.samples)
            assertTrue(next?.samplesPending ?: false)
            assertNull(next?.samplesError)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `opening a neighbour reuses the profile read for its page and swaps without a pending frame`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "dive-2", notes = "Previous"))
            store.upsertDive(dive(id = "dive-1", notes = "Current"))
            store.upsertRecording(recording(id = "rec-2", diveId = "dive-2"))
            store.upsertSeries(series(recordingId = "rec-2"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val viewModel = viewModel(StoreLogbook(store), MutableStateFlow(0L))
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("dive-1")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.dive?.id == "dive-2" &&
                    viewModel.state.value.previousDive?.profile?.samples != null,
            )
            val held = viewModel.state.value.previousDive!!.profile
            val opened = states.size

            viewModel.openNeighbour("dive-2")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.dive?.id == "dive-2" &&
                    viewModel.state.value.nextDive?.dive?.id == "dive-1",
            )

            // The open reuses the samples already read for the swipe page; it never decodes them a second time.
            assertSame(held.samples, viewModel.state.value.samples)
            // The middle page swaps with its profile in one step: it is never drawn with a pending or empty slot.
            val shown = states.drop(opened).filter { it.dive?.id == "dive-2" }
            assertTrue(shown.isNotEmpty())
            assertTrue(shown.all { it.samples != null && !it.samplesPending && it.samplesError == null })
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a pending neighbour page is read again when opened after its profile was stored`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "dive-2", notes = "Previous"))
            store.upsertDive(dive(id = "dive-1", notes = "Current"))
            store.upsertRecording(recording(id = "rec-2", diveId = "dive-2"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val viewModel = viewModel(StoreLogbook(store), MutableStateFlow(0L))

            viewModel.open("dive-1")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.dive?.id == "dive-2" &&
                    viewModel.state.value.previousDive?.profile?.samplesPending == true,
            )

            // The profile lands in the store before the swipe page is refreshed; opening it must read the samples.
            store.upsertSeries(series(recordingId = "rec-2"))
            viewModel.openNeighbour("dive-2")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.dive?.id == "dive-2" && viewModel.state.value.samples != null)

            assertFalse(viewModel.state.value.samplesPending)
            assertNull(viewModel.state.value.samplesError)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a store-write reread with unchanged series reuses the decoded neighbour profiles`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "dive-3", notes = "Previous"))
            store.upsertDive(dive(id = "dive-2", notes = "Current"))
            store.upsertDive(dive(id = "dive-1", notes = "Next"))
            for ((rec, diveId) in listOf("rec-3" to "dive-3", "rec-2" to "dive-2", "rec-1" to "dive-1")) {
                store.upsertRecording(recording(id = rec, diveId = diveId))
                store.upsertSeries(series(recordingId = rec))
            }
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)

            viewModel.open("dive-2")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.dive?.id == "dive-3" &&
                    viewModel.state.value.previousDive?.profile?.samples != null &&
                    viewModel.state.value.nextDive?.dive?.id == "dive-1" &&
                    viewModel.state.value.nextDive?.profile?.samples != null &&
                    viewModel.state.value.samples != null,
            )
            val previous = viewModel.state.value.previousDive?.profile?.samples
            val next = viewModel.state.value.nextDive?.profile?.samples

            // A profile phase refetch rewrites unchanged rows with a newer fetchedAt; that alone must not decode again.
            for (rec in listOf("rec-2", "rec-3", "rec-1")) {
                store.upsertSeries(series(recordingId = rec).copy(fetchedAt = "2026-11-02T12:00:00.000Z"))
            }
            store.upsertDive(dive(id = "dive-3", notes = "Previous updated"))
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.previousDive?.dive?.notes == "Previous updated")

            assertSame(previous, viewModel.state.value.previousDive?.profile?.samples)
            assertSame(next, viewModel.state.value.nextDive?.profile?.samples)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a store-write reread decodes changed profiles again`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "dive-3", notes = "Previous"))
            store.upsertDive(dive(id = "dive-2", notes = "Current"))
            store.upsertDive(dive(id = "dive-1", notes = "Next"))
            store.upsertRecording(recording(id = "rec-3", diveId = "dive-3"))
            store.upsertRecording(recording(id = "rec-2", diveId = "dive-2"))
            store.upsertRecording(recording(id = "rec-1", diveId = "dive-1"))
            store.upsertSeries(series(recordingId = "rec-3"))
            store.upsertSeries(series(recordingId = "rec-2"))
            store.upsertSeries(series(recordingId = "rec-1"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)

            viewModel.open("dive-2")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.dive?.id == "dive-3" &&
                    viewModel.state.value.previousDive?.profile?.samples != null &&
                    viewModel.state.value.samples != null,
            )
            val initialCurrent = viewModel.state.value.samples
            val initialPrevious = viewModel.state.value.previousDive?.profile?.samples
            assertNotNull(initialCurrent)
            assertNotNull(initialPrevious)

            store.upsertSeries(series(recordingId = "rec-3").copy(valuesJson = "[3.0,4.0]"))
            store.upsertSeries(series(recordingId = "rec-2").copy(valuesJson = "[5.0,6.0]"))
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.profile?.samples?.series?.firstOrNull()
                    ?.values?.firstOrNull() == 3.0 &&
                    viewModel.state.value.samples?.series?.firstOrNull()?.values?.firstOrNull() == 5.0,
            )

            val updatedCurrent = viewModel.state.value.samples
            val updatedPrevious = viewModel.state.value.previousDive?.profile?.samples
            assertNotNull(updatedCurrent)
            assertNotNull(updatedPrevious)
            assertNotSame(initialCurrent, updatedCurrent)
            assertNotSame(initialPrevious, updatedPrevious)
            assertEquals(5.0, updatedCurrent!!.series.first().values.first(), 0.0)
            assertEquals(3.0, updatedPrevious!!.series.first().values.first(), 0.0)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a pending neighbour profile that arrives is shown on a store-write reread`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(id = "dive-3", notes = "Previous"))
            store.upsertDive(dive(id = "dive-2", notes = "Current"))
            store.upsertDive(dive(id = "dive-1", notes = "Next"))
            store.upsertRecording(recording(id = "rec-3", diveId = "dive-3"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)

            viewModel.open("dive-2")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.previousDive?.dive?.id == "dive-3" &&
                    viewModel.state.value.previousDive?.profile?.samplesPending == true,
            )

            store.upsertSeries(series(recordingId = "rec-3"))
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.previousDive?.profile?.samples != null)

            val profile = viewModel.state.value.previousDive?.profile
            assertFalse(profile?.samplesPending ?: true)
            assertNull(profile?.samplesError)
            val samples = profile?.samples
            assertNotNull(samples)
            assertEquals(1.0, samples!!.series.first().values.first(), 0.0)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `the profile cache holds at most the open dive and its two neighbours`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            for (id in listOf("dive-4", "dive-3", "dive-2", "dive-1")) {
                store.upsertDive(dive(id = id, notes = id))
            }
            for ((rec, diveId) in listOf(
                "rec-4" to "dive-4",
                "rec-3" to "dive-3",
                "rec-2" to "dive-2",
                "rec-1" to "dive-1",
            )) {
                store.upsertRecording(recording(id = rec, diveId = diveId))
                store.upsertSeries(series(recordingId = rec))
            }
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val viewModel = viewModel(StoreLogbook(store), MutableStateFlow(0L))

            viewModel.open("dive-4")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.nextDive?.dive?.id == "dive-3" && viewModel.state.value.nextDive?.profile?.samples != null)
            val firstDive4 = viewModel.state.value.samples
            val firstDive3 = viewModel.state.value.nextDive?.profile?.samples

            viewModel.openNeighbour("dive-3")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.dive?.id == "dive-3" &&
                    viewModel.state.value.previousDive?.profile?.samples != null &&
                    viewModel.state.value.nextDive?.profile?.samples != null,
            )
            assertSame(firstDive3, viewModel.state.value.samples)

            viewModel.openNeighbour("dive-2")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.dive?.id == "dive-2" &&
                    viewModel.state.value.previousDive?.dive?.id == "dive-3" &&
                    viewModel.state.value.nextDive?.dive?.id == "dive-1" &&
                    viewModel.state.value.previousDive?.profile?.samples != null &&
                    viewModel.state.value.nextDive?.profile?.samples != null,
            )
            val dive2 = viewModel.state.value.samples

            viewModel.openNeighbour("dive-3")
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.dive?.id == "dive-3" &&
                    viewModel.state.value.previousDive?.dive?.id == "dive-4" &&
                    viewModel.state.value.nextDive?.dive?.id == "dive-2" &&
                    viewModel.state.value.previousDive?.profile?.samples != null &&
                    viewModel.state.value.nextDive?.profile?.samples != null,
            )
            assertSame(firstDive3, viewModel.state.value.samples)
            assertNotSame(firstDive4, viewModel.state.value.previousDive?.profile?.samples)
            assertSame(dive2, viewModel.state.value.nextDive?.profile?.samples)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a deleted dive keeps its notice through later sync writes`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(notes = "First"))
            store.saveSyncState(store.syncState().copy(lastFullSyncAt = "2026-11-01T12:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)
            val states = mutableListOf<DiveDetailUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.open("dive-1")
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.dive)

            store.markDiveDeleted("dive-1", "2026-11-02T10:00:00.000Z")
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertEquals("not_found", viewModel.state.value.error)
            assertNull(viewModel.state.value.dive)

            val before = states.size
            revision.value = 2
            advanceTimeBy(300)
            advanceUntilIdle()

            assertEquals("not_found", viewModel.state.value.error)
            assertNull(viewModel.state.value.dive)
            assertTrue(states.none { it.dive == null && it.error == null && !it.loading && !it.offline })
            assertTrue(states.size >= before)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `recordings gone clears the profile state`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(notes = "First"))
            store.upsertRecording(recording())
            store.upsertSeries(series())
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision)

            viewModel.open("dive-1")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.samples != null)

            store.deleteRecording("rec-1")
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.samples == null)

            assertFalse(viewModel.state.value.samplesPending)
            assertNull(viewModel.state.value.samplesError)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `an older read cannot overwrite a newly opened dive`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive(notes = "one"))
            store.upsertDive(dive(id = "dive-2", notes = "two"))
            val gate = GatedDispatcher(dispatcher)
            val viewModel = viewModel(StoreLogbook(store), MutableStateFlow(0L), ioDispatcher = gate)

            gate.hold()
            viewModel.open("dive-1")
            runCurrent()
            gate.disarm()

            viewModel.open("dive-2")
            advanceUntilIdle()
            assertEquals("dive-2", viewModel.state.value.diveId)
            assertEquals("two", viewModel.state.value.dive?.notes)

            gate.release()
            advanceUntilIdle()

            assertEquals("dive-2", viewModel.state.value.diveId)
            assertEquals("two", viewModel.state.value.dive?.notes)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    private fun viewModel(
        store: StoreLogbook,
        revision: MutableStateFlow<Long>,
        ioDispatcher: CoroutineDispatcher = dispatcher,
    ) = DiveDetailViewModel(
        store = store,
        api = DiveRepository(api()),
        revision = revision,
        offlineState = MutableStateFlow(false),
        connectedState = MutableStateFlow(false),
        refreshDive = {},
        ioDispatcher = ioDispatcher,
    )

    /** Holds the first store read's dispatch until [release], while later reads run straight through. */
    private class GatedDispatcher(private val delegate: CoroutineDispatcher) : CoroutineDispatcher() {
        private var holding = false
        private val held = mutableListOf<Pair<CoroutineContext, Runnable>>()

        fun hold() {
            holding = true
        }

        fun disarm() {
            holding = false
        }

        fun release() {
            val pending = held.toList()
            held.clear()
            pending.forEach { (context, block) -> delegate.dispatch(context, block) }
        }

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            if (holding) held += context to block else delegate.dispatch(context, block)
        }
    }

    private fun api(): ApiClient {
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = this@DiveDetailViewModelTest.dispatcher
                addHandler { request ->
                    when (request.url.encodedPath) {
                        "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                        else -> respond("{}", HttpStatusCode.OK, headers)
                    }
                }
            },
        )
        return ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
            it.baseUrl = "http://test"
        }
    }

    private fun dive(
        id: String = "dive-1",
        notes: String,
        startsAt: String = "2026-11-01T10:00:00.000Z",
    ) = Dive(
        id = id,
        diverId = "diver-1",
        version = 1,
        startsAt = startsAt,
        durationSeconds = 3_000,
        maxDepthM = 20.0,
        utcOffsetSeconds = 3_600,
        utcOffsetSource = "device",
        notes = notes,
    )

    private fun recording(id: String = "rec-1", diveId: String = "dive-1") = Recording(
        id = id,
        diveId = diveId,
        isPrimary = true,
        startsAt = "2026-11-01T10:00:00.000Z",
        durationSeconds = 3_000,
        maxDepthM = 20.0,
        parser = "test",
    )

    private fun series(recordingId: String = "rec-1") = RecordingSeries(
        recordingId = recordingId,
        channel = "depth",
        offsetsMsJson = "[0,1000]",
        valuesJson = "[1.0,2.0]",
        fetchedAt = "2026-11-01T12:00:00.000Z",
    )
}
