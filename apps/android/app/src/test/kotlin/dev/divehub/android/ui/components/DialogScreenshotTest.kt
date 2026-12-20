package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every Dialog state from the kit sheet (K8, row 8): destructive confirm default in light and dark, the pending
 * confirm with its spinner, the error kept as a danger notice, and the error at 320 dp / 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `dialog default in light`() {
        render(darkTheme = false) { ConfirmDialog() }
        capture("dialog_default_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `dialog default in dark`() {
        render(darkTheme = true) { ConfirmDialog() }
        capture("dialog_default_dark.png")
    }

    @Test
    fun `dialog pending in light`() {
        render(darkTheme = false) { ConfirmDialog(pending = true) }
        capture("dialog_pending_light.png")
    }

    @Test
    fun `dialog error in light`() {
        render(darkTheme = false) { ConfirmDialog(error = "Deleting failed. Check the connection and try again.") }
        capture("dialog_error_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `dialog error in dark`() {
        render(darkTheme = true) { ConfirmDialog(error = "Deleting failed. Check the connection and try again.") }
        capture("dialog_error_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `dialog error at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) {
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
        capture("dialog_error_narrow_2x_de_light.png")
    }

    @Composable
    private fun ConfirmDialog(pending: Boolean = false, error: String? = null) {
        Dialog(
            title = "Delete this dive?",
            body = "The dive and its profile are removed from this device and from your account. This cannot be undone.",
            onDismissRequest = {},
            dismissText = "Cancel",
            confirmText = if (error != null) "Try again" else "Delete dive",
            onConfirm = {},
            confirmVariant = ButtonVariant.Danger,
            confirmPending = pending,
            confirmPendingText = "Saving",
            error = error,
        )
    }

    private fun render(darkTheme: Boolean, fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize()) { content() }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.onNode(isDialog()).captureRoboImage("src/test/screenshots/$name")
    }
}
