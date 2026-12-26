package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentDue
import dev.divehub.api.models.EquipmentDueDue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EquipmentDueSourceThreadingTest {
    private fun due(count: Int): List<EquipmentDue> = List(count) { index ->
        EquipmentDue(
            itemId = "item-$index",
            itemName = "Item $index",
            category = "regulator",
            diverId = "diver-1",
            diverName = "Mira",
            scheduleId = "schedule-$index",
            scheduleName = "Service",
            due = EquipmentDueDue(
                anchor = "2026-01-01",
                state = "due",
                reason = null,
                months = null,
                dives = null,
                hours = null,
            ),
        )
    }

    private class GatedDispatcher(private val blockOnlyFirst: Boolean) : CoroutineDispatcher() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        private val dispatches = AtomicInteger(0)

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            val count = dispatches.incrementAndGet()
            if (!blockOnlyFirst || count == 1) {
                if (count == 1) entered.countDown()
                release.await()
            }
            block.run()
        }
    }

    @Test
    fun `refresh racing forget from another thread does not leave the old fetch's result`() {
        val dispatcher = GatedDispatcher(blockOnlyFirst = false)
        val source = EquipmentDueSource(
            fetchDue = { due(3) },
            offline = MutableStateFlow(false),
            scope = CoroutineScope(dispatcher),
            ioDispatcher = Dispatchers.Unconfined,
        )

        val refresher = thread { source.refresh() }
        assertTrue(dispatcher.entered.await(5, TimeUnit.SECONDS))
        source.forget()
        dispatcher.release.countDown()
        refresher.join(5_000)

        assertFalse(refresher.isAlive)
        assertEquals(EquipmentDueState(), source.state.value)
    }

    @Test
    fun `two concurrent refreshes start only one request`() {
        val dispatcher = GatedDispatcher(blockOnlyFirst = true)
        val requests = AtomicInteger(0)
        val source = EquipmentDueSource(
            fetchDue = { requests.incrementAndGet(); due(1) },
            offline = MutableStateFlow(false),
            scope = CoroutineScope(dispatcher),
            ioDispatcher = Dispatchers.Unconfined,
        )

        val first = thread { source.refresh() }
        assertTrue(dispatcher.entered.await(5, TimeUnit.SECONDS))
        source.refresh()
        dispatcher.release.countDown()
        first.join(5_000)

        assertFalse(first.isAlive)
        assertEquals(1, requests.get())
        assertEquals(1, source.state.value.due.size)
        assertTrue(source.state.value.loaded)
    }

    @Test
    fun `a second refresh in the hand-off window before start still starts one request`() {
        val requests = AtomicInteger(0)
        val inWindow = CountDownLatch(1)
        val releaseStart = CountDownLatch(1)
        val source = EquipmentDueSource(
            fetchDue = { requests.incrementAndGet(); due(1) },
            offline = MutableStateFlow(false),
            scope = CoroutineScope(Dispatchers.Unconfined),
            ioDispatcher = Dispatchers.Unconfined,
        )
        source.onBeforeStart = {
            inWindow.countDown()
            releaseStart.await()
        }

        val first = thread { source.refresh() }
        assertTrue(inWindow.await(5, TimeUnit.SECONDS))
        source.refresh()
        releaseStart.countDown()
        first.join(5_000)

        assertFalse(first.isAlive)
        assertEquals(1, requests.get())
        assertEquals(1, source.state.value.due.size)
        assertTrue(source.state.value.loaded)
    }

    @Test
    fun `forget from another thread while a fetch is in flight leaves the list cleared`() = runTest {
        val answer = CompletableDeferred<List<EquipmentDue>>()
        val source = EquipmentDueSource(
            fetchDue = { answer.await() },
            offline = MutableStateFlow(false),
            scope = this,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        source.refresh()
        runCurrent()
        val forgetter = thread { source.forget() }
        forgetter.join(5_000)
        assertFalse(forgetter.isAlive)
        answer.complete(due(3))
        advanceUntilIdle()

        assertEquals(EquipmentDueState(), source.state.value)
    }

    @Test
    fun `a refresh after forget fetches and loads the new list`() = runTest {
        val offline = MutableStateFlow(false)
        var calls = 0
        val source = EquipmentDueSource(
            fetchDue = {
                calls += 1
                if (calls == 1) CompletableDeferred<List<EquipmentDue>>().await() else due(2)
            },
            offline = offline,
            scope = this,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        source.refresh()
        runCurrent()
        source.forget()
        source.refresh()
        advanceUntilIdle()

        assertEquals(2, source.state.value.due.size)
        assertFalse(source.state.value.error)
        assertTrue(source.state.value.loaded)
    }
}
