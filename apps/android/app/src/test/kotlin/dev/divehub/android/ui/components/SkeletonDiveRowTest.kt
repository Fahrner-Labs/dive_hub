package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.home.homeDive
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-995: a skeleton dive row is as tall as the loaded row it stands in for (title, facts line, profile sketch slot),
 * so the list does not jump when the dives arrive. Matched: a dive with one gas, a recording and no participants.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SkeletonDiveRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the skeleton dive row matches the loaded row at 1x`() = assertMatches(1f)

    @Test
    fun `the skeleton dive row matches the loaded row at 2x`() = assertMatches(2f)

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the skeleton dive row matches the loaded row in German at 2x`() = assertMatches(2f)

    private fun assertMatches(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                DiveHubTheme {
                    Column {
                        Box(Modifier.fillMaxWidth().testTag("real")) {
                            DiveListRow(
                                dive = homeDive(id = "d", number = 7, site = "Blue Hole"),
                                scaleM = 40.0,
                                providerName = { it },
                                profilePending = false,
                                locale = Locale.getDefault(),
                                imperial = false,
                                showTopDivider = false,
                                onOpen = {},
                            )
                        }
                        Box(Modifier.fillMaxWidth().testTag("skeleton")) { SkeletonDiveRow(0) }
                    }
                }
            }
        }
        compose.waitForIdle()
        val real = compose.onNodeWithTag("real").getBoundsInRoot()
        val skeleton = compose.onNodeWithTag("skeleton").getBoundsInRoot()
        assertEquals("row height", (real.bottom - real.top).value, (skeleton.bottom - skeleton.top).value, 0.5f)
    }
}
