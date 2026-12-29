package dev.divehub.android.ui.tools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.QuietButtonStartInset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FAH-1049: a wrapped Remove button starts under the title's start edge, close below it; one line is unchanged. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
class RemovableHeaderLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(fontScale: Float, title: String, widthDp: Int = 280) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    Box(Modifier.width(widthDp.dp)) {
                        RemovableHeader(title = title, onRemove = {}, onClickLabel = "Tiefe 1 entfernen")
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `a wrapped button puts its icon on the title's start edge and sits close below it`() {
        show(fontScale = 2f, title = "Tiefe 1", widthDp = 180)
        val title = compose.onNodeWithText("Tiefe 1").getUnclippedBoundsInRoot()
        val button = compose.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        assertTrue("the button wrapped below the title", button.top >= title.bottom)
        assertEquals("icon left vs title left", title.left.value, (button.left + QuietButtonStartInset).value, 2f)
        assertTrue("gap ${(button.top - title.bottom)} within the row spacing", button.top - title.bottom <= Spacing.s2)
    }

    @Test
    fun `one line keeps the title left and the button right, centred`() {
        show(fontScale = 1f, title = "Tiefe 1")
        val title = compose.onNodeWithText("Tiefe 1").getUnclippedBoundsInRoot()
        val button = compose.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals("title at start", 0f, title.left.value, 0.5f)
        assertEquals("button at end", 280f, button.right.value, 0.5f)
        assertEquals("centred", (title.top + title.bottom).value / 2, (button.top + button.bottom).value / 2, 1f)
    }
}
