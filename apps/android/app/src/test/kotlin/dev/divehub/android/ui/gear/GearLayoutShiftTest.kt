package dev.divehub.android.ui.gear

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.android.ui.assertRowPitchKept
import dev.divehub.android.ui.components.SettingsRowLeadIconTag
import dev.divehub.android.ui.components.SettingsRowSkeletonIconTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-991: Gear's skeleton rows have the loaded rows' height and lead-icon position. The In use / Past segment is not
 * checked here: it moves by design while the summary sits above it (FAH-994 moves the summary and adds that check).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GearLayoutShiftTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(GearUiState())

    private fun render(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale),
                    LocalAccountMenu provides AccountMenuModel("Mara Tauber", "mara@example.org", "https://dive.example"),
                ) {
                    GearScreen(state, onRetry = {}, onSelectTab = {}, onToggleDiver = {})
                }
            }
        }
    }

    private fun assertSkeletonRows() {
        // Short names, serial and a service line: a three-line row that does not wrap by content at 2x.
        val items = listOf(
            gearItem("a", "Reg A", serial = "1", schedules = listOf(gearDivesSchedule("ok", used = 1, remaining = 99))),
            gearItem("b", "Reg B", serial = "2", schedules = listOf(gearDivesSchedule("ok", used = 1, remaining = 99))),
        )
        state = GearUiState(loading = true)
        compose.mainClock.advanceTimeBy(250)
        compose.assertRowPitchKept(
            "gear",
            count = 2,
            find = { compose.onAllNodesWithTag(SettingsRowSkeletonIconTag, useUnmergedTree = true) },
            findAfter = { compose.onAllNodesWithTag(SettingsRowLeadIconTag, useUnmergedTree = true) },
        ) {
            state = GearUiState(
                loading = false,
                snapshot = gearSnapshot(gearDiver("diver-1", "Mira", items)),
                selectedDiverIds = setOf("diver-1"),
            )
            compose.mainClock.advanceTimeBy(1000)
        }
    }

    @Test
    fun `skeleton rows match the loaded rows at 1x`() {
        render(1f)
        assertSkeletonRows()
    }

    @Test
    fun `skeleton rows match the loaded rows at 2x`() {
        render(2f)
        assertSkeletonRows()
    }
}
