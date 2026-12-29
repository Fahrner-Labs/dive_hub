package dev.divehub.android.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-1054: a wrapped Remove button inside its card ([InsetBlock], as on Gas plan and Lead estimate) shows its whole
 * focus ring. The ring sits 2 to 4 dp outside the button's look; the look starts on the card's edge, so the card must
 * not clip it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
class RemovableHeaderFocusScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a focused wrapped Remove button keeps the start side of its focus ring`() {
        var focusColor = 0
        lateinit var inputMode: InputModeManager
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                inputMode = LocalInputModeManager.current
                focusColor = DiveHubColors.focus.toArgb()
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    // Room around the card so a ring outside it is part of the capture.
                    Box(Modifier.width(220.dp).testTag("specimen").background(androidx.compose.ui.graphics.Color.White).padding(8.dp)) {
                        InsetBlock {
                            RemovableHeader(title = "Tiefe 1", onRemove = {}, onClickLabel = "Tiefe 1 entfernen")
                        }
                    }
                }
            }
        }
        // Keyboard focus on the button.
        // A keyboard user: focus exists outside touch mode.
        compose.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithText("Entfernen").requestFocus()
        compose.waitForIdle()

        compose.onNode(hasClickAction()).assertIsFocused()
        val density = compose.density
        val specimen = compose.onNodeWithTag("specimen")
        val button = compose.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        specimen.captureRoboImage("src/test/screenshots/removable_header_focus_narrow_2x_de.png")
        val image = specimen.captureToImage()
        val x = with(density) { (button.left + 1.dp).roundToPx() } // middle of the ring's 2 dp stroke, 2 to 4 dp left of the look
        val y = with(density) { ((button.top + button.bottom) / 2).roundToPx() }
        assertEquals("ring pixel left of the button", focusColor, image.asAndroidBitmap().getPixel(x, y))
    }
}
