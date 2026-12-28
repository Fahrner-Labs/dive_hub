package dev.divehub.android.ui.settings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.onNodeWithContentDescription
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.push.PushFailureKind
import dev.divehub.shared.push.PushState
import dev.divehub.shared.push.PushStatus
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import dev.divehub.shared.diagnostics.DiagnosticEntry
import dev.divehub.shared.diagnostics.DiagnosticLevel
import dev.divehub.shared.diagnostics.ReportProblemResult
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
import org.robolectric.annotation.GraphicsMode

/**
 * The settings screen's and Debug subscreen's contract-visible shapes (FAH-317, FAH-343): the grouped sections and the
 * folded Debug detail, in both languages and both schemes. Only Material colours and type are used, so the dark frames
 * read as the same list on ink.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SettingsScreenshotTest {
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

    @Test
    fun `settings in English and light`() {
        render(darkTheme = false)

        compose.onNodeWithText("Connection").assertIsDisplayed()
        compose.onNodeWithText("Sync now").assertIsDisplayed()
        capture("settings_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `settings in German and light`() {
        render(darkTheme = false)

        compose.onNodeWithText("Verbindung").assertIsDisplayed()
        compose.onNodeWithText("Jetzt synchronisieren").assertIsDisplayed()
        capture("settings_de_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `settings in English and dark`() {
        render(darkTheme = true)

        compose.onNodeWithText("Connection").assertIsDisplayed()
        capture("settings_en_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-night-xxhdpi")
    fun `settings in German and dark`() {
        render(darkTheme = true)

        compose.onNodeWithText("Verbindung").assertIsDisplayed()
        capture("settings_de_dark.png")
    }

    @Test
    fun `the scanner entry sits in the logbook section while its feature flag is on`() {
        render(darkTheme = false, showScan = true)

        compose.onNodeWithText("Logbook").assertIsDisplayed()
        compose.onNodeWithText("Scan a code").assertIsDisplayed()
        capture("settings_scan_en_light.png")
    }

    @Test
    fun `settings polling shows the state and age beside the instance`() {
        render(darkTheme = false, connected = false)

        compose.onNodeWithText("Polling · 18 Nov 2026, 13:00").assertIsDisplayed()
        capture("settings_polling_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `settings polling in German and light`() {
        render(darkTheme = false, connected = false)

        compose.onNodeWithText("Abfrage · 18. Nov. 2026, 13:00").assertIsDisplayed()
        capture("settings_polling_de_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `settings polling in English and dark`() {
        render(darkTheme = true, connected = false)

        compose.onNodeWithText("Polling · 18 Nov 2026, 13:00").assertIsDisplayed()
        capture("settings_polling_en_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `settings polling at 320 dp and 200 percent keeps the dot on the first line`() {
        render(darkTheme = false, connected = false)

        compose.onNodeWithText("Polling ·", substring = true).assertIsDisplayed()
        capture("settings_polling_narrow_2x.png")
    }

    @Test
    fun `the polling interval dialog offers the supported cadences`() {
        render(darkTheme = false)

        compose.onNodeWithText("Every 15\u00A0min").performClick()
        compose.onNodeWithText("60\u00A0min").assertIsDisplayed()
        capture("settings_polling_interval_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the polling interval dialog in German and light`() {
        render(darkTheme = false)

        compose.onNodeWithText("Alle 15\u00A0Min.").performClick()
        compose.onNodeWithText("60\u00A0Min.").assertIsDisplayed()
        capture("settings_polling_interval_de_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the polling interval dialog at 320 dp and 200 percent`() {
        render(darkTheme = false)

        compose.onNodeWithText("Every 15\u00A0min").performScrollTo().performClick()
        compose.onNodeWithText("60\u00A0min").performScrollTo().assertIsDisplayed()
        capture("settings_polling_interval_narrow_2x.png")
    }

    @Test
    fun `settings offline shows the state and age beside the instance`() {
        render(darkTheme = false, connected = false, offline = true)

        compose.onNodeWithText("Offline · 18 Nov 2026, 13:00").assertIsDisplayed()
        capture("settings_offline_en_light.png")
    }

    @Test
    fun `settings syncing shows the spinner and syncing text on the sync row`() {
        render(darkTheme = false, syncing = true)

        compose.onNodeWithText("Syncing…").assertIsDisplayed()
        capture("settings_syncing_en_light.png")
    }

    @Test
    fun `settings before the first sync says it is not synced yet`() {
        render(darkTheme = false, connected = false, syncedAt = null)

        compose.onNodeWithText("Offline. Not synced yet.").assertIsDisplayed()
        compose.onNodeWithText("Needs a connection.").assertIsDisplayed()
        capture("settings_never_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `sync now while syncing in German at 320 dp and 200 percent`() {
        render(darkTheme = false, syncing = true)

        compose.onNodeWithText("Wird synchronisiert …").assertIsDisplayed()
        capture("settings_syncing_de_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `sync now offline in German at 320 dp and 200 percent`() {
        render(darkTheme = false, connected = false, offline = true)

        compose.onNodeWithText("Benötigt eine Verbindung.").assertIsDisplayed()
        capture("settings_offline_de_narrow_2x.png")
    }

    /** FAH-1023: a row title that wraps at large German text breaks at a space, a hyphen or a hyphenation point. */
    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `german row titles at 320 dp and 200 percent never break mid-word without a hyphen`() {
        render(darkTheme = false)

        val titles = listOf("Abfrage\u00ADintervall", "Jetzt synchronisieren", "Open-Source-Lizenzen", "Angemeldet als")
        titles.forEach { title ->
            val node = compose.onNode(hasText(title, substring = true), useUnmergedTree = true)
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            val text = layout.layoutInput.text.text
            for (line in 0 until layout.lineCount - 1) {
                val last = text[layout.getLineEnd(line) - 1]
                assertTrue(
                    "\"$title\" breaks mid-word at line ${line + 1}: " +
                        (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) },
                    last.isWhitespace() || last == '-' || last == '\u00AD',
                )
            }
        }
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `sync now before the first sync in German at 320 dp and 200 percent`() {
        render(darkTheme = false, connected = false, syncedAt = null)

        compose.onNodeWithText("Benötigt eine Verbindung.").assertIsDisplayed()
        capture("settings_never_de_narrow_2x.png")
    }

    @Test
    fun `long instance, name and email wrap in settings`() {
        render(
            darkTheme = false,
            instance = "https://dive-hub.tauchclub-rotes-meer-hurghada.example.org",
            name = "Mira Tester-Hartmann von Seefeld",
            email = "mira.tester-hartmann@tauchclub-rotes-meer.example.org",
        )

        compose.onNodeWithText("Mira Tester-Hartmann von Seefeld · mira.tester-hartmann@tauchclub-rotes-meer.example.org")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_long_en_light.png")
    }

    @Test
    fun `the change instance dialog uses the kit dialog`() {
        render(darkTheme = false)

        compose.onNodeWithText("Instance").performClick()
        compose.onNodeWithText("Changing the instance signs you out and clears the local data on this device.")
            .assertIsDisplayed()
        compose.onNode(isDialog()).captureRoboImage("src/test/screenshots/settings_change_instance_en_light.png")
    }

    @Test
    fun `the sign out dialog uses the kit dialog`() {
        render(darkTheme = false)

        compose.onNodeWithText("Sign out").performScrollTo().performClick()
        compose.onNodeWithText("Signing out removes the session and the local data from this device.").assertIsDisplayed()
        compose.onNode(isDialog()).captureRoboImage("src/test/screenshots/settings_sign_out_en_light.png")
    }

    @Test
    fun `the licences dialog scrolls the long text`() {
        render(darkTheme = false)

        compose.onNodeWithText("Open-source licences").performScrollTo().performClick()
        compose.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertIsDisplayed()
        compose.onNode(isDialog()).captureRoboImage("src/test/screenshots/settings_licenses_en_light.png")
    }

    @Test
    fun `debug screen with diagnostics on in English and light`() {
        renderDebug(darkTheme = false, enabled = true)

        compose.onNodeWithText("This Dive Hub accepts diagnostics.").assertIsDisplayed()
        compose.onNodeWithText("Sync queue").assertIsDisplayed()
        compose.onNodeWithText("Latest entries").assertIsDisplayed()
        capture("settings_debug_on_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `debug screen with diagnostics off in German and light`() {
        renderDebug(darkTheme = false, enabled = false)

        compose.onNodeWithText("Die Client-Diagnose ist auf diesem Dive Hub ausgeschaltet.").assertIsDisplayed()
        compose.onNodeWithText("Synchronisierungswarteschlange").assertIsDisplayed()
        capture("settings_debug_off_de_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `debug screen with diagnostics on in English and dark`() {
        renderDebug(darkTheme = true, enabled = true)

        compose.onNodeWithText("This Dive Hub accepts diagnostics.").assertIsDisplayed()
        compose.onNodeWithText("Sync queue").assertIsDisplayed()
        capture("settings_debug_on_en_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-night-xxhdpi")
    fun `debug screen with diagnostics off in German and dark`() {
        renderDebug(darkTheme = true, enabled = false)

        compose.onNodeWithText("Die Client-Diagnose ist auf diesem Dive Hub ausgeschaltet.").assertIsDisplayed()
        compose.onNodeWithText("Synchronisierungswarteschlange").assertIsDisplayed()
        capture("settings_debug_off_de_dark.png")
    }

    @Test
    fun `debug screen while checking shows the skeleton status line`() {
        renderDebug(darkTheme = false, enabled = null)
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNodeWithText("Latest entries").assertDoesNotExist()
        capture("settings_debug_checking_en_light.png")
    }

    @Test
    fun `debug screen with no entries says report and share have nothing yet`() {
        renderDebug(darkTheme = false, enabled = true, count = 0, previews = 0)

        compose.onNodeWithText("No errors have been captured on this device yet.").assertIsDisplayed()
        compose.onNodeWithText("There are no entries to share yet.").assertIsDisplayed()
        capture("settings_debug_no_entries_en_light.png")
    }

    @Test
    fun `debug screen while reporting shows the spinner`() {
        renderDebug(darkTheme = false, enabled = true, reporting = true)

        compose.onNodeWithText("Sending…").performScrollTo().assertIsDisplayed()
        capture("settings_debug_reporting_en_light.png")
    }

    @Test
    fun `debug screen after a sent report shows the good notice`() {
        renderDebug(darkTheme = false, enabled = true, reportResult = ReportProblemResult.Sent)

        compose.onNodeWithText("Diagnostics sent. Thank you.").performScrollTo().assertIsDisplayed()
        capture("settings_debug_sent_en_light.png")
    }

    @Test
    fun `debug screen after a limited report shows the warning notice`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            reportResult = ReportProblemResult.Failed(ErrorCodes.CLIENT_DIAGNOSTICS_LIMITED),
        )

        compose.onNodeWithText("Too many reports from this account. Try again later.")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_limited_en_light.png")
    }

    @Test
    fun `debug screen after an offline report shows the info notice`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            reportResult = ReportProblemResult.Failed(ErrorCodes.NO_ANSWER),
        )

        compose.onNodeWithText("No connection to this Dive Hub. Try again later.")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_report_offline_en_light.png")
    }

    @Test
    fun `debug screen after a failed report shows the danger notice`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            reportResult = ReportProblemResult.Failed("http_500"),
        )

        compose.onNodeWithText("Could not send diagnostics. Try again later.")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_report_failed_en_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the debug queue counts break between groups in English at 320 dp and 200 percent`() {
        renderDebug(darkTheme = false, enabled = true)

        compose.onNodeWithText("Sync queue").performScrollTo().assertIsDisplayed()
        capture("settings_debug_queue_narrow_en_2x.png")
    }

    @Test
    fun `the debug push row names a missing FCM token in English and light`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            push = PushStatus(PushState.TokenFailed, failureKind = PushFailureKind.FirebaseFailed),
        )

        compose.onNodeWithText("Not registered — no FCM token: Firebase failed")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_push_failed_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the debug push failure wraps in German at 320 dp and 200 percent`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            push = PushStatus(PushState.RegisterFailed, failureKind = PushFailureKind.FirebaseFailed),
        )

        compose.onNodeWithText("Nicht registriert – Registrierung fehlgeschlagen: Firebase ist fehlgeschlagen")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_push_failed_de_2x.png")
    }

    @Test
    fun `debug screen with push off in English and light`() {
        renderDebug(darkTheme = false, enabled = true, push = PushStatus(PushState.Off))

        compose.onNodeWithText("Not registered — push is switched off on this Dive Hub")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_push_off_en_light.png")
    }

    @Test
    fun `debug screen with missing notification permission offers allow notifications`() {
        renderDebug(darkTheme = false, enabled = true, push = PushStatus(PushState.PermissionMissing))

        compose.onNodeWithText("Allow notifications").performScrollTo().assertIsDisplayed()
        capture("settings_debug_push_permission_en_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `debug screen with missing notification permission in English and dark`() {
        renderDebug(darkTheme = true, enabled = true, push = PushStatus(PushState.PermissionMissing))

        compose.onNodeWithText("Allow notifications").performScrollTo().assertIsDisplayed()
        capture("settings_debug_push_permission_en_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the debug diagnostics row at 200 percent in English and light`() {
        renderDebug(darkTheme = false, enabled = true)

        compose.onNodeWithText("This Dive Hub accepts diagnostics.").assertIsDisplayed()
        capture("settings_debug_diagnostics_2x_en_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi", fontScale = 2f)
    fun `the debug diagnostics row at 200 percent in English and dark`() {
        renderDebug(darkTheme = true, enabled = true)

        compose.onNodeWithText("This Dive Hub accepts diagnostics.").assertIsDisplayed()
        capture("settings_debug_diagnostics_2x_en_dark.png")
    }

    @Test
    fun `debug screen with push not checked yet in English and light`() {
        renderDebug(darkTheme = false, enabled = true, push = PushStatus(PushState.Unknown))

        compose.onNodeWithText("Not registered — not checked yet").performScrollTo().assertIsDisplayed()
        capture("settings_debug_push_unknown_en_light.png")
    }

    @Test
    fun `debug screen with a queue needing attention in English and light`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            queue = SettingsQueueState(pending = 3, failed = 1, conflicted = 2),
        )

        compose.onNodeWithText("Waiting:\u00A03\u00A0· Failed:\u00A01\u00A0· To\u00A0decide:\u00A02")
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_attention_en_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `debug screen with a long push failure in German and light`() {
        renderDebug(
            darkTheme = false,
            enabled = true,
            push = PushStatus(
                PushState.RegisterFailed,
                failureKind = PushFailureKind.ServiceUnavailable,
            ),
        )

        compose.onNodeWithText(
            "Nicht registriert – Registrierung fehlgeschlagen: " +
                "Firebase ist vorübergehend nicht verfügbar, versuche es später erneut",
        )
            .performScrollTo()
            .assertIsDisplayed()
        capture("settings_debug_long_de_light.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the debug queue counts break between groups in German at 320 dp and 200 percent`() {
        renderDebug(darkTheme = false, enabled = true)

        compose.onNodeWithText("Synchronisierungswarteschlange").performScrollTo().assertIsDisplayed()
        capture("settings_debug_queue_narrow_de_2x.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the last settings row keeps the section rhythm above the bottom bar`() {
        render(darkTheme = false)
        compose.onNodeWithText("Debug").performScrollTo()
        compose.onNodeWithTag("settings_scroll").performTouchInput {
            swipe(start = Offset(width / 2f, height * 0.9f), end = Offset(width / 2f, 0f), durationMillis = 200)
        }
        compose.waitForIdle()
        val gap = compose.onRoot().getBoundsInRoot().bottom -
            compose.onNodeWithTag("settings_debug_row").getBoundsInRoot().bottom
        assertEquals(Spacing.s5.value, gap.value, 0.5f)
        capture("settings_bottom_spacing.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the last debug row keeps the section rhythm above the bottom bar`() {
        renderDebug(darkTheme = false, enabled = true, previews = 10)
        compose.onNodeWithText("Share local logs").performScrollTo()
        compose.onNodeWithTag("settings_debug_scroll").performTouchInput {
            swipe(start = Offset(width / 2f, height * 0.9f), end = Offset(width / 2f, 0f), durationMillis = 200)
        }
        compose.waitForIdle()
        val gap = compose.onRoot().getBoundsInRoot().bottom -
            compose.onNodeWithTag("settings_share_row").getBoundsInRoot().bottom
        assertEquals(Spacing.s5.value, gap.value, 0.5f)
        capture("settings_debug_bottom_spacing.png")
    }

    private fun render(
        darkTheme: Boolean,
        connected: Boolean = true,
        offline: Boolean = false,
        syncing: Boolean = false,
        syncedAt: String? = "2026-11-18T12:00:00Z",
        showScan: Boolean = false,
        instance: String = "https://dive.example",
        name: String = "Elena",
        email: String = "elena@example.com",
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                SettingsScreen(
                    state = SettingsUiState(
                        instanceUrl = instance,
                        syncedAt = syncedAt,
                        connected = connected,
                        offline = offline,
                        syncing = syncing,
                    ),
                    email = email,
                    name = name,
                    versionName = "0.1.0",
                    versionCode = 1001,
                    onChangeInstance = {},
                    onSyncNow = {},
                    onSignOut = {},
                    onOpenDebug = {},
                    showScan = showScan,
                    onOpenScan = {},
                    onSetPollingInterval = {},
                    onBack = {},
                )
            }
        }
    }

    private fun renderDebug(
        darkTheme: Boolean,
        enabled: Boolean?,
        count: Int = 12,
        previews: Int = 3,
        reporting: Boolean = false,
        reportResult: ReportProblemResult? = null,
        queue: SettingsQueueState = SettingsQueueState(pending = 2, failed = 0, conflicted = 0),
        push: PushStatus = PushStatus(
            PushState.Registered,
            deviceId = "4f2a91",
            lastSeenAt = "2026-12-19T13:02:00Z",
        ),
    ) {
        val messages = listOf(
            "Sync failed: no answer from server",
            "Dive 3f9a could not be saved (conflict)",
            "Push token refresh failed: timeout",
        )
        val diagnostics = SettingsDiagnosticsState(
            enabled = enabled,
            count = count,
            preview = List(previews) { index ->
                val message = messages[index % messages.size]
                DiagnosticEntry(
                    occurredAt = "2026-11-18T12:00:00Z",
                    level = if (index % 2 == 0) DiagnosticLevel.ERROR else DiagnosticLevel.WARN,
                    code = if (index % 2 == 0) "http_500" else "offline",
                    message = message,
                )
            },
            reporting = reporting,
            reportResult = reportResult,
        )
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                SettingsDebugScreen(
                    diagnostics = diagnostics,
                    push = push,
                    queue = queue,
                    onBack = {},
                    onReportProblem = {},
                    onShareLogs = {},
                    onOpenQueue = {},
                    onAllowNotifications = {},
                )
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
