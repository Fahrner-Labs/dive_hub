package dev.divehub.android.ui.tools

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.shared.planning.PlanningSacResult
import dev.divehub.shared.planning.PlanningSacSource
import dev.divehub.shared.tools.BottomTimeToolInput
import dev.divehub.shared.tools.GasNumbersInput
import dev.divehub.shared.tools.ToolSources
import dev.divehub.shared.tools.bottomTime
import dev.divehub.shared.tools.gasNumbers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-995: the Gas numbers answer skeleton is as tall as the default plan's answer (32 % at 30 m, an 8 l cylinder at
 * 200 bar, personalized): bottom time, the three limits, the mix and the notes. An answer with fewer or more lines (no
 * depth, a warning notice) has another height; the default plan is what the skeleton matches.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GasAnswerLayoutShiftTest {
    private companion object {
        const val ToleranceDp = 0.5f
    }

    @get:Rule
    val compose = createComposeRule()

    private val inputs = ToolsInputs(o2 = "32", depth = "30", volume = "8", pressure = "200")
    private var state by mutableStateOf(ToolsUiState(loading = true, inputs = inputs))

    private fun loaded(): ToolsUiState {
        val sources = ToolSources(
            ownDiverId = "diver",
            gfHigh = 85.0,
            planningSac = PlanningSacResult(16.0, 12, PlanningSacSource.logbook),
            syncedAt = "2026-11-18T08:00:00Z",
        )
        return ToolsUiState(
            loading = false,
            syncedAt = sources.syncedAt,
            personalized = true,
            inputs = inputs,
            gas = gasNumbers(GasNumbersInput(o2 = 32.0, he = null, depthM = 30.0)),
            bottom = bottomTime(
                BottomTimeToolInput(depthM = 30.0, o2 = 32.0, he = null, volumeL = 8.0, pressureBar = 200.0),
                sources,
            ),
        )
    }

    private fun assertAnswerKept(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    ToolsScreen(state = state, imperial = false, onBack = {}, onChange = {}, onReload = {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(250)
        compose.waitForIdle()
        // The card sits below the fold, so the clipped bounds of the layout-shift helper would not see its height.
        val before = compose.onNodeWithTag(GasAnswerTag).getUnclippedBoundsInRoot()
        state = loaded()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        val after = compose.onNodeWithTag(GasAnswerTag).getUnclippedBoundsInRoot()
        assertEquals("answer card top", before.top.value, after.top.value, ToleranceDp)
        assertEquals("answer card height", (before.bottom - before.top).value, (after.bottom - after.top).value, ToleranceDp)
    }

    @Test
    fun `the answer skeleton matches the default plan's answer at 1x`() = assertAnswerKept(1f)

    @Test
    fun `the answer skeleton matches the default plan's answer at 2x`() = assertAnswerKept(2f)

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the answer skeleton matches the default plan's answer in German at 2x`() = assertAnswerKept(2f)
}
