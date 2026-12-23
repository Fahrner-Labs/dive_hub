package dev.divehub.android.ui.dive

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.api.models.DiveView
import dev.divehub.api.models.DiveViewValues
import dev.divehub.api.models.DiveViewValuesStartsAt
import dev.divehub.api.models.NeighboursView
import dev.divehub.api.models.NeighboursViewNext
import dev.divehub.api.models.NeighboursViewPrevious
import dev.divehub.api.models.RecordingSamplesView
import dev.divehub.shared.ApiClient
import dev.divehub.shared.dive.DiveRepository
import dev.divehub.shared.logbook.DiveLogbook
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.StoredDive
import dev.divehub.shared.logbook.StoreLogbookContext
import dev.divehub.shared.store.RecordingSeries
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.coroutines.CoroutineContext

/** A fast second swipe lands on the Dive after the new current one even while the first settle's read is pending. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DiveDetailSwipeGapTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a second swipe while the first settle is still reading moves to the next dive`() {
        val store = FakeLogbook(
            listOf(
                dive(id = "d1", number = 42, startsAt = "2026-11-01T12:00:00.000Z"),
                dive(id = "d2", number = 43, startsAt = "2026-11-01T11:00:00.000Z"),
                dive(id = "d3", number = 44, startsAt = "2026-11-01T10:00:00.000Z"),
            ),
        )
        val gate = GatedDispatcher()
        val opened = mutableListOf<String>()
        val vm = DiveDetailViewModel(
            store = store,
            api = DiveRepository(api()),
            revision = MutableStateFlow(0L),
            offlineState = MutableStateFlow(false),
            connectedState = MutableStateFlow(false),
            refreshDive = {},
            ioDispatcher = gate,
        )
        compose.setContent {
            val state by vm.state.collectAsState()
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = state,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = { id ->
                        opened += id
                        vm.openNeighbour(id)
                    },
                )
            }
        }
        vm.open("d1")
        compose.waitForIdle()
        compose.onNodeWithText("Dive 42").assertExists()

        gate.hold()
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals(listOf("d2"), opened)
        compose.onNodeWithText("Dive 43").assertExists()

        // The settle's store read is still held: the second swipe must not be lost.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        gate.disarm()
        gate.release()
        compose.waitForIdle()

        assertTrue("the second swipe opened the dive after d2: $opened", opened.contains("d3"))
        assertEquals("d3", vm.state.value.dive?.id)
        compose.onNodeWithText("Dive 44").assertExists()
        vm.forget()
    }

    /** Runs store reads inline until [hold], then queues them until [release]; no wall-clock waits. */
    private class GatedDispatcher : CoroutineDispatcher() {
        private val held = mutableListOf<Runnable>()
        private var holding = false

        fun hold() {
            holding = true
        }

        fun disarm() {
            holding = false
        }

        fun release() {
            holding = false
            val pending = held.toList()
            held.clear()
            pending.forEach { it.run() }
        }

        override fun isDispatchNeeded(context: CoroutineContext): Boolean = holding

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            if (holding) held += block else block.run()
        }
    }

    private class FakeLogbook(private val dives: List<DiveView>) : DiveLogbook {
        private val order = dives.map { it.id }
        private val byId = dives.associateBy { it.id }

        override fun context() = StoreLogbookContext(syncedAt = "2026-11-01T12:00:00.000Z", profilePending = emptySet())

        override fun canAnswer(filters: Set<LogbookFilter>) = true

        override fun dive(id: String): StoredDive? = byId[id]?.let { StoredDive(it, "2026-11-01T12:00:00.000Z", false) }

        override fun neighbours(id: String, filters: Set<LogbookFilter>): NeighboursView {
            val index = order.indexOf(id)
            if (index < 0) return NeighboursView(previous = null, next = null, position = null, total = order.size)
            return NeighboursView(
                previous = order.getOrNull(index - 1)?.let { NeighboursViewPrevious(it) },
                next = order.getOrNull(index + 1)?.let { NeighboursViewNext(it) },
                position = index + 1,
                total = order.size,
            )
        }

        override fun seriesRows(recordingId: String): List<RecordingSeries> = emptyList()

        override fun decodeSamples(recordingId: String, series: List<RecordingSeries>): RecordingSamplesView? = null
    }

    private fun api(): ApiClient {
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/providers", "/api/connections" -> respond("[]", HttpStatusCode.OK, headers)
                else -> respond("{}", HttpStatusCode.OK, headers)
            }
        }
        return ApiClient(engine, "test", { null }, {}, Json { ignoreUnknownKeys = true }).also {
            it.baseUrl = "http://test"
        }
    }

    private fun dive(id: String, number: Int, startsAt: String) = DiveView(
        id = id,
        diverId = "diver-1",
        version = 1,
        values = DiveViewValues(
            number = number,
            startsAt = DiveViewValuesStartsAt(startsAt, 3_600),
            durationSeconds = 3_000.0,
            maxDepthM = 20.0,
            avgDepthM = 12.0,
            waterTemperatureC = null,
        ),
        overrides = emptyList(),
        utcOffsetSource = "device",
        fromProvider = null,
        fromRecording = null,
        notes = null,
        site = null,
        waterType = null,
        waterMismatch = null,
        position = null,
        recordings = emptyList(),
        cylinders = emptyList(),
        lead = emptyList(),
        leadTotalKg = null,
        weightingFeedback = null,
        suit = null,
        sac = null,
        sacMissing = null,
        participants = emptyList(),
        verificationCodes = emptyList(),
    )
}
