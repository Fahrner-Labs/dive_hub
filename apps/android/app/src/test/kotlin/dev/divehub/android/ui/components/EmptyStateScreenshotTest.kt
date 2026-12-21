package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit's empty state (K6c, row 17): says why and names the one next action, light, dark and narrow German. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class EmptyStateScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an empty state in light`() {
        render(darkTheme = false, german = false)

        compose.onNodeWithText("No dives yet").assertIsDisplayed()
        compose.onNodeWithText("Add a dive").assertIsDisplayed()
        capture("empty_state_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `an empty state in dark`() {
        render(darkTheme = true, german = false)

        compose.onNodeWithText("No dives yet").assertIsDisplayed()
        compose.onNodeWithText("Add a dive").assertIsDisplayed()
        capture("empty_state_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `an empty state at 320 dp and 200 percent in German`() {
        render(darkTheme = false, german = true, fontScale = 2f)

        compose.onNodeWithText("Noch keine Tauchgänge").assertIsDisplayed()
        compose.onNodeWithText("Tauchgang hinzufügen").assertIsDisplayed()
        capture("empty_state_narrow_2x_de_light.png")
    }

    private fun render(darkTheme: Boolean, german: Boolean, fontScale: Float? = null) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        EmptyStateContent(german)
                    }
                }
            }
        }
    }

    @Composable
    private fun EmptyStateContent(german: Boolean) {
        EmptyState(
            title = if (german) "Noch keine Tauchgänge" else "No dives yet",
            message = if (german) {
                "Trage deinen ersten Tauchgang ein, dann erscheint er hier."
            } else {
                "Log your first dive to see it here."
            },
            action = {
                Button(
                    if (german) "Tauchgang hinzufügen" else "Add a dive",
                    onClick = {},
                    icon = R.drawable.ic_plus,
                )
            },
        )
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
