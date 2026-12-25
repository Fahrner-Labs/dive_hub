package dev.divehub.android.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The F2 account menu (A-09): the avatar in a top-level top bar opens the kit BottomSheet. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class AccountMenuTest {
    @get:Rule
    val compose = createComposeRule()

    private var openedSettings = 0
    private var signedOut = 0

    @Test
    fun `the avatar opens the sheet with the account header and both rows`() {
        render()

        compose.onNodeWithText("Mira Tester").assertDoesNotExist()

        compose.onNodeWithContentDescription("Account menu").assertHasClickAction().performClick()
        compose.onNodeWithText("Mira Tester").assertIsDisplayed()
        compose.onNodeWithText("mira@example.org").assertIsDisplayed()
        compose.onNodeWithText("https://dive.example").assertIsDisplayed()
        compose.onNodeWithText("Settings").assertHasClickAction()
        compose.onNodeWithText("Sign out").assertHasClickAction()
    }

    @Test
    fun `the header block is not a button`() {
        render()

        compose.onNodeWithContentDescription("Account menu").performClick()

        compose.onNodeWithText("Mira Tester").assertHasNoClickAction()
    }

    @Test
    fun `settings closes the sheet and opens the settings page`() {
        render()

        compose.onNodeWithContentDescription("Account menu").performClick()
        compose.onNodeWithText("Settings").performClick()

        compose.onNodeWithText("Settings").assertDoesNotExist()
        assertEquals(1, openedSettings)
    }

    @Test
    fun `sign out asks in the confirm dialog before signing out`() {
        render()

        compose.onNodeWithContentDescription("Account menu").performClick()
        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("Sign out?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, signedOut)

        compose.onNodeWithContentDescription("Account menu").performClick()
        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("Sign out").performClick()

        assertEquals(1, signedOut)
    }

    @Test
    fun `pending changes are named on the sign out row`() {
        render(pending = 2)

        compose.onNodeWithContentDescription("Account menu").performClick()

        compose.onNodeWithText("2 changes not synced. You are asked first.").assertIsDisplayed()
    }

    @Test
    fun `the account menu rows keep a 48 dp target including the pending sign out row`() {
        render(pending = 2)

        compose.onNodeWithContentDescription("Account menu").performClick()

        compose.onNodeWithText("Settings").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Sign out").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `an account without a name shows the user icon and still opens the sheet`() {
        render(name = null)

        compose.onNodeWithContentDescription("Account menu").performClick()

        compose.onNodeWithText("mira@example.org").assertIsDisplayed()
    }

    @Test
    fun `a pushed screen with a back arrow has no account avatar`() {
        render(onBack = {})

        compose.onNodeWithContentDescription("Account menu").assertDoesNotExist()
    }

    @Test
    fun `a long e-mail keeps the raw address as its semantics text`() {
        val email = "mira.tester-hartmann@tauchclub-rotes-meer.example.org"
        render(email = email)

        compose.onNodeWithContentDescription("Account menu").performClick()

        compose.onNodeWithText(email)
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString(email))))
    }

    private fun render(
        pending: Int = 0,
        onBack: (() -> Unit)? = null,
        name: String? = "Mira Tester",
        email: String = "mira@example.org",
    ) {
        val account = AccountMenuModel(
            name = name,
            email = email,
            instanceUrl = "https://dive.example",
            pendingChanges = pending,
            onOpenSettings = { openedSettings += 1 },
            onSignOut = { signedOut += 1 },
        )
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalAccountMenu provides account) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box { DiveHubTopBar(title = "Logbook", onBack = onBack) }
                    }
                }
            }
        }
    }
}
