package dev.divehub.android.ui.settings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import dev.divehub.shared.push.PushDiagnostics
import dev.divehub.shared.push.PushFailureKind
import dev.divehub.shared.push.PushState
import dev.divehub.shared.push.PushStatus
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.android.ui.components.ButtonVerticalPadding
import dev.divehub.android.ui.Spacing
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.diagnostics.DiagnosticEntry
import dev.divehub.shared.diagnostics.DiagnosticLevel
import dev.divehub.shared.diagnostics.ReportProblemResult
import androidx.compose.ui.unit.dp
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Debug subscreen (FAH-343): the diagnostics status, *Report a problem* only when the instance allows it, and
 * *Share local logs*, which stays available whatever the instance setting says.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SettingsDebugScreenTest {
    @get:Rule
    val compose = createComposeRule()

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

    private var reports = 0
    private var shares = 0
    private var backs = 0
    private var queueOpens = 0
    private var notificationAllows = 0

    @Test
    fun `the screen shows the three group headings and the diagnostics status`() {
        render(SettingsDiagnosticsState(enabled = true, count = 2))

        compose.onAllNodesWithText("Diagnostics").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Sync and push").assertIsDisplayed()
        compose.onNodeWithText("Report and share").assertIsDisplayed()
        compose.onNodeWithText("This Dive Hub accepts diagnostics.").assertIsDisplayed()
        compose.onNodeWithText("Local capture is on. Entries kept on this device: 2.").assertIsDisplayed()
    }

    @Test
    fun `the latest entries are listed under the diagnostics row`() {
        render(
            SettingsDiagnosticsState(
                enabled = true,
                count = 2,
                preview = listOf(entry("Sync failed: no answer from server"), entry("Push token refresh failed")),
            ),
        )

        compose.onNodeWithText("Latest entries").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sync failed: no answer from server").assertIsDisplayed()
        compose.onNodeWithText("Push token refresh failed").assertIsDisplayed()
    }

    @Test
    fun `checking shows a skeleton status line and hides the entry preview`() {
        render(SettingsDiagnosticsState(enabled = null, count = 2, preview = listOf(entry("kept while checking"))))

        compose.onNodeWithText("This Dive Hub accepts diagnostics.").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNodeWithText("Latest entries").assertDoesNotExist()
    }

    @Test
    fun `the back arrow returns to settings`() {
        render()

        compose.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
        compose.onNodeWithText("Back").assertDoesNotExist()

        assertEquals(1, backs)
    }

    @Test
    fun `report a problem calls the upload flow when the instance allows it`() {
        render(SettingsDiagnosticsState(enabled = true, count = 2))

        compose.onNodeWithText("Report a problem").performScrollTo().performClick()

        assertEquals(1, reports)
    }

    @Test
    fun `share local logs calls the export flow`() {
        render(SettingsDiagnosticsState(enabled = true, count = 2))

        compose.onNodeWithText("Share local logs").performScrollTo().performClick()

        assertEquals(1, shares)
    }

    @Test
    fun `the push row shows the registered device`() {
        render(
            push = PushStatus(
                PushState.Registered,
                deviceId = "device-1",
                lastSeenAt = "2026-11-28T10:00:00Z",
            ),
        )

        compose.onNodeWithText("Push").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Registered (device device-1, last seen 28 Nov 2026, 11:00)")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the push row names a failed registration step`() {
        render(push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.ServerError))

        compose.onNodeWithText("Not registered — registration failed: the server reported an error")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a failed registration offline says the server did not answer`() {
        render(push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.Offline))

        compose.onNodeWithText("Not registered — registration failed: no answer from the server")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a failed config request names a server error in plain language`() {
        render(push = PushStatus(PushState.ConfigFailed, failureKind = PushFailureKind.ServerError))

        compose.onNodeWithText("Not registered — push configuration request failed: the server reported an error")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a failed token request names Firebase not available`() {
        render(push = PushStatus(PushState.TokenFailed, failureKind = PushFailureKind.FirebaseUnavailable))

        compose.onNodeWithText("Not registered — no FCM token: Firebase is not available")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a failed token request names a Firebase exception in plain language`() {
        render(push = PushStatus(PushState.TokenFailed, failureKind = PushFailureKind.FirebaseFailed))

        compose.onNodeWithText("Not registered — no FCM token: Firebase failed")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a sign-in-required registration failure reads in plain English`() {
        render(push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.SignInRequired))

        compose.onNodeWithText("Not registered — registration failed: sign-in required")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `a sign-in-required registration failure reads in plain German`() {
        render(push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.SignInRequired))

        compose.onNodeWithText("Nicht registriert – Registrierung fehlgeschlagen: Anmeldung erforderlich")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a service-not-available token failure asks to try again in English`() {
        render(push = PushStatus(PushState.TokenFailed, failureKind = PushFailureKind.ServiceUnavailable))

        compose.onNodeWithText("Not registered — no FCM token: Firebase is temporarily unavailable, try again later")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `a service-not-available token failure asks to try again in German`() {
        render(push = PushStatus(PushState.TokenFailed, failureKind = PushFailureKind.ServiceUnavailable))

        compose.onNodeWithText(
            "Nicht registriert – kein FCM-Token: Firebase ist vorübergehend nicht verfügbar, versuche es später erneut",
        )
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `an unknown exception class falls back to the unknown reason text`() {
        render(push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.Unknown))

        compose.onNodeWithText("Not registered — registration failed: unknown error")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `a failed push state reads in plain German`() {
        render(push = PushStatus(PushState.TokenFailed, failureKind = PushFailureKind.FirebaseFailed))

        compose.onNodeWithText("Nicht registriert – kein FCM-Token: Firebase ist fehlgeschlagen")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `a server error reads in plain German`() {
        render(push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.ServerError))

        compose.onNodeWithText("Nicht registriert – Registrierung fehlgeschlagen: der Server meldet einen Fehler")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a failed step without a reason still reads as a sentence`() {
        render(push = PushStatus(PushState.RegisterFailed))

        compose.onNodeWithText("Not registered — registration failed: unknown error")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the push row names push switched off on the instance`() {
        render(push = PushStatus(PushState.Off))

        compose.onNodeWithText("Not registered — push is switched off on this Dive Hub")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the push row names missing notifications permission and offers to allow them`() {
        render(push = PushStatus(PushState.PermissionMissing))

        compose.onNodeWithText("Not registered — notifications are not allowed for this app")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Allow notifications").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, notificationAllows)
    }

    @Test
    fun `allow notifications sits one row padding below the push status`() {
        render(push = PushStatus(PushState.PermissionMissing))

        compose.onNodeWithText("Allow notifications").performScrollTo()
        val pushRow = compose.onNodeWithTag("settings_push_row").getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Allow notifications").getUnclippedBoundsInRoot()
        val label = compose.onNodeWithText("Allow notifications", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("Push", useUnmergedTree = true).getUnclippedBoundsInRoot()

        val statusLineBottom = pushRow.bottom - Spacing.s3
        val labelTop = button.top + ButtonRingSpace + ButtonVerticalPadding
        assertEquals(Spacing.s3.value, (labelTop - statusLineBottom).value, 0.5f)
        assertEquals(title.left.value, label.left.value, 1f)
        compose.onNodeWithText("Allow notifications").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `the top of the allow notifications target takes the tap`() {
        render(push = PushStatus(PushState.PermissionMissing))

        compose.onNodeWithText("Allow notifications").performScrollTo().performTouchInput {
            click(Offset(width * 0.5f, 2f))
        }

        assertEquals(1, notificationAllows)
    }

    @Test
    fun `allow notifications appears only while permission is missing`() {
        render(
            push = PushStatus(
                PushState.Registered,
                deviceId = "device-1",
                lastSeenAt = "2026-11-28T10:00:00Z",
            ),
        )

        compose.onNodeWithText("Allow notifications").assertDoesNotExist()
    }

    @Test
    fun `the push row shows the off shape`() {
        render(push = PushStatus(PushState.Off))

        compose.onNodeWithText("Not registered — push is switched off on this Dive Hub")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the push row shows the unknown shape`() {
        render(push = PushStatus(PushState.Unknown))

        compose.onNodeWithText("Not registered — not checked yet").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the renamed Unsupported state keeps the Play services wording`() {
        render(push = PushStatus(PushState.Unsupported))

        compose.onNodeWithText("Not registered — Google Play services is not available on this device")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the renamed ServiceFailed state keeps the Firebase setup wording`() {
        render(push = PushStatus(PushState.ServiceFailed, failureKind = PushFailureKind.Unknown))

        compose.onNodeWithText("Not registered — Firebase setup failed: unknown error")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the sync queue row shows the live counts and opens the queue`() {
        render(queue = SettingsQueueState(pending = 2, failed = 1, conflicted = 3))

        compose.onNodeWithText("Sync queue").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Waiting:\u00A02\u00A0· Failed:\u00A01\u00A0· To\u00A0decide:\u00A03").assertIsDisplayed()
        compose.onNodeWithText("Sync queue").performClick()

        assertEquals(1, queueOpens)
    }

    @Test
    fun `the sync queue row stays reachable when the queue is empty`() {
        render()

        compose.onNodeWithText("Sync queue").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Waiting:\u00A00\u00A0· Failed:\u00A00\u00A0· To\u00A0decide:\u00A00").assertIsDisplayed()
        compose.onNodeWithText("Sync queue").performClick()

        assertEquals(1, queueOpens)
    }

    @Test
    fun `a queue needing attention keeps the counts and opens the queue`() {
        render(queue = SettingsQueueState(pending = 3, failed = 1, conflicted = 2))

        compose.onNodeWithText("Sync queue").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Waiting:\u00A03\u00A0· Failed:\u00A01\u00A0· To\u00A0decide:\u00A02")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Sync queue").performClick()

        assertEquals(1, queueOpens)
    }

    @Test
    fun `diagnostics off disables report a problem and says why`() {
        render(SettingsDiagnosticsState(enabled = false, count = 2))

        compose.onNodeWithText("Client diagnostics are switched off on this Dive Hub.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("An admin can switch diagnostics on. Errors stay on this device.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Report a problem").performScrollTo().assertIsNotEnabled()

        assertEquals(0, reports)
        compose.onNodeWithText("Share local logs").performScrollTo().assertIsEnabled().performClick()
        assertEquals(1, shares)
    }

    @Test
    fun `an empty buffer says there is nothing to share`() {
        render(SettingsDiagnosticsState(enabled = true, count = 0, shareEmpty = true))

        compose.onNodeWithText("There are no entries to share yet.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a sent report thanks the person`() {
        render(
            SettingsDiagnosticsState(
                enabled = true,
                count = 0,
                reportResult = ReportProblemResult.Sent,
            ),
        )

        compose.onNodeWithText("Diagnostics sent. Thank you.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a disabled refusal explains the instance switched diagnostics off`() {
        render(
            SettingsDiagnosticsState(
                enabled = false,
                count = 2,
                reportResult = ReportProblemResult.Failed(ErrorCodes.CLIENT_DIAGNOSTICS_DISABLED),
            ),
        )

        compose.onNodeWithText("Client diagnostics were switched off meanwhile. Errors stay on this device.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a rate limit asks to try again later`() {
        render(
            SettingsDiagnosticsState(
                enabled = true,
                count = 2,
                reportResult = ReportProblemResult.Failed(ErrorCodes.CLIENT_DIAGNOSTICS_LIMITED),
            ),
        )

        compose.onNodeWithText("Too many reports from this account. Try again later.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a network refusal asks to try again later`() {
        render(
            SettingsDiagnosticsState(
                enabled = true,
                count = 2,
                reportResult = ReportProblemResult.Failed(ErrorCodes.NO_ANSWER),
            ),
        )

        compose.onNodeWithText("No connection to this Dive Hub. Try again later.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `another report failure asks to try again later`() {
        render(
            SettingsDiagnosticsState(
                enabled = true,
                count = 2,
                reportResult = ReportProblemResult.Failed("http_500"),
            ),
        )

        compose.onNodeWithText("Could not send diagnostics. Try again later.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `reporting shows the spinner and disables report a problem`() {
        render(SettingsDiagnosticsState(enabled = true, count = 2, reporting = true))

        compose.onNodeWithText("Sending…").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Report a problem").performScrollTo().assertIsNotEnabled()
        assertEquals(0, reports)
    }

    private fun entry(message: String) = DiagnosticEntry(
        occurredAt = "2026-11-20T12:00:00Z",
        level = DiagnosticLevel.ERROR,
        code = "sync_failed",
        message = message,
    )

    private fun render(
        diagnostics: SettingsDiagnosticsState = SettingsDiagnosticsState(),
        push: PushStatus = PushStatus(),
        queue: SettingsQueueState = SettingsQueueState(),
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                SettingsDebugScreen(
                    diagnostics = diagnostics,
                    push = push,
                    queue = queue,
                    onBack = { backs += 1 },
                    onReportProblem = { reports += 1 },
                    onShareLogs = { shares += 1 },
                    onOpenQueue = { queueOpens += 1 },
                    onAllowNotifications = { notificationAllows += 1 },
                )
            }
        }
    }
}
