package dev.divehub.android.ui.tools

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.store.DiveStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The current-loadings screen shows its loading state whenever it reads the store (A-19, F5; FAH-785). */
@OptIn(ExperimentalCoroutinesApi::class)
class LoadingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `start after the session ends shows loading until the store is read`() = runTest(dispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val store = DiveStore.create(driver)
        try {
            val viewModel = LoadingsViewModel(store, dispatcher)
            viewModel.forget()
            assertFalse(viewModel.state.value.loading)

            viewModel.start()
            assertTrue(viewModel.state.value.loading)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.loading)
        } finally {
            driver.close()
        }
    }
}
