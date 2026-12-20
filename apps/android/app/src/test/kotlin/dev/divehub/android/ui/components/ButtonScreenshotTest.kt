package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Spacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every Button state from the kit sheet (K3): the four variants in default, disabled with a reason and pending, the
 * small size, and the focus ring and pressed state, light and dark.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ButtonScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `button variants and states in light`() {
        render(darkTheme = false) { ButtonGrid() }
        capture("button_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `button variants and states in dark`() {
        render(darkTheme = true) { ButtonGrid() }
        capture("button_states_dark.png")
    }

    @Test
    fun `a focused button shows the ring in light`() {
        val source = MutableInteractionSource()
        render(darkTheme = false) {
            Column(Modifier.padding(Spacing.s4)) {
                Button("Save dive", {}, interactionSource = source)
            }
        }
        compose.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("button_focus_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `a focused button shows the ring in dark`() {
        val source = MutableInteractionSource()
        render(darkTheme = true) {
            Column(Modifier.padding(Spacing.s4)) {
                Button("Save dive", {}, interactionSource = source)
            }
        }
        compose.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("button_focus_dark.png")
    }

    @Test
    fun `a pressed button scales and overlays in light`() {
        render(darkTheme = false) {
            Column(Modifier.padding(Spacing.s4)) {
                Button("Save dive", {})
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Save dive").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(150)
        capture("button_pressed_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `a pressed button scales and overlays in dark`() {
        render(darkTheme = true) {
            Column(Modifier.padding(Spacing.s4)) {
                Button("Save dive", {})
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Save dive").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(150)
        capture("button_pressed_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `button states at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) {
            Column(
                Modifier.padding(Spacing.s3),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                Button("Tauchgang speichern", {}, pending = true)
                Button("Abbrechen", {}, variant = ButtonVariant.Secondary)
                Button("Jetzt nicht", {}, variant = ButtonVariant.Quiet, expanded = false)
                Button(
                    "Tauchgang löschen",
                    {},
                    variant = ButtonVariant.Danger,
                    enabled = false,
                    disabledReason = "Zuerst eine Tiefe eintragen.",
                )
                Button("Hinzufügen", {}, small = true)
            }
        }
        capture("button_states_narrow_2x_de_light.png")
    }

    @Composable
    private fun ButtonGrid() {
        Column(
            Modifier.padding(Spacing.s4),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            VariantRow("Primary", ButtonVariant.Primary, "Save", R.drawable.ic_plus)
            VariantRow("Secondary", ButtonVariant.Secondary, "Cancel")
            VariantRow("Quiet", ButtonVariant.Quiet, "Not now")
            VariantRow("Danger", ButtonVariant.Danger, "Delete")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Button("Add", {}, small = true)
                Button("Add", {}, small = true, enabled = false, disabledReason = null)
                Button("Add", {}, small = true, pending = true)
            }
        }
    }

    @Composable
    private fun VariantRow(name: String, variant: ButtonVariant, label: String, icon: Int? = null) {
        Text(name, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            Modifier.width(380.dp),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Button(label, {}, variant = variant, icon = icon)
            Button(label, {}, variant = variant, enabled = false, disabledReason = "Add a depth first.")
            Button(label, {}, variant = variant, pending = true)
        }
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
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
