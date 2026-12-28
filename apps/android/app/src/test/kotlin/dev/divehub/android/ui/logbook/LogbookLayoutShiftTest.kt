package dev.divehub.android.ui.logbook

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.TopBarTag
import dev.divehub.android.ui.assertBoundsKept
import dev.divehub.android.ui.assertSizeKept
import dev.divehub.android.ui.home.homeLogbook
import dev.divehub.shared.sync.SyncProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FAH-991: the Logbook top bar keeps its bounds while the screen loads, syncs and arrives. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class LogbookLayoutShiftTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(LogbookUiState())

    private fun render(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    LogbookScreen(
                        state = state,
                        units = "metric",
                        onRefresh = {},
                        onRetry = {},
                        onShowAll = {},
                        onLoadMore = {},
                        onToggleFilter = {},
                        onOpenDive = {},
                    )
                }
            }
        }
    }

    private fun assertTopBarKept() {
        val topBar = { compose.onNodeWithTag(TopBarTag) }
        state = LogbookUiState(loading = true)
        compose.mainClock.advanceTimeBy(250)
        compose.assertBoundsKept("top bar, loading to syncing", topBar) {
            state = LogbookUiState(
                loading = true,
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = 142, detailedDives = 40),
            )
            compose.mainClock.advanceTimeBy(250)
        }
        val filter = { compose.onNodeWithContentDescription("Filters") }
        compose.assertBoundsKept("filter button, syncing to loaded", filter) {
            state = homeLogbook()
            compose.mainClock.advanceTimeBy(1000)
        }
        state = LogbookUiState(loading = true)
        compose.mainClock.advanceTimeBy(250)
        compose.assertBoundsKept("top bar, syncing to loaded", topBar) {
            state = homeLogbook()
            compose.mainClock.advanceTimeBy(1000)
        }
    }

    private fun assertSummaryKept() {
        state = LogbookUiState(loading = true)
        compose.mainClock.advanceTimeBy(250)
        compose.assertSizeKept("stats card, loading to loaded", { compose.onNodeWithTag("logbook-summary") }) {
            state = homeLogbook()
            compose.mainClock.advanceTimeBy(1000)
        }
    }

    @Test
    fun `the stats card keeps its bounds from loading to loaded at 1x`() {
        render(1f)
        assertSummaryKept()
    }

    @Test
    fun `the stats card keeps its bounds from loading to loaded at 2x`() {
        render(2f)
        assertSummaryKept()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the stats card keeps its size from loading to loaded in German at 2x`() {
        render(2f)
        assertSummaryKept()
    }

    @Test
    fun `the top bar keeps its bounds across loading, syncing and loaded at 1x`() {
        render(1f)
        assertTopBarKept()
    }

    @Test
    fun `the top bar keeps its bounds across loading, syncing and loaded at 2x`() {
        render(2f)
        assertTopBarKept()
    }
}
