package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit Dialog (K8, components.md row 8): end-aligned actions, pending confirm and in-dialog error. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DialogTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a dialog keeps its actions end-aligned and calls cancel and confirm`() {
        var dismissed = 0
        var confirmed = 0
        render {
            Dialog(
                title = "Delete this dive?",
                body = "The dive and its profile are removed from this device and from your account. This cannot be undone.",
                onDismissRequest = { dismissed++ },
                dismissText = "Cancel",
                confirmText = "Delete dive",
                onConfirm = { confirmed++ },
                confirmVariant = ButtonVariant.Danger,
            )
        }

        compose.onNodeWithText("Delete this dive?").assertIsDisplayed()
        compose.onNodeWithText("The dive and its profile are removed from this device and from your account. This cannot be undone.")
            .assertIsDisplayed()
        val cancel = compose.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        val confirm = compose.onNodeWithText("Delete dive").getUnclippedBoundsInRoot()
        assertTrue("the confirm sits to the right of cancel", confirm.left >= cancel.right)
        assertTrue("the confirm shares the action line", confirm.top < cancel.bottom)

        compose.onNodeWithText("Cancel").performClick()
        assertEquals(1, dismissed)
        compose.onNodeWithText("Delete dive").performClick()
        assertEquals(1, confirmed)
    }

    @Test
    fun `a pending confirm keeps the spinner and makes cancel inert`() {
        var dismissed = 0
        var confirmed = 0
        render {
            Dialog(
                title = "Delete this dive?",
                body = "The dive and its profile are removed from this device and from your account. This cannot be undone.",
                onDismissRequest = { dismissed++ },
                dismissText = "Cancel",
                confirmText = "Delete dive",
                confirmPending = true,
                confirmPendingText = "Saving",
                onConfirm = { confirmed++ },
                confirmVariant = ButtonVariant.Danger,
            )
        }

        compose.onNodeWithText("Saving").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").performTouchInput { click() }
        compose.onNodeWithText("Saving").performTouchInput { click() }
        assertEquals(0, dismissed)
        assertEquals(0, confirmed)
    }

    @Test
    fun `an error stays in the dialog as a live danger notice`() {
        render {
            Dialog(
                title = "Delete this dive?",
                body = "The dive and its profile are removed from this device and from your account. This cannot be undone.",
                onDismissRequest = {},
                dismissText = "Cancel",
                confirmText = "Try again",
                onConfirm = {},
                confirmVariant = ButtonVariant.Danger,
                error = "Deleting failed. Check the connection and try again.",
            )
        }

        compose.onNodeWithText("Deleting failed. Check the connection and try again.")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
        compose.onNodeWithText("Delete this dive?").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsDisplayed()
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
