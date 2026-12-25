package dev.divehub.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ListRow states from the kit sheet (K6a, row 12): DiveRow default, pressed and focus; SettingsRow enabled and disabled;
 * the skeleton and inline error rows; and the 320 dp / 200 % German row, light and dark.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ListRowScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `list row states in light`() {
        val pressed = MutableInteractionSource()
        val focused = MutableInteractionSource()
        render(darkTheme = false) { ListRowSpecimen(pressed, focused) }
        emitStates(pressed, focused)
        compose.onNodeWithText("Blue Hole").assertExists()
        capture("list_row_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `list row states in dark`() {
        val pressed = MutableInteractionSource()
        val focused = MutableInteractionSource()
        render(darkTheme = true) { ListRowSpecimen(pressed, focused) }
        emitStates(pressed, focused)
        capture("list_row_states_dark.png")
    }

    @Test
    fun `list row loading and error in light`() {
        render(darkTheme = false) { ListRowFeedbackSpecimen() }
        capture("list_row_feedback_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `list row loading and error in dark`() {
        render(darkTheme = true) { ListRowFeedbackSpecimen() }
        capture("list_row_feedback_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `list rows at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) { NarrowGermanSpecimen() }
        capture("list_row_narrow_2x_de_light.png")
    }

    @Test
    fun `grouped settings tile with a status line and disabled row in light`() {
        render(darkTheme = false) { SettingsTileSpecimen() }
        capture("list_row_settings_tile_light.png")
    }

    private fun emitStates(pressed: MutableInteractionSource, focused: MutableInteractionSource) {
        compose.runOnIdle {
            pressed.tryEmit(PressInteraction.Press(Offset.Zero))
            focused.tryEmit(FocusInteraction.Focus())
        }
        compose.waitForIdle()
    }

    @Composable
    private fun ListRowSpecimen(pressed: MutableInteractionSource, focused: MutableInteractionSource) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Caption("Dive rows: default, pressed, focus")
            Tile {
                DiveRow(
                    title = "Blue Hole",
                    depth = "32.4",
                    depthUnit = "m",
                    duration = "48 min",
                    facts = listOf("Dahab", "12 May"),
                    leading = { RowNumber("46") },
                    avatars = { ParticipantStack() },
                    footer = { SketchStandIn() },
                    onClick = {},
                )
                DiveRow(
                    title = "House Reef",
                    depth = "18.0",
                    depthUnit = "m",
                    duration = "52 min",
                    facts = listOf("Marsa Alam", "9 May"),
                    leading = { RowNumber("45") },
                    showTopDivider = true,
                    interactionSource = pressed,
                    onClick = {},
                )
                DiveRow(
                    title = "Sha’ab Abu Nuhas",
                    depth = "26.2",
                    depthUnit = "m",
                    duration = "41 min",
                    facts = listOf("Hurghada", "2 May"),
                    leading = { RowNumber("44") },
                    showTopDivider = true,
                    interactionSource = focused,
                    onClick = {},
                )
            }
            Caption("Settings rows: enabled, disabled with reason")
            Tile {
                SettingsRow(
                    title = "Dive limits",
                    subtitle = "Depth 40 m, no decompression",
                    icon = R.drawable.ic_shield_check,
                    onClick = {},
                )
                SettingsRow(
                    title = "Language",
                    subtitle = "English",
                    icon = R.drawable.ic_globe,
                    showTopDivider = true,
                    onClick = {},
                )
                SettingsRow(
                    title = "Export data",
                    subtitle = "CSV",
                    icon = R.drawable.ic_download,
                    enabled = false,
                    disabledReason = "Needs a connection.",
                    showTopDivider = true,
                    onClick = {},
                )
            }
        }
    }

    @Composable
    private fun SettingsTileSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Caption("Settings tile: status content, chevron, hairline and disabled reason")
            SettingsTile {
                SettingsRow(
                    title = "Instance",
                    subtitle = "https://dive.example",
                    icon = R.drawable.ic_globe,
                    showChevron = true,
                    onClick = {},
                ) {
                    Text("Connected", style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingsRow(
                    title = "Sync now",
                    icon = R.drawable.ic_refresh_cw,
                    enabled = false,
                    dimmed = true,
                    disabledReason = "Needs a connection.",
                    showChevron = false,
                    showTopDivider = true,
                    onClick = {},
                )
                SettingsRow(
                    title = "Polling interval",
                    subtitle = "Every 15 min",
                    icon = R.drawable.ic_clock,
                    showChevron = true,
                    showTopDivider = true,
                    onClick = {},
                )
            }
        }
    }

    @Composable
    private fun ListRowFeedbackSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Caption("Loading rows")
            Tile(Modifier.semantics { contentDescription = "Loading…" }) {
                ListRowSkeleton()
                ListRowSkeleton(showTopDivider = true)
                ListRowSkeleton(showTopDivider = true)
            }
            Caption("Inline error row")
            Tile {
                ListRowError(
                    message = "Dives could not be loaded.",
                    retry = "Try again",
                    onRetry = {},
                )
            }
        }
    }

    @Composable
    private fun NarrowGermanSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Tile {
                DiveRow(
                    title = "Sha’ab Abu Nuhas, Wrack der Carnatic, Nordwand",
                    depth = "38,2",
                    depthUnit = "m",
                    duration = "52 min",
                    facts = listOf("Sa. 12. Dez., 09:41", "EAN32", "Keine Aufnahme"),
                    leading = { RowNumber("46") },
                    avatars = { ParticipantStack() },
                    footer = { SketchStandIn() },
                    onClick = {},
                )
            }
            Tile {
                SettingsRow(
                    title = "Daten exportieren",
                    subtitle = "CSV",
                    icon = R.drawable.ic_download,
                    enabled = false,
                    disabledReason = "Benötigt eine Verbindung.",
                    onClick = {},
                )
            }
        }
    }

    @Composable
    private fun Caption(text: String) {
        Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    @Composable
    private fun RowNumber(text: String) {
        Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    @Composable
    private fun SketchStandIn() {
        Box(
            Modifier
                .height(26.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.control))
                .background(DiveHubColors.data.copy(alpha = 0.14f)),
        )
    }

    @Composable
    private fun ParticipantStack() {
        // The circle grows with the font scale, as the Logbook's avatar does, so scaled initials never clip at 200 %.
        val size = 26.dp * LocalDensity.current.fontScale
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("MT", "JK").forEach { initials ->
                Box(
                    Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials, style = DiveHubText.metaStrong, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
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
