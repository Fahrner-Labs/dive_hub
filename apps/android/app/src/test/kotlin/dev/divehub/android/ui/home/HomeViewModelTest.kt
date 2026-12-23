package dev.divehub.android.ui.home

import dev.divehub.api.models.EquipmentDue
import dev.divehub.api.models.EquipmentDueDue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `start loads the due schedules once per user`() = runTest(dispatcher) {
        var calls = 0
        val due = EquipmentDue(
            itemId = "item-1",
            itemName = "Regulator",
            category = "regulator",
            diverId = "diver-1",
            diverName = "Mara",
            scheduleId = "schedule-1",
            scheduleName = "service",
            due = EquipmentDueDue(
                anchor = "2026-01-01",
                state = "due_soon",
                reason = "8 dives to go",
                months = null,
                dives = null,
                hours = null,
            ),
        )
        val viewModel = HomeViewModel(fetchDue = { calls += 1; listOf(due) }, ioDispatcher = dispatcher)

        assertTrue(viewModel.due.value.due.isEmpty())
        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(listOf(due), viewModel.due.value.due)
        assertFalse(viewModel.due.value.error)

        viewModel.start("user-1")
        advanceUntilIdle()
        assertEquals(1, calls)

        viewModel.start("user-2")
        advanceUntilIdle()
        assertEquals(2, calls)
    }

    @Test
    fun `a failed read shows the error and try again recovers`() = runTest(dispatcher) {
        var fail = true
        val viewModel = HomeViewModel(
            fetchDue = { if (fail) error("no answer") else emptyList() },
            ioDispatcher = dispatcher,
        )
        viewModel.start("user-1")
        advanceUntilIdle()
        assertTrue(viewModel.due.value.error)

        fail = false
        viewModel.retry()
        advanceUntilIdle()
        assertFalse(viewModel.due.value.error)
        assertTrue(viewModel.due.value.due.isEmpty())
    }

    @Test
    fun `forget clears the previous users due schedules`() = runTest(dispatcher) {
        val viewModel = HomeViewModel(fetchDue = { error("no answer") }, ioDispatcher = dispatcher)
        viewModel.start("user-1")
        advanceUntilIdle()
        assertTrue(viewModel.due.value.error)

        viewModel.forget()
        assertFalse(viewModel.due.value.error)
        assertTrue(viewModel.due.value.due.isEmpty())
    }
}
