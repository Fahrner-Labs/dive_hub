package dev.divehub.android.ui.tools

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.shared.tools.ToolsError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-997: an error on a Gas numbers field shows in a reserved helper line, so no field, the Settings card or the
 * answer moves between valid and invalid input (FAH-987, Note 4); and Settings keeps its place across the answer's
 * states because it sits above the answer.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GasFieldsLayoutShiftTest {
    private companion object {
        const val ToleranceDp = 0.5f
    }

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val valid = ToolsInputs(o2 = "32", depth = "30", volume = "8", pressure = "200")
    private var state by mutableStateOf(ToolsUiState(loading = false, inputs = valid))

    private fun show(fontScale: Float) {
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
    }

    private fun tops(): Map<String, Float> = mapOf(
        "depth" to compose.onNodeWithText(context.getString(R.string.tools_depth)).getUnclippedBoundsInRoot().top.value,
        "volume" to compose.onNodeWithText(context.getString(R.string.tools_volume)).getUnclippedBoundsInRoot().top.value,
        "pressure" to compose.onNodeWithText(context.getString(R.string.tools_start_pressure)).getUnclippedBoundsInRoot().top.value,
        "settings" to compose.onNodeWithTag(GasSettingsTag).getUnclippedBoundsInRoot().top.value,
        "answer" to compose.onNodeWithTag(GasAnswerTag).getUnclippedBoundsInRoot().top.value,
    )

    private fun assertSame(before: Map<String, Float>, after: Map<String, Float>) =
        before.forEach { (name, top) -> assertEquals("$name top", top, after.getValue(name), ToleranceDp) }

    private fun assertFieldsKept(fontScale: Float) {
        show(fontScale)
        val before = tops()
        state = ToolsUiState(
            loading = false,
            inputs = valid.copy(o2 = "10"),
            gasError = ToolsError.GAS_NOT_BREATHABLE,
        )
        compose.waitForIdle()
        assertSame(before, tops())
    }

    @Test
    fun `an oxygen error moves no field at 1x`() = assertFieldsKept(1f)

    @Test
    fun `an oxygen error moves no field at 2x`() = assertFieldsKept(2f)

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `an oxygen error moves no field in German at 1x`() = assertFieldsKept(1f)

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `an oxygen error moves no field in German at 2x on a narrow screen`() = assertFieldsKept(2f)

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `an oxygen error moves no field at 2x on a narrow screen`() = assertFieldsKept(2f)

    @Test
    fun `the settings card keeps its place across the answer's states`() {
        state = ToolsUiState(loading = true, inputs = valid)
        show(1f)
        val settings = { compose.onNodeWithTag(GasSettingsTag).getUnclippedBoundsInRoot().top.value }
        val loading = settings()
        listOf(
            ToolsUiState(loading = false, inputs = valid),
            ToolsUiState(loading = false, inputs = valid, storeError = "boom"),
            ToolsUiState(loading = false, inputs = valid.copy(o2 = "abc"), gasError = ToolsError.INVALID_INPUT),
            ToolsUiState(loading = false, inputs = valid.copy(o2 = "10"), gasError = ToolsError.GAS_NOT_BREATHABLE),
        ).forEach {
            state = it
            compose.waitForIdle()
            assertEquals("settings top", loading, settings(), ToleranceDp)
        }
    }

    @Test
    fun `settings sits above the answer`() {
        show(1f)
        val t = tops()
        val s = t.getValue("settings")
        val a = t.getValue("answer")
        assertTrue("settings top $s < answer top $a", s < a)
    }
}
