package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `Tile` (K6a, row 5): a 16 dp inset card; a clickable tile is one button target. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class TileTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a clickable tile is one button target and clicks`() {
        var clicks = 0
        render {
            Tile(onClick = { clicks += 1 }) {
                Text("Dive details")
            }
        }

        compose.onNodeWithText("Dive details")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a tile insets its content by 16 dp`() {
        render {
            Tile(Modifier.testTag("tile")) { Text("Content") }
        }

        val tile = compose.onNodeWithTag("tile").getBoundsInRoot()
        val content = compose.onNodeWithText("Content").getBoundsInRoot()
        assertEquals(Spacing.s4.value, (content.left - tile.left).value, 0.5f)
        assertEquals(Spacing.s4.value, (content.top - tile.top).value, 0.5f)
    }

    @Test
    fun `a plain tile is not a control`() {
        render { Tile { Text("Content") } }

        compose.onNodeWithText("Content")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
    }

    private fun render(content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.padding(14.dp)) { content() }
                }
            }
        }
    }
}
