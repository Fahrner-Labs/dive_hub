package dev.divehub.android.ui.settings

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.divehub.android.ui.DiveHubTheme
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The settings actions (FAH-317, FAH-343): the instance row is the only "Change instance" affordance, the Debug entry
 * opens its subscreen, and every row calls the one callback the shell binds to the session or the sync refresher.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var changes = 0
    private var syncs = 0
    private var signOuts = 0
    private var debugs = 0
    private val pollingIntervals = mutableListOf<Int>()
    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(previousZone)
    }

    @Test
    fun `the screen shows the instance, the account, the app version and the connection state`() {
        render()

        compose.onNodeWithText("https://dive.example").assertIsDisplayed()
        compose.onNodeWithText("Connected").assertIsDisplayed()
        compose.onNodeWithText("Elena · elena@example.com").assertIsDisplayed()
        compose.onNodeWithText("0.1.0 (1001)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Polling ·", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Open-source licences").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Poppins, IBM Plex Sans, Lucide, ZXing").assertIsDisplayed()
    }

    @Test
    fun `a stream that is down while polling answers says polling beside the instance`() {
        render(connected = false)

        compose.onNodeWithText("Polling · 18 Nov 2026, 13:00").assertIsDisplayed()
        compose.onNodeWithText("Offline · 18 Nov 2026, 13:00").assertDoesNotExist()
    }

    @Test
    fun `offline shows the last sync beside the instance`() {
        render(connected = false, offline = true)

        compose.onNodeWithText("Offline · 18 Nov 2026, 13:00").assertIsDisplayed()
        compose.onNodeWithText("Polling · 18 Nov 2026, 13:00").assertDoesNotExist()
    }

    @Test
    fun `offline before the first sync says so beside the instance`() {
        render(connected = false, syncedAt = null)

        compose.onNodeWithText("Offline. Not synced yet.").assertIsDisplayed()
    }

    @Test
    fun `offline disables sync now and says it needs a connection`() {
        render(connected = false, offline = true)

        compose.onNodeWithText("Sync now").assertIsNotEnabled()
        compose.onNodeWithText("Needs a connection.").assertIsDisplayed()

        compose.onNodeWithText("Sync now").performClick()

        assertEquals(0, syncs)
    }

    @Test
    fun `idle sync now says when it last synced`() {
        render()

        compose.onNodeWithText("Last synced", substring = true).assertIsDisplayed()
    }

    @Test
    fun `sync now before the first sync says not synced yet`() {
        render(syncedAt = null)

        compose.onNodeWithText("Not synced yet").assertIsDisplayed()
    }

    @Test
    fun `the instance row is the only change-instance affordance`() {
        render()

        compose.onNodeWithText("Change instance").assertDoesNotExist()

        compose.onNodeWithText("Instance").performClick()
        compose.onNodeWithText("Change instance?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, changes)

        compose.onNodeWithText("Instance").performClick()
        compose.onAllNodesWithText("Change instance").onLast().performClick()

        assertEquals(1, changes)
    }

    @Test
    fun `the debug entry opens the diagnostics subscreen`() {
        render()

        compose.onNodeWithText("Debug").performScrollTo().performClick()

        assertEquals(1, debugs)
    }

    @Test
    fun `the sync row sits under the connection state and above the account`() {
        render()

        val connection = compose.onNodeWithText("Connection").getBoundsInRoot()
        val instance = compose.onNodeWithText("Instance").getBoundsInRoot()
        val sync = compose.onNodeWithText("Sync now").getBoundsInRoot()
        val account = compose.onNodeWithText("Account").getBoundsInRoot()

        assertTrue("sync row top ${sync.top} not below connection heading bottom ${connection.bottom}", sync.top >= connection.bottom)
        assertTrue("sync row top ${sync.top} not below instance row bottom ${instance.bottom}", sync.top >= instance.bottom)
        assertTrue("sync row top ${sync.top} not above account heading top ${account.top}", sync.top < account.top)
    }

    @Test
    fun `sync now triggers one refresh`() {
        render()

        compose.onNodeWithText("Sync now").performClick()

        assertEquals(1, syncs)
    }

    @Test
    fun `the sync row is disabled and says it is syncing while a sync runs`() {
        render(syncing = true)

        compose.onNodeWithText("Sync now").assertIsNotEnabled()
        compose.onNodeWithText("Syncing…").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()

        compose.onNodeWithText("Sync now").performClick()

        assertEquals(0, syncs)
    }

    @Test
    fun `tapping a polling cadence applies it and closes the dialog`() {
        render()

        compose.onNodeWithText("Polling interval").assertIsDisplayed()
        compose.onNodeWithText("Every 15\u00A0min").performClick()

        compose.onNode(hasText("30\u00A0min") and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        compose.onNodeWithText("30\u00A0min").performClick()

        assertEquals(listOf(30), pollingIntervals)
        compose.onNodeWithText("30\u00A0min").assertDoesNotExist()
    }

    @Test
    fun `closing the polling interval dialog changes nothing`() {
        render()

        compose.onNodeWithText("Every 15\u00A0min").performClick()
        compose.onNodeWithText("Close").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close dialog").performClick()

        assertTrue(pollingIntervals.isEmpty())
        compose.onNodeWithText("30\u00A0min").assertDoesNotExist()
    }

    @Test
    fun `sign out is a plain row in the account group and asks first`() {
        render()

        compose.onNodeWithText("Signing out removes the session and the local data from this device.").assertDoesNotExist()
        compose.onNodeWithText("Sign out").performScrollTo().performClick()
        compose.onNodeWithText("Sign out?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, signOuts)

        compose.onNodeWithText("Sign out").performScrollTo().performClick()
        compose.onAllNodesWithText("Sign out").onLast().performClick()

        assertEquals(1, signOuts)
    }

    @Test
    fun `the settings page has a back action`() {
        var backs = 0
        render(onBack = { backs += 1 })

        compose.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `the licenses entry shows the bundled font and library licences`() {
        render()

        compose.onNodeWithText("Open-source licences").performScrollTo().performClick()
        compose.onNodeWithText("Poppins (SIL Open Font License 1.1)", substring = true).assertIsDisplayed()
        compose.onNodeWithText("IBM Plex Sans (SIL Open Font License 1.1)", substring = true).assertIsDisplayed()
        compose.onNodeWithText("ZXing (Apache License 2.0)", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Lucide (ISC License)", substring = true).assertIsDisplayed()
        compose.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Permission to use, copy, modify", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Close").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close dialog").performClick()
        compose.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertDoesNotExist()
    }

    private fun render(
        connected: Boolean = true,
        syncedAt: String? = "2026-11-18T12:00:00Z",
        syncing: Boolean = false,
        offline: Boolean = false,
        onBack: () -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                SettingsScreen(
                    state = SettingsUiState(
                        instanceUrl = "https://dive.example",
                        syncedAt = syncedAt,
                        connected = connected,
                        syncing = syncing,
                        offline = offline,
                    ),
                    email = "elena@example.com",
                    name = "Elena",
                    versionName = "0.1.0",
                    versionCode = 1001,
                    onChangeInstance = { changes += 1 },
                    onSyncNow = { syncs += 1 },
                    onSignOut = { signOuts += 1 },
                    onOpenDebug = { debugs += 1 },
                    onSetPollingInterval = { pollingIntervals += it },
                    onBack = onBack,
                )
            }
        }
    }
}
