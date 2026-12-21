package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `Switch` (K6b, row 13): a switch role, the on/off shape difference, a 48 dp target and disabled taps. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SwitchTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a switch toggles its checked state and announces it as a switch`() {
        var checked by mutableStateOf(false)
        render {
            Switch(checked = checked, onCheckedChange = { checked = it }, modifier = Modifier.notify())
        }

        compose.onNodeWithContentDescription("Notify")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performClick()
        compose.onNodeWithContentDescription("Notify")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test
    fun `a switch keeps a 48 dp target`() {
        render {
            Switch(checked = true, onCheckedChange = {}, modifier = Modifier.notify())
        }

        compose.onNodeWithContentDescription("Notify")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `a disabled switch ignores taps`() {
        var changes = 0
        render {
            Switch(
                checked = true,
                onCheckedChange = { changes += 1 },
                enabled = false,
                modifier = Modifier.notify(),
            )
        }

        compose.onNodeWithContentDescription("Notify")
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, changes)
    }

    private fun Modifier.notify(): Modifier = semantics { contentDescription = "Notify" }

    private fun render(content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }
}
