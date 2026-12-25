package dev.divehub.android.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.BuildConfig
import dev.divehub.shared.ErrorCodes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * First start with ADR 0090: the sign-in form is the default screen, pointed at the build's cloud default, and the
 * self-hosted address form is the secondary path. The goldens follow the F6 frames (FAH-769, S6a) in light/dark,
 * English/German, the disabled reason, the status line, errors and busy states, and 320 dp at 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class OnboardingScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `sign-in against the cloud default in English and light`() {
        renderSignIn(darkTheme = false)

        compose.onNodeWithText(BuildConfig.DEFAULT_INSTANCE_URL).assertIsDisplayed()
        compose.onNodeWithText("Connect to a self-hosted instance").assertIsDisplayed()
        compose.onNodeWithText("Enter your e-mail and password.").assertIsDisplayed()
        capture("onboarding_signin_en_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `sign-in against the cloud default in English and dark`() {
        renderSignIn(darkTheme = true)

        compose.onNodeWithText(BuildConfig.DEFAULT_INSTANCE_URL).assertIsDisplayed()
        capture("onboarding_signin_en_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `sign-in against the cloud default in German`() {
        renderSignIn(darkTheme = false)

        compose.onNodeWithText(BuildConfig.DEFAULT_INSTANCE_URL).assertIsDisplayed()
        compose.onNodeWithText("Mit einer selbst gehosteten Instanz verbinden").assertIsDisplayed()
        compose.onNodeWithText("Gib E-Mail-Adresse und Passwort ein.").assertIsDisplayed()
        capture("onboarding_signin_de_light.png")
    }

    @Test
    fun `sign-in while the instance is checking in English and light`() {
        renderSignIn(darkTheme = false, reachability = Reachability.Checking)

        compose.onNodeWithText("Checking…").assertIsDisplayed()
        capture("onboarding_signin_checking_en_light.png")
    }

    @Test
    fun `sign-in with an unreachable cloud default`() {
        renderSignIn(darkTheme = false, reachability = Reachability.Unreachable(ErrorCodes.NO_ANSWER))

        compose.onNodeWithText("Not reachable").assertIsDisplayed()
        compose.onNodeWithText("Check again").assertIsDisplayed()
        capture("onboarding_signin_unreachable_en_light.png")
    }

    @Test
    fun `sign-in against a stored self-hosted instance in English and light`() {
        renderSignIn(darkTheme = false, instanceUrl = "https://dive.example.org", isDefaultInstance = false)

        compose.onNodeWithText("Dive Hub Cloud").assertDoesNotExist()
        compose.onNodeWithText("https://dive.example.org").assertIsDisplayed()
        capture("onboarding_signin_selfhosted_en_light.png")
    }

    @Test
    fun `sign-in with wrong credentials in English and light`() {
        renderSignIn(darkTheme = false, error = ErrorCodes.INVALID_CREDENTIALS)

        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextReplacement("mira@example.org")
        fields[1].performTextReplacement("tide-Table-42")
        compose.onNodeWithText("Wrong e-mail or password.").assertIsDisplayed()
        capture("onboarding_signin_error_en_light.png")
    }

    @Test
    fun `sign-in after an ended session shows the info notice in English and light`() {
        renderSignIn(darkTheme = false, error = ErrorCodes.SIGN_IN_REQUIRED)

        compose.onNodeWithText("Your session ended. Sign in again.").assertIsDisplayed()
        capture("onboarding_signin_ended_en_light.png")
    }

    @Test
    fun `sign-in while busy in English and light`() {
        var busy by mutableStateOf(false)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SignInForm(
                        instanceUrl = BuildConfig.DEFAULT_INSTANCE_URL,
                        isDefaultInstance = true,
                        busy = busy,
                        reachability = Reachability.Reachable,
                        error = null,
                        onChangeInstance = {},
                        onCheckInstance = {},
                        onSignIn = { _, _ -> },
                    )
                }
            }
        }
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextReplacement("mira@example.org")
        fields[1].performTextReplacement("tide-Table-42")
        compose.runOnUiThread { busy = true }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        capture("onboarding_signin_busy_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `sign-in at 320 dp and 200 percent in German`() {
        renderSignIn(darkTheme = false)

        compose.onNodeWithText("Dive Hub Cloud").assertIsDisplayed()
        capture("onboarding_signin_narrow_2x_de_light.png")
    }

    @Test
    fun `the self-hosted address form in English and light`() {
        renderInstance(darkTheme = false)

        compose.onNodeWithText("Enter the address of your self-hosted Dive Hub instance.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNodeWithText("Enter the address to continue.").assertIsDisplayed()
        capture("onboarding_instance_en_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the self-hosted address form in English and dark`() {
        renderInstance(darkTheme = true)

        compose.onNodeWithText("Enter the address of your self-hosted Dive Hub instance.").assertIsDisplayed()
        capture("onboarding_instance_en_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the self-hosted address form in German`() {
        renderInstance(darkTheme = false)

        compose.onNodeWithText("Gib die Adresse deiner selbst gehosteten Dive-Hub-Instanz ein.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Zurück").assertIsDisplayed()
        compose.onNodeWithText("Gib die Adresse ein, um fortzufahren.").assertIsDisplayed()
        capture("onboarding_instance_de_light.png")
    }

    @Test
    fun `the first-run address form without a stored default in English and light`() {
        renderInstance(darkTheme = false, onUseDefault = null)

        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        capture("onboarding_instance_first_en_light.png")
    }

    @Test
    fun `the address form shows an invalid address error in English and light`() {
        renderInstance(darkTheme = false, error = ErrorCodes.INVALID_INSTANCE_URL)

        compose.onNode(hasSetTextAction()).performTextReplacement("dive")
        compose.onNodeWithText("Enter the address of your Dive Hub instance, e.g. https://dive.example.")
            .assertIsDisplayed()
        capture("onboarding_instance_error_en_light.png")
    }

    @Test
    fun `the address form shows checking with its address in English and light`() {
        var checking by mutableStateOf(false)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    InstanceForm(
                        checking = checking,
                        error = null,
                        onContinue = {},
                        onUseDefault = {},
                    )
                }
            }
        }
        compose.onNode(hasSetTextAction()).performTextReplacement("https://dive.example.org")
        compose.runOnUiThread { checking = true }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        capture("onboarding_instance_checking_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the address form at 320 dp and 200 percent in German`() {
        renderInstance(darkTheme = false)

        compose.onNodeWithText("Weiter").assertIsDisplayed()
        capture("onboarding_instance_narrow_2x_de_light.png")
    }

    private fun renderSignIn(
        darkTheme: Boolean,
        reachability: Reachability = Reachability.Reachable,
        instanceUrl: String = BuildConfig.DEFAULT_INSTANCE_URL,
        isDefaultInstance: Boolean = true,
        busy: Boolean = false,
        error: String? = null,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SignInForm(
                        instanceUrl = instanceUrl,
                        isDefaultInstance = isDefaultInstance,
                        busy = busy,
                        reachability = reachability,
                        error = error,
                        onChangeInstance = {},
                        onCheckInstance = {},
                        onSignIn = { _, _ -> },
                    )
                }
            }
        }
    }

    private fun renderInstance(
        darkTheme: Boolean,
        error: String? = null,
        onUseDefault: (() -> Unit)? = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    InstanceForm(
                        checking = false,
                        error = error,
                        onContinue = {},
                        onUseDefault = onUseDefault,
                    )
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
