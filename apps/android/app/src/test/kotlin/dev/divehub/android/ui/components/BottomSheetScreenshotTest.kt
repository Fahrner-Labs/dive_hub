package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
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
 * Every BottomSheet state from the kit sheet (K8, row 9): the action menu, the search sheet with its status line and
 * way on, the loading skeleton rows, light and dark, and at 320 dp / 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class BottomSheetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `bottom sheet default in light`() {
        render(darkTheme = false) { ActionSheet() }
        compose.waitForIdle()
        capture("bottom_sheet_default_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `bottom sheet default in dark`() {
        render(darkTheme = true) { ActionSheet() }
        compose.waitForIdle()
        capture("bottom_sheet_default_dark.png")
    }

    @Test
    fun `bottom sheet search no match in light`() {
        val focus = MutableInteractionSource()
        render(darkTheme = false) { SearchSheet(focus) }
        compose.runOnIdle { focus.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("bottom_sheet_search_light.png")
    }

    @Test
    fun `bottom sheet loading in light`() {
        render(darkTheme = false) {
            BottomSheet(onDismissRequest = {}, loading = true) {}
        }
        compose.mainClock.advanceTimeBy(151)
        compose.waitForIdle()
        capture("bottom_sheet_loading_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `bottom sheet at 320 dp and 200 percent in German`() {
        render(darkTheme = false) {
            BottomSheet(onDismissRequest = {}) {
                BottomSheetRow("Foto hinzufügen", onClick = {}, icon = R.drawable.ic_plus)
                BottomSheetRow("Tauchgang bearbeiten", onClick = {}, icon = R.drawable.ic_pencil)
                BottomSheetRow("Profil exportieren", onClick = {}, icon = R.drawable.ic_download)
                BottomSheetRow("Teilen", onClick = {}, icon = R.drawable.ic_chevron_right)
            }
        }
        compose.waitForIdle()
        capture("bottom_sheet_narrow_2x_de_light.png")
    }

    @Test
    fun `bottom sheet action row in focus in light`() {
        val focus = MutableInteractionSource()
        render(darkTheme = false) { ActionSheet(rowSource = focus) }
        compose.runOnIdle { focus.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("bottom_sheet_row_focus_light.png")
    }

    @Test
    fun `bottom sheet action row pressed in light`() {
        val pressed = MutableInteractionSource()
        render(darkTheme = false) { ActionSheet(rowSource = pressed) }
        compose.runOnIdle { pressed.tryEmit(PressInteraction.Press(Offset.Zero)) }
        compose.waitForIdle()
        capture("bottom_sheet_row_pressed_light.png")
    }

    @Test
    fun `bottom sheet row with a supporting line in light`() {
        render(darkTheme = false) {
            BottomSheet(onDismissRequest = {}) {
                BottomSheetRow("Settings", onClick = {}, icon = R.drawable.ic_settings)
                BottomSheetRow(
                    text = "Sign out",
                    onClick = {},
                    icon = R.drawable.ic_log_out,
                    subtitle = "2 changes not synced. You are asked first.",
                )
            }
        }
        compose.waitForIdle()
        capture("bottom_sheet_supporting_light.png")
    }

    @Composable
    private fun ActionSheet(rowSource: MutableInteractionSource? = null) {
        val defaultSource = remember { MutableInteractionSource() }
        BottomSheet(onDismissRequest = {}) {
            BottomSheetRow("Add photo", onClick = {}, icon = R.drawable.ic_plus)
            BottomSheetRow(
                "Edit dive",
                onClick = {},
                icon = R.drawable.ic_pencil,
                interactionSource = rowSource ?: defaultSource,
            )
            BottomSheetRow("Export profile", onClick = {}, icon = R.drawable.ic_download)
            BottomSheetRow("Share", onClick = {}, icon = R.drawable.ic_chevron_right)
        }
    }

    @Composable
    private fun SearchSheet(focus: MutableInteractionSource) {
        BottomSheet(onDismissRequest = {}) {
            SearchField(
                value = "Atlantis",
                onValueChange = {},
                label = "Search a site",
                interactionSource = focus,
            )
            Spacer(Modifier.height(Spacing.s2))
            Text(
                "No match.",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.s2))
            BottomSheetRow("Add it as a new site", onClick = {}, icon = R.drawable.ic_plus)
        }
    }

    private fun render(darkTheme: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onNode(isDialog()).captureRoboImage("src/test/screenshots/$name")
    }
}
