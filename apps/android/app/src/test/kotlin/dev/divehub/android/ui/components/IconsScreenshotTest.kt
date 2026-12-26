package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every Lucide drawable as Android renders it through [DiveHubIcon], light and dark (K2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class IconsScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `all icons in light`() {
        render(darkTheme = false)
        capture("icons_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `all icons in dark`() {
        render(darkTheme = true)
        capture("icons_dark.png")
    }

    private fun render(darkTheme: Boolean) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    IconGrid()
                }
            }
        }
    }

    @Composable
    private fun IconGrid() {
        Column(
            Modifier.fillMaxSize().padding(12.dp).testTag("icons"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ICONS.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { (label, icon) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            DiveHubIcon(icon)
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onNodeWithTag("icons").captureRoboImage("src/test/screenshots/$name")
    }

    private companion object {
        val ICONS = listOf(
            "house" to R.drawable.ic_house,
            "book" to R.drawable.ic_book,
            "wrench" to R.drawable.ic_wrench,
            "backpack" to R.drawable.ic_backpack,
            "settings" to R.drawable.ic_settings,
            "chevron-left" to R.drawable.ic_chevron_left,
            "ellipsis-vertical" to R.drawable.ic_ellipsis_vertical,
            "chevron-right" to R.drawable.ic_chevron_right,
            "arrow-down-to-line" to R.drawable.ic_arrow_down_to_line,
            "clock" to R.drawable.ic_clock,
            "thermometer" to R.drawable.ic_thermometer,
            "user" to R.drawable.ic_user,
            "bell" to R.drawable.ic_bell,
            "ruler" to R.drawable.ic_ruler,
            "shield-check" to R.drawable.ic_shield_check,
            "download" to R.drawable.ic_download,
            "moon" to R.drawable.ic_moon,
            "globe" to R.drawable.ic_globe,
            "triangle-alert" to R.drawable.ic_triangle_alert,
            "plus" to R.drawable.ic_plus,
            "map-pin" to R.drawable.ic_map_pin,
            "store" to R.drawable.ic_store,
            "info" to R.drawable.ic_info,
            "circle-check" to R.drawable.ic_circle_check,
            "octagon-alert" to R.drawable.ic_octagon_alert,
            "waves-horizontal" to R.drawable.ic_waves_horizontal,
            "funnel" to R.drawable.ic_funnel,
            "camera" to R.drawable.ic_camera,
            "image" to R.drawable.ic_image,
            "flashlight" to R.drawable.ic_flashlight,
            "flashlight-off" to R.drawable.ic_flashlight_off,
            "pencil" to R.drawable.ic_pencil,
            "check" to R.drawable.ic_check,
            "x" to R.drawable.ic_x,
            "chevron-down" to R.drawable.ic_chevron_down,
            "log-out" to R.drawable.ic_log_out,
            "search" to R.drawable.ic_search,
            "eye" to R.drawable.ic_eye,
            "eye-off" to R.drawable.ic_eye_off,
            "circle-alert" to R.drawable.ic_circle_alert,
            "qr-code" to R.drawable.ic_qr_code,
            "file-text" to R.drawable.ic_file_text,
            "bug" to R.drawable.ic_bug,
            "gauge" to R.drawable.ic_gauge,
            "clipboard-list" to R.drawable.ic_clipboard_list,
            "weight" to R.drawable.ic_weight,
            "activity" to R.drawable.ic_activity,
            "server" to R.drawable.ic_server,
            "trash" to R.drawable.ic_trash,
            "external-link" to R.drawable.ic_external_link,
            "list-checks" to R.drawable.ic_list_checks,
            "bell-off" to R.drawable.ic_bell_off,
            "flag" to R.drawable.ic_flag,
            "share-2" to R.drawable.ic_share_2,
            "calendar" to R.drawable.ic_calendar,
            "user-plus" to R.drawable.ic_user_plus,
            "minus" to R.drawable.ic_minus,
            "arrow-right" to R.drawable.ic_arrow_right,
        )
    }
}
