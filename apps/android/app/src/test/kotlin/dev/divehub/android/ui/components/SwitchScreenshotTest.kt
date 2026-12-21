package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubColors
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
 * Switch states from the kit sheet (K6b, row 13): on, off, pressed, focus, disabled and the failed change as a danger
 * notice; light, dark and 320 dp at 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SwitchScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `switch states and the failed change in light`() {
        val pressed = MutableInteractionSource()
        val focused = MutableInteractionSource()
        render(darkTheme = false) { SwitchSpecimen(pressed, focused) }
        emitStates(pressed, focused)
        compose.onNodeWithText("Could not save the setting.").assertExists()
        capture("switch_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `switch states and the failed change in dark`() {
        val pressed = MutableInteractionSource()
        val focused = MutableInteractionSource()
        render(darkTheme = true) { SwitchSpecimen(pressed, focused) }
        emitStates(pressed, focused)
        compose.onNodeWithText("Could not save the setting.").assertExists()
        capture("switch_states_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h1080dp-xxhdpi")
    fun `switch at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) { NarrowGermanSpecimen() }
        compose.onAllNodesWithText("Bei 80 % benachrichtigen").onFirst().assertExists()
        capture("switch_narrow_2x_de_light.png")
    }

    private fun emitStates(pressed: MutableInteractionSource, focused: MutableInteractionSource) {
        compose.runOnIdle {
            pressed.tryEmit(PressInteraction.Press(Offset.Zero))
            focused.tryEmit(FocusInteraction.Focus())
        }
        compose.waitForIdle()
    }

    @Composable
    private fun SwitchSpecimen(pressed: MutableInteractionSource, focused: MutableInteractionSource) {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("switches"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Caption("Switch: on, off, pressed, focus, disabled")
            SwitchRow("Notify at 80 %", "On", checked = true, onCheckedChange = {})
            SwitchRow("Notify at 80 %", "Off", checked = false, onCheckedChange = {})
            SwitchRow(
                "Notify at 80 %",
                "Pressed",
                checked = true,
                onCheckedChange = {},
                interactionSource = pressed,
            )
            SwitchRow(
                "Notify at 80 %",
                "Focus",
                checked = true,
                onCheckedChange = {},
                interactionSource = focused,
            )
            SwitchRow(
                "Notify at 80 %",
                "Disabled · Choose a limit first.",
                checked = true,
                onCheckedChange = {},
                enabled = false,
            )
            Spacer(Modifier.height(Spacing.s2))
            Notice(
                text = "The switch went back. Check the connection.",
                level = NoticeLevel.Danger,
                title = "Could not save the setting.",
                announce = true,
            )
        }
    }

    @Composable
    private fun NarrowGermanSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("switches"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Caption("Schalter")
            SwitchRow(
                "Bei 80 % benachrichtigen",
                "An",
                checked = true,
                onCheckedChange = {},
            )
            SwitchRow(
                "Bei 80 % benachrichtigen",
                "Aus",
                checked = false,
                onCheckedChange = {},
            )
            SwitchRow(
                "Bei 80 % benachrichtigen",
                "Deaktiviert · Zuerst ein Limit wählen.",
                checked = true,
                onCheckedChange = {},
                enabled = false,
            )
            Spacer(Modifier.height(Spacing.s2))
            Notice(
                text = "Der Schalter ist zurückgesprungen. Prüfe die Verbindung.",
                level = NoticeLevel.Danger,
                title = "Einstellung konnte nicht gespeichert werden.",
                announce = true,
            )
        }
    }

    @Composable
    private fun SwitchRow(
        label: String,
        supporting: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        enabled: Boolean = true,
        interactionSource: MutableInteractionSource? = null,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(end = Spacing.s2),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = DiveHubText.label,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else DiveHubColors.disabledFg,
                )
                Text(
                    supporting,
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (interactionSource != null) {
                Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled, interactionSource = interactionSource)
            } else {
                Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
            }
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
        compose.onNodeWithTag("switches").captureRoboImage("src/test/screenshots/$name")
    }
}
