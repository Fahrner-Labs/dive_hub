package dev.divehub.android.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.assertSizeKept
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FAH-998: the Sync now row keeps one height whether it is idle, syncing, offline or never synced. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SettingsLayoutShiftTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(SettingsUiState())

    private fun render(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    SettingsScreen(
                        state = state,
                        email = "elena@example.com",
                        name = "Elena",
                        versionName = "0.1.0",
                        versionCode = 1001,
                        onChangeInstance = {},
                        onSyncNow = {},
                        onSignOut = {},
                        onOpenDebug = {},
                        onSetPollingInterval = {},
                        onBack = {},
                    )
                }
            }
        }
    }

    private fun idle() = SettingsUiState(instanceUrl = "https://dive.example", syncedAt = "2026-11-18T12:00:00Z", connected = true)

    private fun assertSyncRowKept() {
        val row = { compose.onNodeWithTag("settings_sync_now") }
        state = idle()
        compose.assertSizeKept("sync row, idle to syncing", row) { state = idle().copy(syncing = true) }
        compose.assertSizeKept("sync row, syncing to offline", row) {
            state = idle().copy(connected = false, offline = true)
        }
        compose.assertSizeKept("sync row, offline to never synced", row) {
            state = idle().copy(connected = false, syncedAt = null)
        }
        compose.assertSizeKept("sync row, never synced to idle", row) { state = idle() }
    }

    @Test
    fun `the sync row keeps its size across its states at 1x`() {
        render(1f)
        assertSyncRowKept()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the sync row keeps its size across its states in German at 1x`() {
        render(1f)
        assertSyncRowKept()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the sync row keeps its size across its states in German at 2x on a narrow screen`() {
        render(2f)
        assertSyncRowKept()
    }

    @Test
    fun `no spinner is composed unless the row is syncing`() {
        render(1f)
        val spinners = { compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true) }
        state = idle()
        compose.waitForIdle()
        spinners().assertCountEquals(0)
        state = idle().copy(connected = false, syncedAt = null)
        compose.waitForIdle()
        spinners().assertCountEquals(0)
        state = idle().copy(syncing = true)
        compose.waitForIdle()
        spinners().assertCountEquals(1)
    }
}
