package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentDue
import dev.divehub.api.models.EquipmentDueDue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EquipmentDueSourceTest {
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

    @Test
    fun `refresh skips a second request while one is in flight`() = runTest {
        val offline = MutableStateFlow(false)
        val answer = CompletableDeferred<List<EquipmentDue>>()
        var requests = 0
        val source = EquipmentDueSource(
            fetchDue = { requests += 1; answer.await() },
            offline = offline,
            scope = this,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        source.refresh()
        source.refresh()
        runCurrent()
        assertEquals(1, requests)

        answer.complete(due(5))
        advanceUntilIdle()

        assertEquals(5, source.state.value.due.size)
        assertTrue(source.state.value.loaded)
    }

    @Test
    fun `offline refresh makes no request and reports an error`() = runTest {
        val offline = MutableStateFlow(true)
        var requests = 0
        val source = EquipmentDueSource(
            fetchDue = { requests += 1; emptyList() },
            offline = offline,
            scope = this,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        source.refresh()

        assertEquals(0, requests)
        assertTrue(source.state.value.error)
    }

    @Test
    fun `forget clears the due list and stops an in-flight fetch from writing back`() = runTest {
        val offline = MutableStateFlow(false)
        val answer = CompletableDeferred<List<EquipmentDue>>()
        val source = EquipmentDueSource(
            fetchDue = { answer.await() },
            offline = offline,
            scope = this,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        source.refresh()
        runCurrent()
        source.forget()
        answer.complete(due(3))
        advanceUntilIdle()

        assertTrue(source.state.value.due.isEmpty())
        assertFalse(source.state.value.loaded)
        assertFalse(source.state.value.error)
    }
}
