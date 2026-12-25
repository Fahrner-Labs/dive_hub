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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
    fun `the named close button dismisses the dialog`() {
        var dismissed = 0
        render {
            Dialog(
                title = "Delete this dive?",
                onDismissRequest = { dismissed++ },
                confirmText = "Delete dive",
                onConfirm = {},
            )
        }

        compose.onNodeWithContentDescription("Close dialog")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun `an informational dialog without a confirm action closes through the named close button`() {
        var dismissed = 0
        render {
            Dialog(
                title = "Polling interval",
                body = "How often the app syncs in the background.",
                onDismissRequest = { dismissed++ },
            )
        }

        compose.onNodeWithText("Polling interval").assertIsDisplayed()
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onNodeWithContentDescription("Close dialog").performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun `a pending confirm keeps its label, shows the spinner and makes cancel inert`() {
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
                onConfirm = { confirmed++ },
                confirmVariant = ButtonVariant.Danger,
            )
        }

        compose.onNodeWithText("Delete dive").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Close dialog").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").performTouchInput { click() }
        compose.onNodeWithContentDescription("Close dialog").performClick()
        compose.onNodeWithText("Delete dive").performTouchInput { click() }
        assertEquals(0, dismissed)
        assertEquals(0, confirmed)
    }

    @Test
    fun `dialog content renders in the body above the actions`() {
        render {
            Dialog(
                title = "Edit dive",
                onDismissRequest = {},
                confirmText = "Save",
                onConfirm = {},
            ) {
                TextField(value = "Blue Hole", onValueChange = {}, label = "Dive site")
            }
        }

        compose.onNodeWithText("Edit dive").assertIsDisplayed()
        compose.onNodeWithText("Dive site").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a tall dialog at 320 dp and 200 percent keeps its actions inside the dialog`() {
        render {
            Dialog(
                title = "Diesen Tauchgang löschen?",
                body = "Der Tauchgang und sein Profil werden von diesem Gerät und aus deinem Konto entfernt. Das lässt sich nicht rückgängig machen.",
                onDismissRequest = {},
                dismissText = "Abbrechen",
                confirmText = "Erneut versuchen",
                onConfirm = {},
                confirmVariant = ButtonVariant.Danger,
                error = "Löschen fehlgeschlagen. Prüfe die Verbindung und versuche es erneut.",
            )
        }

        val dialog = compose.onNode(isDialog()).getUnclippedBoundsInRoot()
        compose.onNodeWithText("Diesen Tauchgang löschen?").assertIsDisplayed()
        compose.onNodeWithText("Löschen fehlgeschlagen. Prüfe die Verbindung und versuche es erneut.")
            .assertIsDisplayed()
        val cancel = compose.onNodeWithText("Abbrechen").getUnclippedBoundsInRoot()
        val confirm = compose.onNodeWithText("Erneut versuchen").getUnclippedBoundsInRoot()
        assertTrue("cancel stays inside the dialog", cancel.top >= dialog.top && cancel.bottom <= dialog.bottom)
        assertTrue("confirm stays inside the dialog", confirm.top >= dialog.top && confirm.bottom <= dialog.bottom)
        assertTrue("cancel sits above the wrapped confirm", cancel.bottom <= confirm.top)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `stacked actions fill the dialog width, centre their labels and line up with the body`() {
        render {
            Dialog(
                title = "Diesen Tauchgang löschen?",
                body = "Der Tauchgang und sein Profil werden von diesem Gerät und aus deinem Konto entfernt. Das lässt sich nicht rückgängig machen.",
                onDismissRequest = {},
                dismissText = "Abbrechen",
                confirmText = "Erneut versuchen",
                onConfirm = {},
                confirmVariant = ButtonVariant.Danger,
            )
        }

        val body = compose.onNodeWithText(
            "Der Tauchgang und sein Profil werden von diesem Gerät und aus deinem Konto entfernt. Das lässt sich nicht rückgängig machen.",
        ).getUnclippedBoundsInRoot()
        val cancel = compose.onNodeWithText("Abbrechen").getUnclippedBoundsInRoot()
        val confirm = compose.onNodeWithText("Erneut versuchen").getUnclippedBoundsInRoot()
        assertEquals(body.left.value, cancel.left.value, 0.5f)
        assertEquals(body.right.value, cancel.right.value, 0.5f)
        assertEquals(body.left.value, confirm.left.value, 0.5f)
        assertEquals(body.right.value, confirm.right.value, 0.5f)
        assertTrue("cancel sits above the confirm", cancel.bottom <= confirm.top)
        val cancelLabel = compose.onNodeWithText("Abbrechen", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(
            (cancel.left.value + cancel.right.value) / 2f,
            (cancelLabel.left.value + cancelLabel.right.value) / 2f,
            1f,
        )
        val confirmLabel = compose.onNodeWithText("Erneut versuchen", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(
            (confirm.left.value + confirm.right.value) / 2f,
            (confirmLabel.left.value + confirmLabel.right.value) / 2f,
            1f,
        )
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
