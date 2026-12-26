package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit's empty state (K6c, row 17): why it is empty, the way on, and exactly one button. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class EmptyStateTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an empty state says why and offers one button that acts`() {
        var clicks by mutableStateOf(0)
        render {
            EmptyState(
                title = "No dives yet",
                message = "Log your first dive to see it here.",
                action = {
                    Button(
                        "Add a dive",
                        onClick = { clicks += 1 },
                        icon = R.drawable.ic_plus,
                    )
                },
            )
        }

        compose.onNodeWithText("No dives yet")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText("Log your first dive to see it here.").assertIsDisplayed()
        compose.onNodeWithText("Add a dive").performClick()
        assertEquals(1, clicks)
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun `an empty state lines its title, message and primary button look up on the start edge`() {
        render {
            EmptyState(
                title = "No dives yet",
                message = "Log your first dive to see it here.",
                action = { Button("Add a dive", onClick = {}) },
            )
        }

        val title = compose.onNodeWithText("No dives yet").getBoundsInRoot()
        val message = compose.onNodeWithText("Log your first dive to see it here.").getBoundsInRoot()
        val action = compose.onNodeWithText("Add a dive").getBoundsInRoot()
        assertEquals(title.left.value, message.left.value, 1f)
        assertEquals(message.left.value, action.left.value + ButtonRingSpace.value, 1f)
    }

    @Test
    fun `an empty state lines a quiet action's label up on the message edge`() {
        render {
            EmptyState(
                message = "No dives match these filters.",
                action = { Button("Show all dives", onClick = {}, variant = ButtonVariant.Quiet) },
            )
        }

        val message = compose.onNodeWithText("No dives match these filters.").getBoundsInRoot()
        val action = compose.onNodeWithText("Show all dives", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(message.left.value, action.left.value, 1f)
    }

    @Test
    fun `a disabled empty-state action keeps its reason on the text edge`() {
        render {
            EmptyState(
                message = "No dives yet.",
                action = {
                    Button(
                        "Add a dive",
                        onClick = {},
                        enabled = false,
                        disabledReason = "No connection.",
                    )
                },
            )
        }

        val message = compose.onNodeWithText("No dives yet.").getBoundsInRoot()
        val action = compose.onNodeWithText("Add a dive").getBoundsInRoot()
        val reason = compose.onNodeWithText("No connection.", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(message.left.value, action.left.value + ButtonRingSpace.value, 1f)
        assertEquals(message.left.value, reason.left.value, 1f)
    }

    @Test
    fun `an empty state without a title keeps the message and the button`() {
        render {
            EmptyState(
                message = "No dives match these filters.",
                action = { Button("Show all dives", onClick = {}, variant = ButtonVariant.Quiet) },
            )
        }

        compose.onNodeWithText("No dives match these filters.").assertIsDisplayed()
        compose.onNodeWithText("Show all dives").assertIsDisplayed()
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun `an in-tile empty state can omit its button when the message names the way on`() {
        render {
            EmptyTile(
                title = "Nothing to estimate yet.",
                message = "Log a dive in Dive Hub and it syncs here.",
            )
        }

        compose.onNodeWithText("Nothing to estimate yet.")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText("Log a dive in Dive Hub and it syncs here.").assertIsDisplayed()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    private fun render(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }
}
