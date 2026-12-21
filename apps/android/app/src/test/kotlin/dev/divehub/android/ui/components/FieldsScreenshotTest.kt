package dev.divehub.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every field state from the kit sheet (K8, row 7): default, filled, focus, number with unit and help, error, disabled
 * with its reason, password eye, search loading and search default, light and dark, and at 320 dp / 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class FieldsScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `field states in light`() {
        val focus = MutableInteractionSource()
        render(darkTheme = false) { FieldsSpecimen(focus) }
        compose.runOnIdle { focus.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("fields_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `field states in dark`() {
        val focus = MutableInteractionSource()
        render(darkTheme = true) { FieldsSpecimen(focus) }
        compose.runOnIdle { focus.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("fields_states_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `field states at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) { NarrowFieldsSpecimen() }
        capture("fields_states_narrow_2x_de_light.png")
    }

    @Composable
    private fun FieldsSpecimen(focus: MutableInteractionSource) {
        FieldTile {
            TextField("", {}, "Dive site", placeholder = "Search a site")
            TextField("Blue Hole", {}, "Dive site")
            TextField("Blue Hole", {}, "Dive site", interactionSource = focus)
            NumberField("42", {}, "Max depth", "m", help = "Metres, 0 to 100.")
            NumberField("140", {}, "Max depth", "m", error = "Depth must be between 0 and 100 m.")
            TextField(
                "Blue Hole",
                {},
                "Dive site",
                enabled = false,
                disabledReason = "Locked while the dive is synced.",
            )
            PasswordField("secret", {}, "Password field", visible = false, onToggleVisibility = {})
            SearchField("", {}, "Search field", placeholder = "Search a site", searching = true)
            SearchField("Blue", {}, "Search field")
        }
    }

    @Composable
    private fun NarrowFieldsSpecimen() {
        FieldTile {
            TextField("", {}, "Tauchplatz", placeholder = "Tauchplatz suchen")
            NumberField("140", {}, "Maximale Tiefe", "m", error = "Die Tiefe muss zwischen 0 und 100 m liegen.")
            TextField(
                "Blue Hole",
                {},
                "Tauchplatz",
                enabled = false,
                disabledReason = "Gesperrt, solange der Tauchgang synchronisiert wird.",
            )
            PasswordField("secret", {}, "Passwortfeld", visible = false, onToggleVisibility = {})
            SearchField("", {}, "Suchfeld", placeholder = "Tauchplatz suchen", searching = true)
        }
    }

    @Composable
    private fun FieldTile(content: @Composable () -> Unit) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(Spacing.s3)
                .clip(RoundedCornerShape(Radius.tile))
                .background(MaterialTheme.colorScheme.surface)
                .padding(Spacing.s4),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) { content() }
        }
    }

    private fun render(darkTheme: Boolean, fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
