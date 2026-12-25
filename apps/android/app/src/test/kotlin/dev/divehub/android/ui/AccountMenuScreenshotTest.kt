package dev.divehub.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.test.isDialog
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.components.Tile
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The account menu frames (F2, A-09): closed, open, pressed row, pending changes, long account, dark, 320 dp 2.0x German. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class AccountMenuScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `closed avatar in the logbook top bar`() {
        renderHost()
        compose.onRoot().captureRoboImage("src/test/screenshots/account_menu_closed_en_light.png")
    }

    @Test
    fun `open account menu in light`() {
        renderHost()
        openMenu()
        captureSheet("account_menu_open_en_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `open account menu in dark`() {
        renderHost(darkTheme = true)
        openMenu()
        captureSheet("account_menu_open_en_dark.png")
    }

    @Test
    fun `pending changes line on the sign out row`() {
        renderHost(pending = 2)
        openMenu()
        compose.onNodeWithText("2 changes not synced. You are asked first.").assertExists()
        captureSheet("account_menu_pending_en_light.png")
    }

    @Test
    fun `long name, email and instance wrap`() {
        renderHost(
            name = "Mira Tester-Hartmann von Seefeld",
            email = "mira.tester-hartmann@tauchclub-rotes-meer.example.org",
            instance = "https://dive-hub.tauchclub-rotes-meer-hurghada.example.org",
        )
        openMenu()
        compose.onNodeWithText("Mira Tester-Hartmann von Seefeld").assertExists()
        captureSheet("account_menu_long_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `account menu at 320 dp and 200 percent in German`() {
        renderHost(
            name = "Mira Tester",
            email = "mira.tester-hartmann@tauchclub-rotes-meer.example.org",
            instance = "https://dive.example",
        )
        compose.onNodeWithContentDescription("Kontomenü").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Einstellungen").assertExists()
        compose.onNodeWithText("Abmelden").assertExists()
        captureSheet("account_menu_narrow_2x_de_light.png")
    }

    @Test
    fun `focused settings row`() {
        renderHost()
        openMenu()
        compose.onNodeWithText("Settings").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.waitForIdle()
        captureSheet("account_menu_focus_en_light.png")
    }

    @Test
    fun `pressed settings row`() {
        renderHost()
        openMenu()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Settings").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(120)
        captureSheet("account_menu_pressed_en_light.png")
    }

    private fun openMenu() {
        compose.onNodeWithContentDescription("Account menu").performClick()
        compose.waitForIdle()
    }

    private fun captureSheet(name: String) {
        compose.onNode(isDialog()).captureRoboImage("src/test/screenshots/$name")
    }

    private fun renderHost(
        darkTheme: Boolean = false,
        name: String? = "Mira Tester",
        email: String? = "mira@example.org",
        instance: String? = "https://dive.example",
        pending: Int = 0,
    ) {
        val account = AccountMenuModel(
            name = name,
            email = email,
            instanceUrl = instance,
            pendingChanges = pending,
        )
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalAccountMenu provides account) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(Modifier.fillMaxSize()) {
                            DiveHubTopBar(title = "Logbook")
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.s4, vertical = Spacing.s2),
                                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                            ) {
                                repeat(3) { index ->
                                    Tile {
                                        Text(
                                            "Blue Hole ${index + 1}",
                                            style = DiveHubText.bodyStrong,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            "Dahab, 12 May · 32.4 m · 48 min",
                                            style = DiveHubText.meta,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
