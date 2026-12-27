package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FAH-988: a skeleton row stands where its loaded three-line [SettingsRow] stands, so nothing shifts on arrival. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SettingsRowSkeletonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the skeleton row matches the loaded row at 1x`() = assertMatches(1f)

    @Test
    fun `the skeleton row matches the loaded row at 2x`() = assertMatches(2f)

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the skeleton row matches the loaded row in German at 2x`() = assertMatches(2f)

    private fun assertMatches(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                DiveHubTheme {
                    Column {
                        Box(Modifier.testTag("real")) {
                            SettingsRow(
                                title = "Blue Hole",
                                subtitle = "Dahab, Egypt",
                                icon = R.drawable.ic_map_pin,
                                showChevron = false,
                                content = { Text("12 dives", style = DiveHubText.meta) },
                            )
                        }
                        Box(Modifier.fillMaxWidth().testTag("skeleton")) {
                            SettingsRowSkeleton(icon = R.drawable.ic_map_pin)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val real = compose.onNodeWithTag("real").getBoundsInRoot()
        val skeleton = compose.onNodeWithTag("skeleton").getBoundsInRoot()
        assertEquals("row height", (real.bottom - real.top).value, (skeleton.bottom - skeleton.top).value, 0.5f)

        val realIcon = compose.onNodeWithTag(SettingsRowLeadIconTag, useUnmergedTree = true).getBoundsInRoot()
        val skeletonIcon = compose.onNodeWithTag(SettingsRowSkeletonIconTag, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("icon top in row", (realIcon.top - real.top).value, (skeletonIcon.top - skeleton.top).value, 0.5f)
        assertEquals("icon left in row", (realIcon.left - real.left).value, (skeletonIcon.left - skeleton.left).value, 0.5f)
    }
}
