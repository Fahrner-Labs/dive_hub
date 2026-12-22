package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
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

/** Tile states from the kit sheet (K6a, row 5): the default surface and a loading tile with skeleton bars. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class TileScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `tile states in light`() {
        render(darkTheme = false) { TileSpecimen() }
        compose.onNodeWithContentDescription("Loading…").assertExists()
        capture("tile_states_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `tile states in dark`() {
        render(darkTheme = true) { TileSpecimen() }
        capture("tile_states_dark.png")
    }

    @Composable
    private fun TileSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = Spacing.s4),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Default", style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Tile {
                Text("Tile", style = DiveHubText.section)
                Text(
                    "Radius 20 dp, soft shadow, 16 dp padding.",
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("Loading", style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Tile(Modifier.semantics { contentDescription = "Loading…" }) {
                Column(Modifier.padding(vertical = Spacing.s3)) {
                    SkeletonBar(Modifier.fillMaxWidth(0.62f))
                }
                ListRowSkeleton()
                ListRowSkeleton(showTopDivider = true)
                ListRowSkeleton(showTopDivider = true)
            }
        }
    }

    private fun render(darkTheme: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
