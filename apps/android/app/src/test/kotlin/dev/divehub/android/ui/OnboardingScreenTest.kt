package dev.divehub.android.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.shared.ErrorCodes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The two onboarding screens say whether the instance answers before credentials are asked (FAH-332, S6a). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class OnboardingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the instance form checks while the button stays pending with its label`() {
        renderInstance(checking = true, error = null)

        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        compose.onNodeWithText("Continue").assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun `the instance form starts empty, waits for an address and says why`() {
        renderInstance(checking = false, error = null)

        compose.onNodeWithText("Continue").assertIsNotEnabled()
        compose.onNodeWithText("Enter the address to continue.").assertIsDisplayed()
    }

    @Test
    fun `the address cannot be edited while the instance is being checked`() {
        renderInstance(checking = true, error = null)

        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `a typed address is handed to the check without editing`() {
        var entered: String? = null
        renderInstance(checking = false, error = null, onContinue = { entered = it })

        compose.onNode(hasSetTextAction()).performTextReplacement("dive.example")
        compose.onNodeWithText("Continue").performClick()

        assertEquals("dive.example", entered)
    }

    @Test
    fun `the back action returns to the default sign-in`() {
        var backs = 0
        renderInstance(checking = false, error = null, onUseDefault = { backs += 1 })

        compose.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `a first-run instance form offers no back action`() {
        renderInstance(checking = false, error = null, onUseDefault = null)

        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun `an unreachable instance shows the reason beside the address`() {
        renderInstance(checking = false, error = ErrorCodes.NO_ANSWER)

        compose.onNodeWithText("No answer from the instance. Check the address and your connection.").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextReplacement("dive.example")
        compose.onNodeWithText("Continue").assertIsEnabled()
    }

    @Test
    fun `a host that answers without a health route says it is not a Dive Hub`() {
        renderInstance(checking = false, error = ErrorCodes.NOT_DIVEHUB)

        compose.onNodeWithText("That address answered, but it is not a Dive Hub instance.").assertIsDisplayed()
    }

    @Test
    fun `the sign-in form starts disabled and says what is needed`() {
        renderSignIn(Reachability.Reachable)

        signInButton().assertIsNotEnabled()
        compose.onNodeWithText("Enter your e-mail and password.").assertIsDisplayed()
    }

    @Test
    fun `the sign-in form offers the self-hosted address as a secondary row`() {
        var changes = 0
        renderSignIn(Reachability.Reachable, onChangeInstance = { changes += 1 })

        compose.onNodeWithText("Connect to a self-hosted instance").assertIsDisplayed().performClick()

        assertEquals(1, changes)
    }

    @Test
    fun `the sign-in form says the instance is connected`() {
        renderSignIn(Reachability.Reachable)

        compose.onNodeWithText("https://dive.example").assertIsDisplayed()
        compose.onNodeWithText("Connected").assertIsDisplayed()
        compose.onNodeWithText("Check again").assertDoesNotExist()
    }

    @Test
    fun `the build default names Dive Hub Cloud before the address`() {
        renderSignIn(Reachability.Reachable, isDefaultInstance = true)

        compose.onNodeWithText("Dive Hub Cloud").assertIsDisplayed()
    }

    @Test
    fun `a stored self-hosted instance is titled by its address, not the cloud`() {
        renderSignIn(Reachability.Reachable, isDefaultInstance = false)

        compose.onNodeWithText("Dive Hub Cloud").assertDoesNotExist()
        compose.onAllNodesWithText("https://dive.example").assertCountEquals(1)
    }

    @Test
    fun `the sign-in form says it is checking again`() {
        renderSignIn(Reachability.Checking)

        compose.onNodeWithText("Checking…").assertIsDisplayed()
        compose.onNodeWithContentDescription("Checking…").assertIsDisplayed()
    }

    @Test
    fun `the checking status uses the 16 dp row spinner`() {
        renderSignIn(Reachability.Checking)

        compose.onNodeWithContentDescription("Checking…", useUnmergedTree = true)
            .assertWidthIsEqualTo(16.dp)
            .assertHeightIsEqualTo(16.dp)
    }

    @Test
    fun `an unreachable instance is a status, never the password error`() {
        renderSignIn(Reachability.Unreachable(ErrorCodes.NO_ANSWER))

        compose.onNodeWithText("Not reachable").assertIsDisplayed()
        compose.onNodeWithText("Check again").assertIsDisplayed()
        compose.onNodeWithText("No answer from the instance. Check the address and your connection.").assertDoesNotExist()
    }

    @Test
    fun `tapping check again checks the instance again`() {
        var checks = 0
        renderSignIn(Reachability.Unreachable(ErrorCodes.NO_ANSWER), onCheck = { checks += 1 })

        compose.onNodeWithText("Check again").performClick()

        assertEquals(1, checks)
    }

    @Test
    fun `a wrong password error is shown under the password field`() {
        renderSignIn(Reachability.Reachable, error = ErrorCodes.INVALID_CREDENTIALS)

        compose.onNodeWithText("Wrong e-mail or password.").assertIsDisplayed()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)).assertCountEquals(1)
    }

    @Test
    fun `an ended session is an info notice, not a field error`() {
        renderSignIn(Reachability.Reachable, error = ErrorCodes.SIGN_IN_REQUIRED)

        compose.onNodeWithText("Your session ended. Sign in again.").assertIsDisplayed()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)).assertCountEquals(0)
    }

    @Test
    fun `signing in hands the typed e-mail and password to the callback`() {
        var submitted: Pair<String, String>? = null
        renderSignIn(Reachability.Reachable, onSignIn = { email, password -> submitted = email to password })

        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextReplacement("mira@example.org")
        fields[1].performTextReplacement("tide-Table-42")
        signInButton().performClick()

        assertEquals("mira@example.org" to "tide-Table-42", submitted)
    }

    @Test
    fun `a pending sign-in keeps the button label and its spinner`() {
        renderSignIn(Reachability.Reachable, busy = true)

        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        signInButton().assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `the instance continue button and its reason sit on the field edges`() {
        renderInstance(checking = false, error = null)

        assertButtonAndReasonSpanFields("Continue", "Enter the address to continue.")
    }

    @Test
    fun `the sign in button and its reason sit on the field edges`() {
        renderSignIn(Reachability.Reachable)

        assertButtonAndReasonSpanFields("Sign in", "Enter your e-mail and password.")
    }

    @Test
    fun `the sign in footer stays s1 inside the title edge like the F6 frame`() {
        renderSignIn(Reachability.Reachable)

        val title = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .getUnclippedBoundsInRoot()
        val footer = compose.onNodeWithText("No account? Ask the admin of this Dive Hub for an invitation.")
            .getUnclippedBoundsInRoot()
        assertEquals("footer left edge", (title.left + Spacing.s1).value, footer.left.value, 1f)
    }

    private fun signInButton() = compose.onNode(hasText("Sign in") and hasClickAction())

    private fun assertButtonAndReasonSpanFields(label: String, reason: String) {
        val field = compose.onAllNodes(hasSetTextAction())[0].getUnclippedBoundsInRoot()
        val button = compose.onNode(hasText(label) and hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals("$label visible left edge", field.left.value, (button.left + ButtonRingSpace).value, 1f)
        assertEquals("$label visible right edge", field.right.value, (button.right - ButtonRingSpace).value, 1f)
        val why = compose.onNodeWithText(reason).getUnclippedBoundsInRoot()
        assertEquals("$label reason left edge", field.left.value, why.left.value, 1f)
    }

    private fun renderInstance(
        checking: Boolean,
        error: String?,
        onContinue: (String) -> Unit = {},
        onUseDefault: (() -> Unit)? = null,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    InstanceForm(
                        checking = checking,
                        error = error,
                        onContinue = onContinue,
                        onUseDefault = onUseDefault,
                    )
                }
            }
        }
    }

    private fun renderSignIn(
        reachability: Reachability,
        isDefaultInstance: Boolean = false,
        busy: Boolean = false,
        error: String? = null,
        onChangeInstance: () -> Unit = {},
        onCheck: () -> Unit = {},
        onSignIn: (String, String) -> Unit = { _, _ -> },
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SignInForm(
                        instanceUrl = "https://dive.example",
                        isDefaultInstance = isDefaultInstance,
                        busy = busy,
                        reachability = reachability,
                        error = error,
                        onChangeInstance = onChangeInstance,
                        onCheckInstance = onCheck,
                        onSignIn = onSignIn,
                    )
                }
            }
        }
    }
}
