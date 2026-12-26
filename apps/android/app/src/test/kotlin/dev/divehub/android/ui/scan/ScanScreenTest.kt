package dev.divehub.android.ui.scan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.shared.store.ScanResult
import dev.divehub.shared.store.ScanStatus
import dev.divehub.shared.write.ReadCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The scanner's interactions (T11): a pasted code goes to the queue's reading unchanged, and a read's actions ask the
 * ViewModel for the write they lead to.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ScanScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a pasted code is sent as it is and the field is cleared`() {
        var scanned: String? = null
        render(ScanUiState(), onScan = { scanned = it })

        compose.onNodeWithText("Paste a code instead").performClick()
        compose.onNode(hasSetTextAction() and hasContentDescription("Paste a code")).performTextInput("  SSI;buddy;ada  ")
        compose.onNodeWithText("Read code").performClick()

        assertEquals("  SSI;buddy;ada  ", scanned)
    }

    @Test
    fun `the read action waits for a code and says why`() {
        render(ScanUiState())

        compose.onNodeWithText("Paste a code instead").performClick()
        compose.onNodeWithText("Read code").assertIsNotEnabled()
        compose.onNodeWithText("Paste a code to read it.").assertIsDisplayed()

        compose.onNode(hasSetTextAction() and hasContentDescription("Paste a code")).performTextInput("SSI;buddy;ada")
        compose.onNodeWithText("Read code").assertIsEnabled()
    }

    @Test
    fun `the live camera is the primary way to read a code and the picture sits beside it`() {
        var live = false
        render(ScanUiState(), onLiveScan = { live = true })

        compose.onNodeWithText("Scan with the camera").performClick()
        compose.onNodeWithText("Choose a picture").assertIsDisplayed()

        assertTrue(live)
    }

    @Test
    fun `the system camera is not offered any more`() {
        render(ScanUiState())

        compose.onNodeWithText("Take a picture").assertDoesNotExist()
    }

    @Test
    fun `a blocked camera is said as its own failure and points at the picture fallback`() {
        render(ScanUiState(error = ScanErrors.CAMERA_BLOCKED))

        compose.onNodeWithText("Camera access is blocked", substring = true).assertIsDisplayed()
        compose.onNodeWithText("choose a picture", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a blocked camera notice offers Android settings and a close`() {
        var settings = false
        var cleared = false
        render(
            ScanUiState(error = ScanErrors.CAMERA_BLOCKED),
            onOpenSettings = { settings = true },
            onClearError = { cleared = true },
        )

        compose.onNodeWithText("Open Android settings").performClick()
        compose.onNodeWithText("Close").performClick()

        assertTrue(settings)
        assertTrue(cleared)
    }

    @Test
    fun `the other camera failures carry no Android settings action`() {
        render(ScanUiState(error = ScanErrors.CAMERA_MISSING))

        compose.onNodeWithText("Open Android settings").assertDoesNotExist()
        compose.onNodeWithText("Close").assertIsDisplayed()
    }

    @Test
    fun `a device with no camera leads with the picture and drops the live scanner`() {
        var picture = false
        render(ScanUiState(error = ScanErrors.CAMERA_MISSING), onImage = { picture = true })

        compose.onNodeWithText("Scan with the camera").assertDoesNotExist()
        compose.onNodeWithText("Choose a picture").performClick()

        assertTrue(picture)
    }

    @Test
    fun `a blocked permission leads with the picture and drops the live scanner`() {
        render(ScanUiState(error = ScanErrors.CAMERA_BLOCKED))

        compose.onNodeWithText("Scan with the camera").assertDoesNotExist()
        compose.onNodeWithText("Choose a picture").assertIsDisplayed()
    }

    @Test
    fun `a soft denial keeps the live retry and offers the picture`() {
        render(ScanUiState(error = ScanErrors.CAMERA_DENIED))

        compose.onNodeWithText("Scan with the camera").assertIsDisplayed()
        compose.onNodeWithText("Choose a picture").assertIsDisplayed()
    }

    @Test
    fun `only an answer Android will not ask again is a blocked permission`() {
        assertEquals(CameraPermission.Granted, cameraPermission(granted = true, canAskAgain = false))
        assertEquals(CameraPermission.Denied, cameraPermission(granted = false, canAskAgain = true))
        assertEquals(CameraPermission.Blocked, cameraPermission(granted = false, canAskAgain = false))
    }

    @Test
    fun `a candidate's code is not taken by one tap and the new Diver starts selected`() {
        var taken: Triple<ScanResult, String?, Boolean>? = null
        render(ScanUiState(results = listOf(buddyRead(existing = false, candidate = true))), onTake = { found, id, create -> taken = Triple(found, id, create) })

        compose.onNodeWithText("Pick the Diver it belongs to, or add a new Diver.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Add Diver").performClick()

        assertNull(taken!!.second)
        assertTrue(taken!!.third)
    }

    @Test
    fun `a candidate can be chosen for the code`() {
        var taken: Triple<ScanResult, String?, Boolean>? = null
        render(ScanUiState(results = listOf(buddyRead(existing = false, candidate = true))), onTake = { found, id, create -> taken = Triple(found, id, create) })

        compose.onNodeWithText("Give the code to Ada Lovelace").performClick()
        compose.onNodeWithText("Add").performClick()

        assertEquals("diver-9", taken!!.second)
        assertEquals(false, taken!!.third)
    }

    @Test
    fun `a created outcome can be dismissed so the screen does not dead-end`() {
        var dismissed: ScanResult? = null
        val created = ScanResult(4, "2026-11-23T10:00:00Z", ScanStatus.Created, kind = "diver", name = "Ada Lovelace")
        render(ScanUiState(results = listOf(created)), onDismiss = { dismissed = it })

        compose.onNodeWithText("Diver added: Ada Lovelace.").assertIsDisplayed()
        compose.onNodeWithText("Dismiss").performClick()

        assertEquals(created, dismissed)
    }

    @Test
    fun `an existing outcome can be dismissed too`() {
        var dismissed: ScanResult? = null
        val existing = ScanResult(5, "2026-11-23T10:00:00Z", ScanStatus.Existing, kind = "centre", name = "Reef Diving")
        render(ScanUiState(results = listOf(existing)), onDismiss = { dismissed = it })

        compose.onNodeWithText("Already here: Reef Diving.").assertIsDisplayed()
        compose.onNodeWithText("Dismiss").performClick()

        assertEquals(existing, dismissed)
    }

    @Test
    fun `creating the centre a read found asks for the uuid the scan kept`() {
        var centre: ScanResult? = null
        val result = centreRead()
        render(ScanUiState(results = listOf(result)), onCreateCentre = { found, _ -> centre = found })

        compose.onNodeWithText("Add Dive centre").performClick()

        assertEquals(result, centre)
    }

    @Test
    fun `a known Diver's code takes it for that Diver after showing the changes`() {
        var taken: Triple<ScanResult, String?, Boolean>? = null
        val result = buddyRead()
        render(ScanUiState(results = listOf(result)), onTake = { found, id, create -> taken = Triple(found, id, create) })

        compose.onNodeWithText("Taking this code would change:").assertIsDisplayed()
        compose.onNodeWithText("E-mail").assertIsDisplayed()
        compose.onNodeWithText("old@example.com").assertIsDisplayed()
        compose.onNodeWithText("ada@example.com").assertIsDisplayed()
        compose.onNodeWithText("Update Ada Lovelace").performClick()

        assertEquals(result, taken!!.first)
        assertEquals("diver-1", taken!!.second)
        assertEquals(false, taken!!.third)
    }

    @Test
    fun `an unknown code asks who it is and a new Diver is the preselected answer`() {
        var taken: Triple<ScanResult, String?, Boolean>? = null
        val result = buddyRead(existing = false)
        render(ScanUiState(results = listOf(result)), onTake = { found, id, create -> taken = Triple(found, id, create) })

        compose.onNodeWithText("The code's account belongs to no Diver here yet.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Add Ada Lovelace as a new Diver").assertDoesNotExist()
        compose.onNodeWithText("Add Diver").performClick()

        assertNull(taken!!.second)
        assertTrue(taken!!.third)
    }

    @Test
    fun `a read waits for a decision only when it has an action`() {
        assertTrue(scanNeedsDecision(centreRead()))
        assertTrue(scanNeedsDecision(buddyRead()))
        assertTrue(scanNeedsDecision(buddyRead(existing = false)))
        assertFalse(scanNeedsDecision(ScanResult(3, "2026-11-23T10:00:00Z", ScanStatus.Failed, errorCode = "code_not_recognised")))
        val existingCentre = centreRead().copy(detailJson = """{"kind":"centre","centreNumber":"12345","name":"Reef Diving, Sharm","existing":{"id":"c-1","name":"Reef Diving, Sharm"}}""")
        assertFalse(scanNeedsDecision(existingCentre))
    }

    @Test
    fun `only the first pending result is the screen's loud action`() {
        val failed = ScanResult(3, "2026-11-23T10:00:00Z", ScanStatus.Failed, errorCode = "code_not_recognised")
        val centre = centreRead()
        val newDiver = buddyRead(existing = false).copy(id = 9)

        assertEquals(centre.id, scanLoudResultId(listOf(failed, centre, newDiver)))
        assertEquals(newDiver.id, scanLoudResultId(listOf(failed, newDiver)))
        assertNull(scanLoudResultId(listOf(failed)))
    }

    @Test
    fun `a refusal is a state on the scan, not a toast`() {
        val failed = ScanResult(3, "2026-11-23T10:00:00Z", ScanStatus.Failed, errorCode = "code_not_recognised")
        render(ScanUiState(results = listOf(failed)))

        compose.onNodeWithText("Not added: that is not a code Dive Hub knows.").assertIsDisplayed()
    }

    @Test
    fun `the read action fills span the field edges`() {
        render(ScanUiState())

        compose.onNodeWithText("Paste a code instead").performClick()
        val field = compose.onNode(hasSetTextAction() and hasContentDescription("Paste a code"))
            .getUnclippedBoundsInRoot()
        listOf("Scan with the camera", "Choose a picture").forEach { label ->
            val button = compose.onNode(hasText(label) and hasClickAction()).getUnclippedBoundsInRoot()
            assertEquals("$label visible left edge", field.left.value, (button.left + ButtonRingSpace).value, 1f)
            assertEquals("$label visible right edge", field.right.value, (button.right - ButtonRingSpace).value, 1f)
        }
    }

    @Test
    fun `the space from a result's dismiss label to the next hairline matches the F7 frame`() {
        render(
            ScanUiState(
                results = listOf(
                    ScanResult(7, "2026-11-23T10:00:00Z", ScanStatus.Created, kind = "diver", name = "Ada Lovelace"),
                    ScanResult(8, "2026-11-23T10:00:00Z", ScanStatus.Existing, kind = "centre", name = "Reef Diving"),
                ),
            ),
        )

        val label = compose.onAllNodesWithText("Dismiss", useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        val divider = compose.onNodeWithTag("scan_result_hairline").getUnclippedBoundsInRoot()
        assertEquals("Dismiss label to hairline", 41.1f, divider.top.value - label.bottom.value, 2f)
        val target = compose.onAllNodes(hasText("Dismiss") and hasClickAction())[0].getUnclippedBoundsInRoot()
        assertTrue("Dismiss keeps a 48 dp target", target.bottom.value - target.top.value >= 48f)
    }

    private fun centreRead() = ScanResult(
        id = 1,
        at = "2026-11-23T10:00:00Z",
        status = ScanStatus.Read,
        kind = "centre",
        entityId = "01930000-0000-7000-8000-000000000001",
        detailJson = """{"kind":"centre","centreNumber":"12345","name":"Reef Diving, Sharm","existing":null}""",
    )

    private fun buddyRead(existing: Boolean = true, candidate: Boolean = false) = ScanResult(
        id = 2,
        at = "2026-11-23T10:00:00Z",
        status = ScanStatus.Read,
        kind = "buddy",
        entityId = if (existing) "diver-1" else null,
        detailJson = if (existing) {
            """{"kind":"buddy","accountId":"ssi-1","firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","existing":{"id":"diver-1","name":"Ada Lovelace","canEdit":true,"changes":[{"field":"email","from":"old@example.com","to":"ada@example.com"}]},"candidates":[]}"""
        } else {
            val candidates = if (candidate) """[{"id":"diver-9","name":"Ada Lovelace"}]""" else "[]"
            """{"kind":"buddy","accountId":"ssi-1","firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","existing":null,"candidates":$candidates}"""
        },
    )

    private fun render(
        state: ScanUiState,
        onLiveScan: () -> Unit = {},
        onImage: () -> Unit = {},
        onScan: (String) -> Unit = {},
        onTake: (ScanResult, String?, Boolean) -> Unit = { _, _, _ -> },
        onCreateCentre: (ScanResult, ReadCode) -> Unit = { _, _ -> },
        onDismiss: (ScanResult) -> Unit = {},
        onOpenSettings: () -> Unit = {},
        onClearError: () -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                ScanScreen(
                    state = state,
                    onBack = {},
                    onLiveScan = onLiveScan,
                    onImage = onImage,
                    onScan = onScan,
                    onTake = onTake,
                    onCreateCentre = onCreateCentre,
                    onSync = {},
                    onDismiss = onDismiss,
                    onClearError = onClearError,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}
