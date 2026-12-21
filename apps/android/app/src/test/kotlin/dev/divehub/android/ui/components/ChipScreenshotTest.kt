package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Chip and segment states from the kit sheet (K6b, row 11): off, on with a check mark, pressed, focus and disabled;
 * the segment default and focus rings; light, dark and 320 dp at 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ChipScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `chip and segment states in light`() {
        val pressed = MutableInteractionSource()
        val focused = MutableInteractionSource()
        render(darkTheme = false) { ChipSpecimen(pressed, focused) }
        emitStates(pressed, focused)
        compose.onNodeWithText("Deep dives").assertExists()
        capture("chips_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `chip and segment states in dark`() {
        val pressed = MutableInteractionSource()
        val focused = MutableInteractionSource()
        render(darkTheme = true) { ChipSpecimen(pressed, focused) }
        emitStates(pressed, focused)
        compose.onNodeWithText("Deep dives").assertExists()
        capture("chips_states_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h1080dp-xxhdpi")
    fun `chip and segment at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) { NarrowGermanSpecimen() }
        compose.onNodeWithText("Tieftauchgänge\u00A012").assertExists()
        capture("chips_narrow_2x_de_light.png")
    }

    private fun emitStates(pressed: MutableInteractionSource, focused: MutableInteractionSource) {
        compose.runOnIdle {
            pressed.tryEmit(PressInteraction.Press(Offset.Zero))
            focused.tryEmit(FocusInteraction.Focus())
        }
        compose.waitForIdle()
        compose.onNodeWithText("Divers").performTouchInput { down(center) }
        compose.onAllNodesWithText("Buddies").onLast().requestFocus()
        compose.waitForIdle()
    }

    @Composable
    private fun ChipSpecimen(
        pressed: MutableInteractionSource,
        focused: MutableInteractionSource,
    ) {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("chips"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Caption("Chips: off, on, pressed, focus, disabled")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                FilterChip("Night dives", selected = false, onClick = {})
                FilterChip("Deep dives", selected = true, onClick = {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                FilterChip("Night dives", selected = false, onClick = {}, interactionSource = pressed)
                FilterChip("Deep dives", selected = true, count = 12, onClick = {}, interactionSource = focused)
                FilterChip("Wreck", selected = false, count = 0, enabled = false, onClick = {})
            }
            Spacer(Modifier.height(Spacing.s1))
            Caption("Segment: default, focus, pressed")
            Segment(options = listOf("Mine", "Buddies"), selectedIndex = 0, onSelect = {})
            Segment(options = listOf("Mine", "Buddies"), selectedIndex = 1, onSelect = {})
            Segment(options = listOf("Dives", "Divers"), selectedIndex = 0, onSelect = {})
        }
    }

    @Composable
    private fun NarrowGermanSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("chips"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Caption("Chips")
            FilterChip("Nachttauchgänge", selected = false, onClick = {})
            FilterChip("Tieftauchgänge", selected = true, count = 12, onClick = {})
            FilterChip("Wrack", selected = false, count = 0, enabled = false, onClick = {})
            Spacer(Modifier.height(Spacing.s1))
            Caption("Segment")
            Segment(options = listOf("Meine", "Partner"), selectedIndex = 0, onSelect = {})
        }
    }

    @Composable
    private fun Caption(text: String) {
        Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    private fun render(darkTheme: Boolean, fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        content()
                    }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onNodeWithTag("chips").captureRoboImage("src/test/screenshots/$name")
    }
}
