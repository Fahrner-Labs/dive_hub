package dev.divehub.android.ui.logbook

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewCounts
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.shared.ApiClient
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.LogbookRepository
import dev.divehub.shared.logbook.StoreLogbook
import dev.divehub.shared.store.Dive
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.Recording
import dev.divehub.shared.store.SyncCheckpoint
import dev.divehub.shared.store.SyncState
import dev.divehub.shared.sync.SyncProgress
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.CoroutineContext

/** The logbook's state holder: the restored page, and a sync's writes never take the screen over (FAH-316, FAH-333). */
@OptIn(ExperimentalCoroutinesApi::class)
class LogbookViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        Class.forName("org.sqlite.JDBC")
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a filter reads every matching stored row in one list`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            repeat(30) { index ->
                store.upsertDive(dive("dive-$index", "2026-11-%02dT10:00:00.000Z".format(index + 1)))
            }
            val viewModel = viewModel(StoreLogbook(store))

            viewModel.start("diver-1")
            advanceUntilIdle()

            assertEquals(30, viewModel.state.value.data?.total)
            assertEquals(30, viewModel.state.value.data?.dives?.size)
            assertFalse(viewModel.state.value.paged)

            viewModel.toggle(LogbookFilter.NO_RECORDING)
            advanceUntilIdle()

            // Every stored row matches, not just the first server-era page of 25.
            assertEquals(30, viewModel.state.value.data?.dives?.size)
            assertFalse(viewModel.state.value.paged)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `starting for home drops a filter left from an earlier logbook visit`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z").copy(findingsCount = 1))
            store.upsertDive(dive("dive-2", "2026-11-02T10:00:00.000Z"))
            val viewModel = viewModel(StoreLogbook(store))
            viewModel.start("diver-1")
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.data?.total)

            viewModel.toggle(LogbookFilter.WITH_FINDINGS)
            advanceUntilIdle()
            assertEquals(setOf(LogbookFilter.WITH_FINDINGS), viewModel.state.value.filters)
            assertEquals(1, viewModel.state.value.data?.total)

            viewModel.startForHome("diver-1")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.filters.isEmpty())
            assertEquals(2, viewModel.state.value.data?.total)
            assertEquals(2, viewModel.state.value.data?.dives?.size)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a server-answered filter appends the next page`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val queries = mutableListOf<String?>()
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val engine = mockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                    "/api/dives" -> {
                        queries += request.url.encodedQuery
                        val offset = request.url.parameters["offset"]?.toInt() ?: 0
                        respond(pageJson(offset, total = 60), HttpStatusCode.OK, headers)
                    }
                    else -> respond("{}", HttpStatusCode.OK, headers)
                }
            }
            val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
                it.baseUrl = "http://test"
            }
            val viewModel = viewModel(StoreLogbook(store), api = api)
            viewModel.start("diver-1")
            advanceUntilIdle()
            assertFalse(viewModel.state.value.paged)

            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 25)

            assertTrue(viewModel.state.value.paged)
            assertTrue(viewModel.state.value.hasMore)
            assertFalse(viewModel.state.value.loadingPage)
            assertFalse(viewModel.state.value.pageError)
            assertTrue(queries.last().orEmpty().contains("offset=0"))

            viewModel.loadMore()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 50)

            assertTrue(queries.last().orEmpty().contains("offset=25"))
            val data = viewModel.state.value.data!!
            assertEquals(listOf("page-0", "page-49"), listOf(data.dives.first().id, data.dives.last().id))
            assertEquals(60, data.total)
            assertTrue(viewModel.state.value.hasMore)

            viewModel.loadMore()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 60)
            assertTrue(queries.last().orEmpty().contains("offset=50"))
            assertFalse(viewModel.state.value.hasMore)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a page that repeats a dive after a shift shows it once and keeps the server total`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val queries = mutableListOf<String?>()
            var shifted = false
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val engine = mockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                    "/api/dives" -> {
                        queries += request.url.encodedQuery
                        val offset = request.url.parameters["offset"]?.toInt() ?: 0
                        val ids = if (!shifted) {
                            shifted = true
                            (0 until 25).map { "page-$it" }
                        } else {
                            (listOf("new") + (0 until 60).map { "page-$it" }).drop(offset).take(25)
                        }
                        respond(pageJson(ids, total = 61), HttpStatusCode.OK, headers)
                    }
                    else -> respond("{}", HttpStatusCode.OK, headers)
                }
            }
            val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
                it.baseUrl = "http://test"
            }
            val viewModel = viewModel(StoreLogbook(store), api = api)
            viewModel.start("diver-1")
            advanceUntilIdle()
            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 25)

            viewModel.loadMore()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 49)

            val shiftedData = viewModel.state.value.data!!
            assertEquals(49, shiftedData.dives.size)
            assertEquals(1, shiftedData.dives.count { it.id == "page-24" })
            assertEquals(listOf("page-0", "page-48"), listOf(shiftedData.dives.first().id, shiftedData.dives.last().id))
            assertEquals(61, shiftedData.total)
            assertTrue(viewModel.state.value.hasMore)
            assertTrue(queries.last().orEmpty().contains("offset=25"))

            viewModel.loadMore()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.hasMore)

            val last = viewModel.state.value.data!!
            assertTrue(queries.last().orEmpty().contains("offset=50"))
            assertEquals(60, last.dives.size)
            assertEquals(60, last.dives.map { it.id }.distinct().size)
            assertEquals(61, last.total)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a follow read keeps the appended pages`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val queries = mutableListOf<String?>()
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val engine = mockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                    "/api/dives" -> {
                        queries += request.url.encodedQuery
                        val offset = request.url.parameters["offset"]?.toInt() ?: 0
                        val prefix = if (revision.value > 0) "follow" else "page"
                        respond(pageJson(offset, total = 60, prefix = prefix), HttpStatusCode.OK, headers)
                    }
                    else -> respond("{}", HttpStatusCode.OK, headers)
                }
            }
            val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
                it.baseUrl = "http://test"
            }
            val viewModel = viewModel(StoreLogbook(store), revision = revision, api = api)
            viewModel.start("diver-1")
            advanceUntilIdle()
            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 25)

            viewModel.loadMore()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 50)

            store.upsertDive(dive("dive-2", "2026-10-01T10:00:00.000Z"))
            revision.value = 1
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.lastOrNull()?.id == "follow-49")

            val data = viewModel.state.value.data!!
            assertEquals(50, data.dives.size)
            assertEquals(listOf("follow-0", "follow-49"), listOf(data.dives.first().id, data.dives.last().id))
            assertTrue(queries.count { it.orEmpty().contains("offset=25") } >= 2)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a failed next page keeps the rows and retries the same offset`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val queries = mutableListOf<String?>()
            var failed = false
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val engine = mockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                    "/api/dives" -> {
                        queries += request.url.encodedQuery
                        val offset = request.url.parameters["offset"]?.toInt() ?: 0
                        if (offset == 25 && !failed) {
                            failed = true
                            respond("{\"code\":\"server_error\"}", HttpStatusCode.BadRequest, headers)
                        } else {
                            respond(pageJson(offset, total = 60), HttpStatusCode.OK, headers)
                        }
                    }
                    else -> respond("{}", HttpStatusCode.OK, headers)
                }
            }
            val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
                it.baseUrl = "http://test"
            }
            val viewModel = viewModel(StoreLogbook(store), api = api)
            viewModel.start("diver-1")
            advanceUntilIdle()
            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 25)

            viewModel.loadMore()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.pageError)

            assertFalse(viewModel.state.value.loadingPage)
            assertNotNull(viewModel.state.value.data)
            assertEquals(25, viewModel.state.value.data?.dives?.size)
            assertNull(viewModel.state.value.error)
            assertTrue(queries.last().orEmpty().contains("offset=25"))

            viewModel.loadMore()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.size == 50)

            assertFalse(viewModel.state.value.pageError)
            assertFalse(viewModel.state.value.loadingPage)
            assertTrue(queries.last().orEmpty().contains("offset=25"))
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `sync writes reread the list without the pull-to-refresh spinner`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision = revision)
            viewModel.start("diver-1")
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.data)
            val states = mutableListOf<LogbookUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }
            val opened = states.size

            store.upsertDive(dive("dive-2", "2026-10-01T10:00:00.000Z"))
            for (value in 1L..5L) {
                revision.value = value
                advanceTimeBy(100)
            }
            advanceUntilIdle()

            assertEquals(2, viewModel.state.value.data?.total)
            val followed = states.drop(opened)
            assertTrue(followed.isNotEmpty())
            assertTrue(followed.none { it.refreshing || it.loading })
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `only the user gesture turns the spinner on`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val revision = MutableStateFlow(0L)
            val gate = CompletableDeferred<Unit>()
            val viewModel = viewModel(StoreLogbook(store), revision = revision, refreshSync = { gate.await() })
            viewModel.start("diver-1")
            advanceUntilIdle()

            viewModel.refresh()
            runCurrent()
            assertTrue(viewModel.state.value.refreshing)

            gate.complete(Unit)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.refreshing)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a write during an error page keeps it renderable`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            val revision = MutableStateFlow(0L)
            var calls = 0
            val viewModel = viewModel(StoreLogbook(store), revision = revision, api = failingApi { calls += 1 })
            viewModel.start("diver-1")
            advanceUntilIdle()
            val states = mutableListOf<LogbookUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.error != null)
            advanceUntilIdle()
            assertEquals("server_error", viewModel.state.value.error)
            assertNull(viewModel.state.value.data)

            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(calls >= 2)
            advanceUntilIdle()

            assertEquals("server_error", viewModel.state.value.error)
            assertNull(viewModel.state.value.data)
            assertTrue(states.none { it.data == null && it.error == null && !it.loading && !it.offline })
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a follow read replaces the read in flight`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            val gate = CompletableDeferred<Unit>()
            var calls = 0
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val engine = mockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                    "/api/dives" -> {
                        calls += 1
                        if (calls == 1) {
                            gate.await()
                            respond(listJson("stale"), HttpStatusCode.OK, headers)
                        } else {
                            respond(listJson("fresh"), HttpStatusCode.OK, headers)
                        }
                    }
                    else -> respond("{}", HttpStatusCode.OK, headers)
                }
            }
            val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
                it.baseUrl = "http://test"
            }
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision = revision, api = api)
            viewModel.start("diver-1")
            advanceUntilIdle()

            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(calls == 1)

            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.data?.dives?.firstOrNull()?.id == "fresh")

            gate.complete(Unit)
            advanceUntilIdle()
            assertTrue(calls == 2)
            advanceUntilIdle()

            assertEquals("fresh", viewModel.state.value.data?.dives?.firstOrNull()?.id)
            assertEquals(2, calls)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a write during the gesture's read costs exactly one more read`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val counting = CountingDispatcher(dispatcher)
            val refreshGate = CompletableDeferred<Unit>()
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(
                StoreLogbook(store),
                revision = revision,
                refreshSync = { refreshGate.await() },
                api = providerApi(),
                ioDispatcher = counting,
            )
            viewModel.start("diver-1")
            advanceUntilIdle()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.providers.names.isNotEmpty())
            counting.reset()

            viewModel.refresh()
            runCurrent()
            assertTrue(viewModel.state.value.refreshing)

            counting.hold()
            refreshGate.complete(Unit)
            runCurrent()
            assertEquals(1, counting.count)

            store.upsertDive(dive("dive-2", "2026-10-01T10:00:00.000Z"))
            revision.value = 1
            counting.releaseHeld()
            advanceUntilIdle()

            assertEquals(2, counting.count)
            assertEquals(2, viewModel.state.value.data?.total)
            assertFalse(viewModel.state.value.refreshing)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `a filter read in flight keeps the last counts`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val counting = CountingDispatcher(dispatcher)
            val viewModel = viewModel(StoreLogbook(store), api = api(), ioDispatcher = counting)
            viewModel.start("diver-1")
            advanceUntilIdle()
            val counts = viewModel.state.value.data!!.counts
            assertEquals(counts, viewModel.state.value.lastCounts)

            counting.hold()
            viewModel.toggle(LogbookFilter.NO_RECORDING)
            runCurrent()

            // A read in flight shows the loading skeleton; it never leaves the screen with an empty background.
            assertNull(viewModel.state.value.data)
            assertTrue(viewModel.state.value.loading)
            assertEquals(counts, viewModel.state.value.lastCounts)

            counting.releaseHeld()
            advanceUntilIdle()

            val data = viewModel.state.value.data!!
            assertEquals(data.counts, viewModel.state.value.lastCounts)
            assertEquals(1, data.counts.noRecording)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `coming online before the first sync never leaves the logbook blank`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            val revision = MutableStateFlow(0L)
            val offline = MutableStateFlow(true)
            val viewModel = viewModel(StoreLogbook(store), revision = revision, offlineState = offline)
            viewModel.start("diver-1")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.offline)
            assertNull(viewModel.state.value.data)
            val states = mutableListOf<LogbookUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            // The stream connects and the first sync lands; the follow read waits for the write burst to settle.
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            store.saveSyncState(SyncState(lastFullSyncAt = "2026-11-19T10:00:00Z", schemaVersion = DiveStore.schemaVersion))
            offline.value = false
            revision.value = 1
            runCurrent()

            assertTrue(
                "no state may draw an empty background: $states",
                states.none { it.data == null && !it.loading && it.error == null && !it.offline },
            )
            advanceTimeBy(300)
            advanceUntilIdle()
            assertEquals(1, viewModel.state.value.data?.total)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `an unanswered server filter keeps the last counts and says the filter is unavailable`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val gate = CompletableDeferred<Unit>()
            var started = false
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            val engine = mockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                    "/api/dives" -> {
                        started = true
                        gate.await()
                        throw IOException("offline")
                    }
                    else -> respond("{}", HttpStatusCode.OK, headers)
                }
            }
            val api = ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
                it.baseUrl = "http://test"
            }
            val viewModel = viewModel(StoreLogbook(store), api = api)
            viewModel.start("diver-1")
            advanceUntilIdle()
            val counts = viewModel.state.value.data!!.counts
            assertEquals(counts, viewModel.state.value.lastCounts)

            viewModel.toggle(LogbookFilter.CHANGED_SINCE_SENT)
            advanceUntilIdle()
            assertTrue(started)

            assertNull(viewModel.state.value.data)
            assertEquals(counts, viewModel.state.value.lastCounts)

            gate.complete(Unit)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.filterUnavailable)

            assertTrue(viewModel.state.value.offline)
            assertNotNull(viewModel.state.value.data)
            assertEquals(counts, viewModel.state.value.lastCounts)
            assertEquals(viewModel.state.value.data!!.counts, viewModel.state.value.lastCounts)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `forget and another user's start drop the last counts`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            val viewModel = viewModel(StoreLogbook(store), api = api())
            viewModel.start("diver-1")
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.lastCounts)

            viewModel.start("diver-2")
            assertNull(viewModel.state.value.lastCounts)

            advanceUntilIdle()
            assertNotNull(viewModel.state.value.lastCounts)
            viewModel.forget()
            assertNull(viewModel.state.value.lastCounts)
        } finally {
            driver.close()
        }
    }

    @Test
    fun `the syncing state holds while the first sync has written only part of the store`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            val revision = MutableStateFlow(0L)
            val syncProgress = MutableStateFlow(SyncProgress.EMPTY)
            val viewModel = viewModel(
                StoreLogbook(store),
                revision = revision,
                api = api(),
                syncProgress = syncProgress,
            )
            viewModel.start("diver-1")
            advanceUntilIdle()

            // Phase one wrote the dives but the first sync has not finished; the List must stay on syncing.
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            syncProgress.value = SyncProgress.EMPTY.copy(syncing = true, storedDives = 1, detailedDives = 0)
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.loading)
            assertNull(viewModel.state.value.data)
            assertTrue(viewModel.state.value.syncProgress?.syncing == true)

            // The sync ends: the list reads the stored rows without a restart.
            store.saveSyncState(SyncState(lastFullSyncAt = "2026-11-19T10:00:00Z", schemaVersion = DiveStore.schemaVersion))
            syncProgress.value = SyncProgress.EMPTY.copy(syncing = false, storedDives = 1, detailedDives = 1)
            revision.value = 2
            advanceTimeBy(300)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.loading)
            assertEquals(1, viewModel.state.value.data?.total)
            assertEquals("2026-11-19T10:00:00Z", viewModel.state.value.syncedAt)
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    @Test
    fun `profile sketches replace the dashed markers as the profiles arrive and the list survives a dive round trip`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            val revision = MutableStateFlow(0L)
            val viewModel = viewModel(StoreLogbook(store), revision = revision, api = api())
            viewModel.start("diver-1")
            advanceUntilIdle()
            val states = mutableListOf<LogbookUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect { states += it }
            }

            // First sync finished; both dives have recordings whose profiles are still coming.
            store.upsertDive(dive("dive-1", "2026-11-01T10:00:00.000Z"))
            store.upsertDive(dive("dive-2", "2026-10-01T10:00:00.000Z"))
            store.upsertRecording(recording("recording-dive-1", "dive-1"))
            store.upsertRecording(recording("recording-dive-2", "dive-2"))
            store.saveSyncState(SyncState(lastFullSyncAt = "2026-11-19T10:00:00Z", schemaVersion = DiveStore.schemaVersion))
            revision.value = 1
            advanceTimeBy(300)
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.data?.total)
            assertEquals(setOf("dive-1", "dive-2"), viewModel.state.value.profilePending)

            // Dive 1's profile arrives (per-dive checkpoint): its dashed marker clears before dive 2's.
            store.saveCheckpoint(SyncCheckpoint("profiles:dive-1", "profiles", done = true, updatedAt = "2026-11-19T10:00:00Z"))
            revision.value = 2
            advanceTimeBy(300)
            advanceUntilIdle()
            assertEquals(setOf("dive-2"), viewModel.state.value.profilePending)

            // Dive 2's profile arrives; the list shows its sketch marker cleared.
            store.saveCheckpoint(SyncCheckpoint("profiles:dive-2", "profiles", done = true, updatedAt = "2026-11-19T10:00:00Z"))
            revision.value = 3
            advanceTimeBy(300)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.profilePending.isEmpty())

            // Opening a dive refetches its detail (its profile goes pending again) and its profile comes back.
            store.saveCheckpoint(SyncCheckpoint("profiles:dive-1", "profiles", done = false, updatedAt = "2026-11-19T10:01:00Z"))
            revision.value = 4
            advanceTimeBy(300)
            advanceUntilIdle()
            assertEquals(setOf("dive-1"), viewModel.state.value.profilePending)
            store.saveCheckpoint(SyncCheckpoint("profiles:dive-1", "profiles", done = true, updatedAt = "2026-11-19T10:02:00Z"))
            revision.value = 5
            advanceTimeBy(300)
            advanceUntilIdle()

            // Back on the Logbook route the screen calls start() again; the list stays and is never blank.
            viewModel.start("diver-1")
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.data?.total)
            assertTrue(viewModel.state.value.profilePending.isEmpty())
            assertFalse(viewModel.state.value.loading)
            assertTrue(
                "no state may draw an empty background: $states",
                states.none { it.data == null && !it.loading && it.error == null && !it.offline },
            )
            viewModel.forget()
        } finally {
            driver.close()
        }
    }

    private fun viewModel(
        store: StoreLogbook,
        revision: MutableStateFlow<Long> = MutableStateFlow(0L),
        refreshSync: suspend () -> Unit = {},
        api: ApiClient = api(),
        ioDispatcher: CoroutineDispatcher = dispatcher,
        offlineState: MutableStateFlow<Boolean> = MutableStateFlow(false),
        syncProgress: MutableStateFlow<SyncProgress> = MutableStateFlow(SyncProgress.EMPTY),
    ) = LogbookViewModel(
        store = store,
        api = LogbookRepository(api),
        revision = revision,
        offlineState = offlineState,
        connectedState = MutableStateFlow(false),
        syncProgress = syncProgress,
        refreshSync = refreshSync,
        ioDispatcher = ioDispatcher,
    )

    /** Counts each store read's dispatch, and can hold them until released. */
    private class CountingDispatcher(private val delegate: CoroutineDispatcher) : CoroutineDispatcher() {
        var count = 0
            private set
        private var holding = false
        private val held = mutableListOf<Pair<CoroutineContext, Runnable>>()

        fun reset() {
            count = 0
        }

        fun hold() {
            holding = true
        }

        fun releaseHeld() {
            holding = false
            val pending = held.toList()
            held.clear()
            pending.forEach { (context, block) -> delegate.dispatch(context, block) }
        }

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            count += 1
            if (holding) held += context to block else delegate.dispatch(context, block)
        }
    }

    private fun listJson(id: String, total: Int = 1): String = Json.encodeToString(
        DiveListView(
            dives = listOf(listItem(id)),
            total = total,
            counts = DiveListViewCounts(
                noRecording = 0,
                noSite = 0,
                withFindings = 0,
                notAtProvider = 0,
                changedSinceSent = 0,
            ),
            totals = DiveListViewTotals(dives = 1, durationSeconds = 3_000.0, deepestM = 20.0, lastDiveAt = null),
            months = emptyList(),
        ),
    )

    private fun pageJson(offset: Int, total: Int, prefix: String = "page"): String {
        val count = (total - offset).coerceAtMost(25).coerceAtLeast(0)
        val dives = (0 until count).map { index -> listItem("$prefix-${offset + index}") }
        return Json.encodeToString(
            DiveListView(
                dives = dives,
                total = total,
                counts = DiveListViewCounts(
                    noRecording = 0,
                    noSite = 0,
                    withFindings = 0,
                    notAtProvider = 0,
                    changedSinceSent = 0,
                ),
                totals = DiveListViewTotals(dives = 312, durationSeconds = 648_000.0, deepestM = 40.2, lastDiveAt = null),
                months = emptyList(),
            ),
        )
    }

    private fun pageJson(ids: List<String>, total: Int): String = Json.encodeToString(
        DiveListView(
            dives = ids.map(::listItem),
            total = total,
            counts = DiveListViewCounts(
                noRecording = 0,
                noSite = 0,
                withFindings = 0,
                notAtProvider = 0,
                changedSinceSent = 0,
            ),
            totals = DiveListViewTotals(dives = 312, durationSeconds = 648_000.0, deepestM = 40.2, lastDiveAt = null),
            months = emptyList(),
        ),
    )

    private fun listItem(id: String) = DiveListViewDivesItem(
        id = id,
        diverId = "diver-1",
        number = null,
        startsAt = "2026-11-01T10:00:00.000Z",
        utcOffsetSeconds = 3_600,
        utcOffsetSource = "device",
        durationSeconds = 3_000.0,
        maxDepthM = 20.0,
        avgDepthM = null,
        site = null,
        findings = 0,
        recordings = 0,
        fromProvider = null,
        gases = emptyList(),
        surfaceIntervalSeconds = null,
        participants = emptyList(),
        waiting = emptyList(),
        profile = null,
    )

    private fun api(): ApiClient {
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val engine = mockEngine { request ->
            when (request.url.encodedPath) {
                "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                else -> respond("{}", HttpStatusCode.OK, headers)
            }
        }
        return ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
            it.baseUrl = "http://test"
        }
    }

    /** A Provider that caches the directory, so later reads do not make an API call the test would have to await. */
    private fun providerApi(): ApiClient {
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val provider = """
            {"id":"provider-1","name":"Provider",
             "signIn":{"kind":"password","login":null,"canKeepPassword":false,"createUrl":null,"expires":false},
             "data":{"dives":null,"diveSites":null,"buddies":null,"certifications":null},
             "notices":[],
             "limits":{"pauseMs":0,"run":null,"fetchEveryMinutes":null}}
        """.trimIndent()
        val engine = mockEngine { request ->
            when (request.url.encodedPath) {
                "/api/providers" -> respond("[$provider]", HttpStatusCode.OK, headers)
                "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                else -> respond("{}", HttpStatusCode.OK, headers)
            }
        }
        return ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
            it.baseUrl = "http://test"
        }
    }

    private fun failingApi(onCall: () -> Unit = {}): ApiClient {
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val engine = mockEngine { request ->
            when (request.url.encodedPath) {
                "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                else -> {
                    onCall()
                    respond(
                        "{\"code\":\"server_error\"}",
                        HttpStatusCode.BadRequest,
                        headers,
                    )
                }
            }
        }
        return ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
            it.baseUrl = "http://test"
        }
    }

    private fun mockEngine(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): MockEngine = MockEngine(
        MockEngineConfig().apply {
            dispatcher = this@LogbookViewModelTest.dispatcher
            addHandler(handler)
        },
    )

    private fun recording(id: String, diveId: String) = Recording(
        id = id,
        diveId = diveId,
        isPrimary = true,
        startsAt = "2026-11-01T10:00:00.000Z",
        durationSeconds = 3_000,
        parser = "fit",
    )

    private fun dive(id: String, startsAt: String) = Dive(
        id = id,
        diverId = "diver-1",
        version = 1,
        startsAt = startsAt,
        durationSeconds = 3_000,
        maxDepthM = 20.0,
        utcOffsetSeconds = 3_600,
        utcOffsetSource = "device",
    )
}
