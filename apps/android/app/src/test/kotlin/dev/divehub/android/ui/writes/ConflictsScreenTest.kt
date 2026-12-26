package dev.divehub.android.ui.writes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.shared.write.ConflictFieldView
import dev.divehub.shared.write.ConflictSide
import dev.divehub.shared.write.QueuedWriteView
import dev.divehub.shared.write.WriteDropReason
import dev.divehub.shared.write.WriteNotice
import dev.divehub.shared.write.WriteConflictView
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/** The device-vs-hub decision screen (ADR 0084 D3): both values, this phone preselected, nothing decided silently. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ConflictsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val resolved = mutableListOf<Pair<PendingAction.Resolution, Map<String, ConflictSide>>>()
    private var retries = 0

    @Test
    fun `conflict values read in the logbook's units`() {
        val context = RuntimeEnvironment.getApplication()

        assertEquals("45\u00A0min", conflictValueText(context, "set.durationSeconds", JsonPrimitive(2700), Locale.US, false))
        assertEquals("1\u00A0h 5\u00A0min", conflictValueText(context, "set.durationSeconds", JsonPrimitive(3900), Locale.US, false))
        assertEquals("24.8\u00A0m", conflictValueText(context, "set.maxDepthM", JsonPrimitive(24.8), Locale.US, false))
        assertEquals("81.4\u00A0ft", conflictValueText(context, "set.maxDepthM", JsonPrimitive(24.8), Locale.US, true))
        assertEquals("18\u00A0°C", conflictValueText(context, "set.waterTemperatureC", JsonPrimitive(18), Locale.US, false))
        assertEquals("Buddy", conflictValueText(context, "participants.diver-1", JsonPrimitive("buddy"), Locale.US, false))
    }

    @Test
    fun `a start conflict reads as the dive page reads it`() {
        val context = RuntimeEnvironment.getApplication()
        val start = buildJsonObject {
            put("at", JsonPrimitive("2026-11-24T06:00:00Z"))
            put("utcOffsetSeconds", JsonPrimitive(7200))
        }

        assertEquals(
            "Tue 24 Nov 2026, 08:00 (UTC+2)",
            conflictValueText(context, "set.startsAt", start, Locale.US, false),
        )
    }

    @Test
    fun `a start conflict is named Start whichever way the merge sets it`() {
        val context = RuntimeEnvironment.getApplication()

        assertEquals("Start", conflictFieldLabel(context, "set.startsAt"))
        assertEquals("Start", conflictFieldLabel(context, "reset.startsAt"))
        assertEquals("Start", conflictFieldLabel(context, "set.utcOffsetSeconds"))
    }

    @Test
    fun `an unknown field keeps the API's own value`() {
        val context = RuntimeEnvironment.getApplication()

        assertEquals(
            "some value",
            conflictValueText(context, "newField", JsonPrimitive("some value"), Locale.US, false),
        )
    }

    @Test
    fun `the screen names the dive and shows both sides of a field`() {
        render()

        compose.onNodeWithText("Changes on this phone").assertIsDisplayed()
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        compose.onNodeWithText("Notes").assertIsDisplayed()
        compose.onAllNodesWithText("This phone").onFirst().assertIsDisplayed()
        compose.onAllNodesWithText("The server").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Local note").assertIsDisplayed()
        compose.onNodeWithText("Server note").assertIsDisplayed()
    }

    @Test
    fun `keeping the selection without a change keeps this phone`() {
        render()

        compose.onNodeWithText("Keep selected").performClick()

        assertEquals(1, resolved.size)
        assertEquals(ConflictSide.ThisPhone, resolved.single().second["notes"])
        assertEquals(ConflictSide.ThisPhone, resolved.single().second["suit"])
    }

    @Test
    fun `choosing the server for one field keeps this phone for the other`() {
        render()

        compose.onNodeWithTag("conflict_notes_server").performClick()
        compose.onNodeWithText("Keep selected").performClick()

        val choices = resolved.single().second
        assertEquals(ConflictSide.Server, choices["notes"])
        assertEquals(ConflictSide.ThisPhone, choices["suit"])
    }

    @Test
    fun `use the server for everything decides every field at once`() {
        render()

        compose.onNodeWithText("Use the server’s for everything").performClick()

        val choices = resolved.single().second
        assertEquals(ConflictSide.Server, choices["notes"])
        assertEquals(ConflictSide.Server, choices["suit"])
    }

    @Test
    fun `a decision being sent keeps the pressed action pending and disables the rest`() {
        var state by mutableStateOf(
            WritesUiState(
                writeable = true,
                conflicted = 1,
                conflicts = listOf(conflict()),
            ),
        )
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                ConflictsScreen(
                    state = state,
                    units = "metric",
                    onBack = {},
                    onResolve = { action, choices ->
                        resolved += action to choices
                        state = state.copy(busy = true, inFlight = action)
                    },
                    onRetry = {},
                    onDismissNotices = {},
                    onOpenDive = {},
                )
            }
        }
        compose.onNodeWithText("Keep selected").performClick()
        assertEquals(1, resolved.size)
        assertEquals(PendingAction.Keep(7, 5), resolved.single().first)

        compose.onNodeWithText("Keep selected").assertIsDisplayed()
        compose.onNodeWithText("Keep selected").performClick()
        compose.onNodeWithText("Use the server’s for everything").assertIsNotEnabled()
        compose.onNodeWithTag("conflict_notes_server").assertIsNotEnabled()
        compose.onNodeWithText("Saving your choice.").assertIsDisplayed()
        assertEquals(1, resolved.size)
    }

    @Test
    fun `busy with a UseServer action on the second conflict shows the spinner on that button only`() {
        val first = conflict()
        val second = conflict().copy(entryId = 8, serverVersion = 6, diveNumber = 43)
        render(
            WritesUiState(
                writeable = true,
                conflicted = 2,
                conflicts = listOf(first, second),
                busy = true,
                inFlight = PendingAction.UseServer(second.entryId, second.serverVersion),
            ),
        )

        val spinner = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
        compose.onAllNodes(hasText("Keep selected") and spinner).assertCountEquals(0)
        val spinning = compose.onAllNodes(hasText("Use the server’s for everything") and spinner)
        spinning.assertCountEquals(1)
        val secondUseServer = compose.onAllNodesWithText("Use the server’s for everything")[1]
            .fetchSemanticsNode().boundsInRoot
        assertEquals(secondUseServer, spinning[0].fetchSemanticsNode().boundsInRoot)
        compose.onAllNodesWithText("Saving your choice.").assertCountEquals(1)
    }

    @Test
    fun `busy without a matching action leaves every button without a spinner`() {
        render(
            WritesUiState(
                writeable = true,
                conflicted = 2,
                conflicts = listOf(conflict(), conflict().copy(entryId = 8, serverVersion = 6, diveNumber = 43)),
                busy = true,
            ),
        )

        compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertCountEquals(0)
        compose.onAllNodesWithText("Saving your choice.").assertCountEquals(0)
        compose.onAllNodesWithText("Keep selected")[0].assertIsNotEnabled()
        compose.onAllNodesWithText("Use the server’s for everything")[0].assertIsNotEnabled()
    }

    @Test
    fun `the keep selected fill spans the field edges`() {
        render()

        val field = compose.onNodeWithTag("conflict_notes_this_phone").getUnclippedBoundsInRoot()
        val button = compose.onNode(hasText("Keep selected") and hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals("Keep selected visible left edge", field.left.value, (button.left + ButtonRingSpace).value, 1f)
        assertEquals("Keep selected visible right edge", field.right.value, (button.right - ButtonRingSpace).value, 1f)
    }

    @Test
    fun `a pending keep selected starts its reason on the button's fill edge`() {
        render(
            WritesUiState(
                writeable = true,
                conflicted = 1,
                conflicts = listOf(conflict()),
                busy = true,
                inFlight = PendingAction.Keep(7, 5),
            ),
        )

        val button = compose.onNode(hasText("Keep selected") and hasClickAction()).getUnclippedBoundsInRoot()
        val why = compose.onNodeWithText("Saving your choice.").getUnclippedBoundsInRoot()
        assertEquals("reason left edge", (button.left + ButtonRingSpace).value, why.left.value, 1f)
    }

    @Test
    fun `busy with Retry shows the spinner on the retry button`() {
        render(
            WritesUiState(
                writeable = true,
                failed = 1,
                queued = listOf(
                    QueuedWriteView(entryId = 9, fields = listOf("notes"), failed = true, diveNumber = 44),
                ),
                busy = true,
                inFlight = PendingAction.Retry,
            ),
        )

        compose.onNode(
            hasText("Try again") and hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate),
        ).assertIsDisplayed()
    }

    @Test
    fun `a failed save is a live danger notice`() {
        render(
            WritesUiState(
                writeable = true,
                conflicted = 1,
                conflicts = listOf(conflict()),
                actionFailed = true,
            ),
        )

        compose.onNodeWithText("Your choice couldn’t be saved. Try again.")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
    }

    @Test
    fun `a waiting queue lists the thing and the fields it carries`() {
        render(
            WritesUiState(
                writeable = true,
                pending = 1,
                queued = listOf(
                    QueuedWriteView(
                        entryId = 8,
                        fields = listOf("notes", "set.durationSeconds"),
                        failed = false,
                        diveNumber = 43,
                    ),
                ),
            ),
        )

        compose.onNodeWithText("Waiting to sync").assertIsDisplayed()
        compose.onNodeWithText("Dive 43").assertIsDisplayed()
        compose.onNodeWithText("Notes, Duration").assertIsDisplayed()
    }

    @Test
    fun `a failed queue entry is named and offers a retry`() {
        render(
            WritesUiState(
                writeable = true,
                failed = 1,
                queued = listOf(
                    QueuedWriteView(
                        entryId = 9,
                        fields = listOf("notes"),
                        failed = true,
                        diveNumber = 44,
                    ),
                ),
            ),
        )

        compose.onNodeWithText("Couldn’t be sent").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun `a dropped change is named and can be dismissed`() {
        var dismissed = 0
        render(
            state = WritesUiState(
                writeable = true,
                notices = listOf(
                    WriteNotice(
                        entityType = "dive",
                        entityId = "dive-1",
                        status = 404,
                        reason = WriteDropReason.NotFound,
                    ),
                ),
            ),
            onDismissNotices = { dismissed += 1 },
        )

        compose.onNodeWithText("Changes not applied").assertIsDisplayed()
        compose.onNodeWithText("A dive was deleted on the server. Your change was not applied.")
            .assertIsDisplayed()
        compose.onNodeWithText("Dismiss").performClick()

        assertEquals(1, dismissed)
    }

    @Test
    fun `a refused scan names the refusal rather than a deleted dive`() {
        render(
            state = WritesUiState(
                writeable = true,
                notices = listOf(
                    WriteNotice(
                        entityType = "scan",
                        entityId = "scan-1",
                        status = 422,
                        reason = WriteDropReason.Refused,
                    ),
                ),
            ),
        )

        compose.onNodeWithText("The server refused this change. It was not applied.")
            .assertIsDisplayed()
        compose.onNodeWithText("A dive was deleted on the server. Your change was not applied.")
            .assertDoesNotExist()
    }

    @Test
    fun `a merged dive is named and can be opened from the notice`() {
        var opened: String? = null
        render(
            state = WritesUiState(
                writeable = true,
                notices = listOf(
                    WriteNotice(
                        entityType = "dive",
                        entityId = "dive-1",
                        status = 404,
                        reason = WriteDropReason.NotFound,
                        mergedInto = "dive-9",
                        mergedIntoNumber = 9,
                    ),
                ),
            ),
            onOpenDive = { opened = it },
        )

        compose.onNodeWithText("This dive was merged into Dive 9. Your change was not applied.")
            .assertIsDisplayed()
        compose.onNodeWithText("Open dive").performClick()

        assertEquals("dive-9", opened)
    }

    @Test
    fun `an empty queue explains that nothing needs a decision`() {
        render(WritesUiState(writeable = true))

        compose.onNodeWithText("Nothing to sync or decide").assertIsDisplayed()
        compose.onNodeWithText("No change on this phone is waiting to sync or for a decision.").assertIsDisplayed()
    }

    private fun render(
        state: WritesUiState = WritesUiState(
            writeable = true,
            conflicted = 1,
            conflicts = listOf(conflict()),
        ),
        onDismissNotices: () -> Unit = {},
        onOpenDive: (String) -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                ConflictsScreen(
                    state = state,
                    units = "metric",
                    onBack = {},
                    onResolve = { action, choices -> resolved += action to choices },
                    onRetry = { retries += 1 },
                    onDismissNotices = onDismissNotices,
                    onOpenDive = onOpenDive,
                )
            }
        }
    }

    private fun conflict() = WriteConflictView(
        entryId = 7,
        entityType = "dive",
        entityId = "dive-1",
        serverVersion = 5,
        diveNumber = 42,
        fields = listOf(
            ConflictFieldView(
                field = "notes",
                base = JsonPrimitive("Base note"),
                server = JsonPrimitive("Server note"),
                local = JsonPrimitive("Local note"),
            ),
            ConflictFieldView(
                field = "suit",
                base = JsonPrimitive("wet"),
                server = JsonPrimitive("dry"),
                local = JsonPrimitive("semi-dry"),
                localAction = "value",
            ),
        ),
    )
}
