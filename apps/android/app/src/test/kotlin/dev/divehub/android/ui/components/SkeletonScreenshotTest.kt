package dev.divehub.android.ui.components

import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit's skeleton (K6c, row 16): real labels, flat bars in the final layout, light, dark and narrow German. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SkeletonScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun stillBars() {
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
    }

    @After
    fun restoreMotion() {
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun `the skeleton in light`() {
        render(darkTheme = false, german = false)
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithTag("skeleton_bars").assertIsDisplayed()
        capture("skeleton_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the skeleton in dark`() {
        render(darkTheme = true, german = false)
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithTag("skeleton_bars").assertIsDisplayed()
        capture("skeleton_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the skeleton at 320 dp and 200 percent in German`() {
        render(darkTheme = false, german = true, fontScale = 2f)
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithTag("skeleton_bars").assertIsDisplayed()
        capture("skeleton_narrow_2x_de_light.png")
    }

    private fun render(darkTheme: Boolean, german: Boolean, fontScale: Float? = null) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        SkeletonSpecimen(german)
                    }
                }
            }
        }
    }

    @Composable
    private fun SkeletonSpecimen(german: Boolean) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(Spacing.s4),
            shape = RoundedCornerShape(Radius.tile),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier.padding(Spacing.s4),
                verticalArrangement = Arrangement.spacedBy(Spacing.s3),
            ) {
                Text(if (german) "Logbuch" else "Logbook", style = DiveHubText.section)
                Skeleton(
                    loading = true,
                    skeleton = {
                        Column(
                            Modifier.testTag("skeleton_bars").fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                        ) {
                            SkeletonBar(Modifier.fillMaxWidth(0.8f))
                            SkeletonBar(Modifier.fillMaxWidth(0.55f))
                            SkeletonBar(Modifier.fillMaxWidth(0.68f))
                        }
                    },
                )
                Text(
                    if (german) {
                        "Beschriftungen bleiben echter Text, Werte sind graue Blöcke. Keine Ziffern beim Laden."
                    } else {
                        "Labels stay real text, values are grey blocks. No digits while loading."
                    },
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
