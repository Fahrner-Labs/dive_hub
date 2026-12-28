package dev.divehub.android.ui.dive

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.api.models.DiveView
import dev.divehub.api.models.DiveViewCylindersItem
import dev.divehub.api.models.DiveViewCylindersItemGas
import dev.divehub.api.models.DiveViewCylindersItemSeries
import dev.divehub.api.models.DiveViewFromRecording
import dev.divehub.api.models.DiveViewFromRecordingStartsAt
import dev.divehub.api.models.DiveViewParticipantsItem
import dev.divehub.api.models.DiveViewLeadItem
import dev.divehub.api.models.DiveViewRecordingsItem
import dev.divehub.api.models.DiveViewRecordingsItemDevice
import dev.divehub.api.models.DiveViewRecordingsItemSummary
import dev.divehub.api.models.DiveViewSite
import dev.divehub.api.models.DiveViewSuit
import dev.divehub.api.models.DiveViewValues
import dev.divehub.api.models.DiveViewValuesStartsAt
import dev.divehub.api.models.DiveViewWeightingFeedback
import kotlinx.serialization.json.JsonPrimitive
import dev.divehub.shared.dive.DiveEditDraft
import dev.divehub.shared.dive.pressureSeriesOptions
import dev.divehub.shared.store.DiveSite
import dev.divehub.shared.store.Diver
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The edit screen's contract-visible states as pictures: a synced Dive being edited, the site picker in its list, no-match
 * and dark states, an edited value with its "use the recording's value" way back, the destructive verbs' not-available
 * note, dark at the top and at the weighting and more actions, and German at 200 % on a narrow phone at the top, over
 * the value fields, at the Notes field and at the true foot. Rendered from a fixed state, so a drawing change shows up
 * as a changed image.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DiveEditScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a synced dive opens for editing`() {
        render(state(draft = DiveEditDraft.of(dive())))

        compose.onNodeWithText("Edit dive").assertExists()
        compose.onNodeWithText("Lighthouse Reef").assertExists()
        capture("dive_edit_light.png")
    }

    @Test
    fun `an edited value says what the recording had and offers its value back`() {
        render(state(draft = DiveEditDraft.of(dive(overrides = listOf("maxDepthM")))))

        compose.onNodeWithText("edited · recording: 20.0\u00A0m").assertExists()
        compose.onNodeWithText("Use the recording’s value").assertExists()
        capture("dive_edit_edited.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w600dp-h891dp-xxhdpi")
    fun `the recording value action starts s2 after the hint`() {
        render(state(draft = DiveEditDraft.of(dive(overrides = listOf("maxDepthM")))))

        val hint = compose.onNodeWithText("edited · recording: 20.0\u00A0m").getUnclippedBoundsInRoot()
        val action = compose.onNodeWithText("Use the recording’s value", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("the action shares the hint's line: hint=$hint action=$action", action.top < hint.bottom)
        assertEquals(hint.right.value + Spacing.s2.value, action.left.value, 1f)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the recording value action wraps to the field edge in german at two hundred percent`() {
        render(
            state(draft = DiveEditDraft.of(dive(overrides = listOf("maxDepthM")))),
            fontScale = 2f,
        )

        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasText("bearbeitet", substring = true))
        val hint = compose.onNodeWithText("bearbeitet", substring = true).getUnclippedBoundsInRoot()
        val action = compose.onNodeWithText("Wert der Aufzeichnung verwenden", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("the action wraps below the hint: hint=$hint action=$action", action.top.value >= hint.bottom.value - 0.5f)
        assertEquals(hint.left.value, action.left.value, 1f)
    }

    @Test
    fun `the add actions span the field edges`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        listOf("Add a participant", "Add a cylinder", "Add lead").forEach { label ->
            compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText(label))
            assertAddButtonSpansFields(
                compose.onNode(hasText(label) and hasClickAction()).getUnclippedBoundsInRoot(),
                label,
            )
        }
    }

    @Test
    fun `the loading add actions span the field edges`() {
        render(state(draft = null, loading = true))
        compose.mainClock.advanceTimeBy(250)

        listOf("dive_edit_skeleton_add_participant", "dive_edit_skeleton_add_cylinder").forEach { tag ->
            compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
            assertAddButtonSpansFields(compose.onNodeWithTag(tag).getUnclippedBoundsInRoot(), tag)
        }
    }

    private fun assertAddButtonSpansFields(button: DpRect, name: String) {
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val contentLeft = root.left + EditGutter + Spacing.s4
        val contentRight = root.right - EditGutter - Spacing.s4
        assertEquals("$name left edge", (contentLeft - ButtonRingSpace).value, button.left.value, 1f)
        assertEquals("$name right edge", (contentRight + ButtonRingSpace).value, button.right.value, 1f)
        assertTrue("$name keeps a 48 dp target: $button", button.bottom.value - button.top.value >= 48f)
    }

    @Test
    fun `the site picker lists the cached sites and the current one`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openSitePicker()

        compose.onNodeWithText("Blue Hole").assertExists()
        compose.onAllNodesWithText("Egypt · Red Sea").assertCountEquals(2)
        compose.onNode(
            hasText("Lighthouse Reef") and hasClickAction() and
                SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
        ).assertIsSelected()
        capture("dive_edit_site_picker.png")
    }

    @Test
    fun `the site picker's no-match state hides the no-site row`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openSitePicker()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a dive site")).performTextInput("xyz")

        compose.onNodeWithText("No dive sites match").assertExists()
        compose.onNodeWithText("No dive site").assertDoesNotExist()
        compose.onNodeWithText("Clear the search").assertExists().performClick()
        compose.onNodeWithText("Blue Hole").assertExists()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a dive site")).performTextInput("xyz")
        capture("dive_edit_site_picker_no_match.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the site picker follows the dark theme`() {
        render(state(draft = DiveEditDraft.of(dive())), darkTheme = true)

        openSitePicker()
        compose.onNode(
            hasText("Lighthouse Reef") and hasClickAction() and
                SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
        ).assertIsSelected()
        capture("dive_edit_site_picker_dark.png")
    }

    @Test
    fun `the destructive verbs say they are not available on this device`() {
        render(state(draft = DiveEditDraft.of(dive())))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("More actions"))
        compose.onNodeWithText("Deleting, merging, moving and appending aren’t available on this device yet.")
            .assertExists()
        capture("dive_edit_more_actions.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the editor follows the dark theme`() {
        render(state(draft = DiveEditDraft.of(dive())), darkTheme = true)

        capture("dive_edit_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the weighting and the more actions follow the dark theme`() {
        render(state(draft = DiveEditDraft.of(dive(overrides = listOf("maxDepthM")))), darkTheme = true)

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("More actions"))
        capture("dive_edit_dark_actions.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the editor at two hundred percent in german`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        compose.onNodeWithText("Tauchgang bearbeiten").assertExists()
        capture("dive_edit_de_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the disabled save reason fits on one line in german at two hundred percent`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        compose.onNodeWithText("Keine Änderungen.").assertExists()
        assertEquals("the reason fits on one line", 1, textLayout("Keine Änderungen.").lineCount)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the save bar stacks the save fill, cancel label and reason on the gutter edges in german`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val gutterLeft = (root.left + EditGutter).value
        val gutterRight = (root.right - EditGutter).value
        val cancel = compose.onNodeWithText("Abbrechen", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val save = compose.onNode(hasText("Speichern") and hasClickAction()).getUnclippedBoundsInRoot()
        val reason = compose.onNodeWithText("Keine Änderungen.", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val reasonLayout = textLayout("Keine Änderungen.")
        val reasonStart = reason.left.value + reasonLayout.getLineLeft(0) / compose.density.density

        assertEquals("Save fill left edge", gutterLeft, (save.left + ButtonRingSpace).value, 1f)
        assertEquals("Save fill right edge", gutterRight, (save.right - ButtonRingSpace).value, 1f)
        assertEquals("Cancel label start", gutterLeft, cancel.left.value, 1f)
        assertEquals("Reason start", gutterLeft, reasonStart, 1f)
    }

    @Test
    fun `the save bar puts cancel on the left gutter edge and save and reason on the right at normal text`() {
        render(state(draft = DiveEditDraft.of(dive())))

        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val gutterLeft = (root.left + EditGutter).value
        val gutterRight = (root.right - EditGutter).value
        val cancel = compose.onNodeWithText("Cancel", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val save = compose.onNode(hasText("Save") and hasClickAction()).getUnclippedBoundsInRoot()
        val reason = compose.onNodeWithText("No changes to save.", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val reasonLayout = textLayout("No changes to save.")
        val reasonEnd = reason.left.value + reasonLayout.getLineRight(0) / compose.density.density

        assertEquals("Cancel label start", gutterLeft, cancel.left.value, 1f)
        assertEquals("Save fill right edge", gutterRight, (save.right - ButtonRingSpace).value, 1f)
        assertEquals("Reason end", gutterRight, reasonEnd, 1f)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the dive number label hyphenates at its compound joint in german at two hundred percent`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        val labelNode = compose.onNode(hasText("Tauchgangs", substring = true), useUnmergedTree = true)
        val nodeText = labelNode.fetchSemanticsNode().config[SemanticsProperties.Text]
            .joinToString("") { it.text }
        assertEquals("Tauchgangsnummer", nodeText.replace("\u00AD", ""))
        val layouts = mutableListOf<TextLayoutResult>()
        labelNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map {
            text.substring(layout.getLineStart(it), layout.getLineEnd(it)).replace("\u00AD", "")
        }
        assertTrue("the label wraps: $lines", layout.lineCount > 1)
        assertEquals("the first line breaks at the compound joint: $lines", "Tauchgangs", lines.first().trimEnd('-'))
        assertEquals("the remainder follows on the second line: $lines", "nummer", lines.drop(1).joinToString(""))
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the value fields at two hundred percent in german`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasText("Mittlere Tiefe"))
        capture("dive_edit_de_narrow_2x_values.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the notes field at two hundred percent in german`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasContentDescription("Notizen"))
        capture("dive_edit_de_narrow_2x_notes.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the foot at two hundred percent in german`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasText("Weitere Aktionen"))
        compose.onNodeWithText(
            "Löschen, Zusammenführen, Verschieben und Anhängen sind auf diesem Gerät noch nicht verfügbar.",
        ).assertExists()
        capture("dive_edit_de_narrow_2x_foot.png")
    }

    @Test
    fun `the cylinders are editable as an ordered list`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Cylinders"))
        compose.onNodeWithText("Cylinder 1").assertExists()
        compose.onNodeWithText("Cylinder 2").assertExists()
        compose.onNodeWithText("from a tank pod").assertExists()
        capture("dive_edit_cylinders.png")
    }

    @Test
    fun `the lead is editable with its placements and total`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Total 5 kg"))
        compose.onNodeWithText("Total 5 kg").assertExists()
        capture("dive_edit_lead.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the cylinders follow the dark theme`() {
        val dive = dive(withGear = true)
        render(
            state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)),
            darkTheme = true,
        )

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Cylinders"))
        capture("dive_edit_cylinders_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the cylinders at two hundred percent in german`() {
        val dive = dive(withGear = true)
        render(
            state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)),
            fontScale = 2f,
        )

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Flaschen"))
        capture("dive_edit_de_narrow_2x_cylinders.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the lead at two hundred percent in german`() {
        val dive = dive(withGear = true)
        render(
            state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)),
            fontScale = 2f,
        )

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasContentDescription("Blei 1 entfernen"))
        capture("dive_edit_de_narrow_2x_lead.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the cylinders at three hundred and twenty dp`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Cylinders"))
        capture("dive_edit_cylinders_320.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h891dp-xxhdpi")
    fun `the cylinders at three hundred and sixty dp`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Cylinders"))
        capture("dive_edit_cylinders_360.png")
    }

    @Test
    fun `an invalid cylinder is explained under its pressure fields and holds the save`() {
        val dive = dive(withGear = true)
        val opened = DiveEditDraft.of(dive)
        val draft = opened.setCylinders(
            opened.cylinders.mapIndexed { index, cylinder ->
                if (index == 0) cylinder.copy(startPressureBar = 70.0, endPressureBar = 220.0) else cylinder
            },
        )
        render(state(draft = draft, seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasText("The end pressure is above the start pressure."))
        compose.onNodeWithText("The end pressure is above the start pressure.").assertExists()
        compose.onNodeWithText("Fix the cylinder errors before saving.").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        capture("dive_edit_cylinders_invalid.png")
    }

    @Test
    fun `an empty cylinders section offers the add action`() {
        val dive = dive(withGear = true)
        val draft = DiveEditDraft.of(dive).setCylinders(emptyList())
        render(state(draft = draft, seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("No cylinders yet."))
        compose.onNodeWithText("No cylinders yet.").assertExists()
        capture("dive_edit_cylinders_empty.png")
    }

    @Test
    fun `the second cylinder and add action are reachable`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Add a cylinder"))
        compose.onNodeWithText("Cylinder 2").assertExists()
        capture("dive_edit_cylinders_add.png")
    }

    @Test
    fun `a cylinder can be removed from its heading`() {
        val dive = dive(withGear = true)
        render(state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasContentDescription("Remove cylinder 2"))
        compose.onNodeWithContentDescription("Remove cylinder 2").assertExists()
        capture("dive_edit_cylinders_remove.png")
    }

    @Test
    fun `the cylinders show imperial pressures`() {
        val dive = dive(withGear = true)
        render(
            state(draft = DiveEditDraft.of(dive), seriesOptions = pressureSeriesOptions(dive.recordings)),
            units = "imperial",
        )

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Cylinders"))
        capture("dive_edit_cylinders_imperial.png")
    }

    @Test
    fun `the participants section lists people with their roles and says what a joint dive does`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText(jointNote))
        compose.onNodeWithText("Anna").assertExists()
        compose.onNodeWithText("Ben").assertExists()
        compose.onNodeWithText(jointNote).assertExists()
        compose.onNodeWithContentDescription("Change the role for Anna").assertExists()
        compose.onNodeWithContentDescription("Remove Anna").assertExists()
        capture("dive_edit_participants.png")
    }

    @Test
    fun `the roster says when nobody else is listed`() {
        render(state(draft = DiveEditDraft.of(dive())))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Add a participant"))
        compose.onNodeWithText("No one else listed yet.").assertExists()
        capture("dive_edit_participants_empty.png")
    }

    @Test
    fun `adding someone searches the divers the store knows and says the names are shared`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))))

        openAddParticipant()

        compose.onNodeWithText(sharedHint).assertExists()
        compose.onNodeWithText("Cleo").assertExists()
        // A Diver the User keeps but does not own is still "You manage this diver", never another User's.
        compose.onAllNodesWithText("You manage this diver").assertCountEquals(2)
        compose.onNodeWithText("Another user’s diver").assertDoesNotExist()
        compose.onNode(hasText("Instructor") and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        capture("dive_edit_participant_add.png")
    }

    @Test
    fun `the add sheet with no cached divers still offers the live search`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people())), divers = emptyList()))

        openAddParticipant()

        compose.onNodeWithText(
            "Type a name to search every diver. To add someone new, use the web.",
        ).assertExists()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).assertExists()
        capture("dive_edit_participant_add_no_cached.png")
    }

    @Test
    fun `offline with no cached divers says how to search and add`() {
        render(
            state(draft = DiveEditDraft.of(dive(participants = people())), online = false, divers = emptyList()),
        )

        openAddParticipant()

        compose.onNodeWithText(
            "No other divers on this device. Connect to search every diver; to add someone new, use the web.",
        ).assertExists()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).assertDoesNotExist()
        capture("dive_edit_participant_add_offline_no_cached.png")
    }

    @Test
    fun `offline the add sheet lists only the cached divers and says so`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people())), online = false))

        openAddParticipant()

        compose.onNodeWithText(
            "Offline: only the divers on this device. Connect to search every diver.",
        ).assertExists()
        compose.onNodeWithText("Cleo").assertExists()
        capture("dive_edit_participant_add_offline.png")
    }

    @Test
    fun `live search results say whose logbook each diver is in`() {
        render(
            state(
                draft = DiveEditDraft.of(dive(participants = people())),
                participantSearch = DiverSearchState.Found(
                    "a",
                    listOf(
                        DiverChoice("diver-4", "Anna", managed = true, external = false),
                        DiverChoice("diver-5", "Mara", managed = false, external = false),
                        DiverChoice("diver-6", "Cara", managed = false, external = true),
                    ),
                ),
            ),
        )

        openAddParticipant()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).performTextInput("a")

        compose.onNodeWithText("You manage this diver").assertExists()
        compose.onNodeWithText("Another user’s diver").assertExists()
        compose.onNodeWithText("External diver").assertExists()
        capture("dive_edit_participant_search.png")
    }

    @Test
    fun `a live search with no match says so and points to the web for someone new`() {
        render(
            state(
                draft = DiveEditDraft.of(dive(participants = people())),
                participantSearch = DiverSearchState.Found("Zed", emptyList()),
            ),
        )

        openAddParticipant()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).performTextInput("Zed")

        compose.onNodeWithText("No divers match").assertExists()
        compose.onNodeWithText("To add someone new, use the web.").assertExists()
        capture("dive_edit_participant_add_no_match.png")
    }

    @Test
    fun `a failed search says it failed instead of claiming no divers match`() {
        render(
            state(
                draft = DiveEditDraft.of(dive(participants = people())),
                participantSearch = DiverSearchState.Failed("Zed"),
            ),
        )

        openAddParticipant()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).performTextInput("Zed")

        compose.onNodeWithText(
            "Couldn’t search every diver. Showing the divers on this device.",
        ).assertExists()
        compose.onNodeWithText("No divers match").assertDoesNotExist()
        capture("dive_edit_participant_add_failed.png")
    }

    @Test
    fun `the searching skeleton stays for its minimum after a fast answer`() {
        val ui = mutableStateOf(
            state(
                draft = DiveEditDraft.of(dive(participants = people())),
                participantSearch = DiverSearchState.Searching("Zed"),
            ),
        )
        renderState(ui)

        openAddParticipant()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).performTextInput("Zed")
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(151)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading…").assertExists()

        ui.value = ui.value.copy(participantSearch = DiverSearchState.Found("Zed", emptyList()))
        compose.mainClock.advanceTimeBy(50)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNodeWithText("No divers match").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading…").assertDoesNotExist()
        compose.onNodeWithText("No divers match").assertExists()
    }

    @Test
    fun `a search in flight says it is searching every diver`() {
        render(
            state(
                draft = DiveEditDraft.of(dive(participants = people())),
                participantSearch = DiverSearchState.Searching("Zed"),
            ),
        )

        openAddParticipant()
        compose.onNode(hasSetTextAction() and hasContentDescription("Find a diver")).performTextInput("Zed")

        compose.onNodeWithText("Searching every diver…").assertExists()
        compose.mainClock.advanceTimeBy(151)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading…").assertExists()
        capture("dive_edit_participant_add_searching.png")
    }

    @Test
    fun `changing a role opens a named choice`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))))

        openRoleSheet()

        compose.onNodeWithText("Role for Anna").assertExists()
        compose.onNodeWithText("Instructor").assertExists()
        compose.onNode(hasText("Instructor") and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        capture("dive_edit_participant_role.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the participants section follows the dark theme`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))), darkTheme = true)

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText(jointNote))
        capture("dive_edit_participants_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the add sheet follows the dark theme`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))), darkTheme = true)

        openAddParticipant()

        compose.onNodeWithText(sharedHint).assertExists()
        capture("dive_edit_participant_add_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the role choice follows the dark theme`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))), darkTheme = true)

        openRoleSheet()

        compose.onNodeWithText("Role for Anna").assertExists()
        capture("dive_edit_participant_role_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the participants at two hundred percent in german`() {
        render(
            state(draft = DiveEditDraft.of(dive(participants = peopleWithInstructor()))),
            fontScale = 2f,
        )

        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasContentDescription("Alexandra Winterhalter entfernen"))
        compose.onNodeWithText("Alexandra Winterhalter").assertExists()
        compose.onNodeWithText("Tauchlehrer").assertExists()
        capture("dive_edit_de_narrow_2x_participants.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the add sheet at two hundred percent in german`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))), fontScale = 2f)

        openAddParticipant(label = "Teilnehmende hinzufügen")

        compose.onNodeWithText("Taucher suchen").assertExists()
        compose.onNode(hasSetTextAction() and hasContentDescription("Taucher suchen")).assertExists()
        compose.onNode(hasText("Tauchlehrer") and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        capture("dive_edit_de_narrow_2x_participant_add.png")
        // The sheet is one scroll, so the list stays reachable when the header fills a 200 % viewport.
        compose.onNodeWithText("Cleo").performScrollTo().assertExists()
        compose.onNode(hasText("Sonst nichts über sie.", substring = true)).performScrollTo().assertIsDisplayed()
        capture("dive_edit_de_narrow_2x_participant_add_end.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the role choice at two hundred percent in german`() {
        render(state(draft = DiveEditDraft.of(dive(participants = people()))), fontScale = 2f)

        openRoleSheet(changeLabel = "Rolle für Anna ändern")

        compose.onNodeWithText("Rolle für Anna").assertExists()
        compose.onNodeWithText("Tauchlehrer").assertExists()
        capture("dive_edit_de_narrow_2x_participant_role.png")
    }

    @Test
    fun `loading keeps the group headings and labels and hides the save bar`() {
        render(state(draft = null, loading = true))
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithText("Values").assertExists()
        compose.onNodeWithText("Dive number").assertExists()
        compose.onNodeWithText("Start").assertExists()
        compose.onNodeWithText("Duration").assertExists()
        compose.onNodeWithText("Dive site").assertExists()
        compose.onNodeWithText("Participants").assertExists()
        compose.onNodeWithText("Cylinders").assertExists()
        compose.onNodeWithText("Weighting").assertExists()
        compose.onNodeWithText("Save").assertDoesNotExist()
        capture("dive_edit_loading.png")
    }

    @Test
    fun `a dive with little data shows the empty sections and their actions`() {
        render(state(draft = DiveEditDraft.of(dive(bare = true))))

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("No dive site"))
        compose.onNodeWithText("No dive site").assertExists()
        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("No one else listed yet."))
        compose.onNodeWithText("No one else listed yet.").assertExists()
        capture("dive_edit_bare.png")
        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("No cylinders yet."))
        compose.onNodeWithText("No cylinders yet.").assertExists()
        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Add lead"))
        compose.onNodeWithText("Add lead").assertExists()
        compose.onNode(hasText("Add lead") and hasClickAction()).performClick()
        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText("Where"))
        compose.onNodeWithText("Lead 1").assertExists()
        compose.onNodeWithText("Where").assertExists()
    }

    @Test
    fun `a dive that is not here shows the not found tile`() {
        render(state(draft = null, missing = true))

        compose.onNodeWithText("Dive not found").assertExists()
        compose.onNodeWithText("This dive doesn’t exist or isn’t yours.").assertExists()
        compose.onNodeWithText("Try again").assertExists()
        compose.onNodeWithText("Save").assertDoesNotExist()
        capture("dive_edit_missing.png")
    }

    @Test
    fun `an edit enables save and removes the reason`() {
        render(state(draft = DiveEditDraft.of(dive()).setNotes("Two barracuda, one turtle.")))

        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("No changes to save.").assertDoesNotExist()
        capture("dive_edit_dirty.png")
    }

    @Test
    fun `saving keeps the bar and shows the saving label`() {
        render(state(draft = DiveEditDraft.of(dive()).setNotes("Two barracuda, one turtle."), saving = true))

        compose.onNodeWithText("Saving").assertExists()
        capture("dive_edit_saving.png")
    }

    @Test
    fun `a failed save says so above the save bar`() {
        render(
            state(
                draft = DiveEditDraft.of(dive()).setNotes("Two barracuda, one turtle."),
                failed = true,
            ),
        )

        compose.onNodeWithText("The change couldn’t be saved on this device. Try again.").assertExists()
        capture("dive_edit_save_failed.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the long german form shows the longer place, notes and participant`() {
        val longPeople = listOf(
            DiveViewParticipantsItem(
                diverId = "clara",
                name = "Alexandra Katharina von Hohenzollern-Sigmaringen",
                role = "instructor",
            ),
            DiveViewParticipantsItem(diverId = "ben", name = "Ben", role = "guide"),
        )
        val longSite = "Ras Mohammed National Park, Shark and Yolanda Reef, Eastern Wall"
        render(
            state(
                draft = DiveEditDraft.of(dive(long = true, participants = longPeople)),
                sites = listOf(DiveSite(id = "site-1", name = longSite)),
            ),
        )

        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText(longSite))
        compose.onNodeWithText(
            "Ras Mohammed National Park, Shark and Yolanda Reef, Eastern Wall",
        ).assertExists()
        capture("dive_edit_long_de.png")
    }

    @Test
    fun `the date picker opens in the kit dialog`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openDatePicker()

        compose.onNodeWithText("Date").assertExists()
        compose.onNodeWithText("Set").assertExists()
        capture("dive_edit_date_dialog.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the date dialog in german at two hundred percent`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        openDatePicker(label = "Datum")

        compose.onAllNodesWithText("Datum").onFirst().assertExists()
        compose.onNodeWithText("Übernehmen").assertExists()
        capture("dive_edit_date_de_narrow_2x.png")
    }

    @Test
    fun `the date dialog spaces all seven weekday columns evenly`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openDatePicker()

        assertEvenWeekdayPitch()
    }

    @Test
    @Config(qualifiers = "w360dp-h891dp-xxhdpi")
    fun `the date dialog keeps even columns on a 360 dp screen`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openDatePicker()

        assertEvenWeekdayPitch()
        capture("dive_edit_date_360.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the date dialog switches to text input when the calendar would shrink too far`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        openDatePicker(label = "Datum")

        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).assertCountEquals(0)
        compose.onNode(hasSetTextAction() and hasText("Datum")).assertExists()
    }

    @Test
    fun `the date dialog follows the window width when it changes while open`() {
        var widthDp by mutableStateOf(411)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val configuration = Configuration(LocalConfiguration.current).apply { screenWidthDp = widthDp }
                CompositionLocalProvider(LocalConfiguration provides configuration) {
                    DiveEditScreen(
                        state = state(draft = DiveEditDraft.of(dive())),
                        units = "metric",
                        onBack = {},
                        onEdit = {},
                        onSave = {},
                        onRetry = {},
                        onSearchParticipants = {},
                        onResetParticipantSearch = {},
                    )
                }
            }
        }
        val days = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)

        openDatePicker()
        compose.onAllNodes(days).assertCountEquals(30)

        widthDp = 320
        compose.waitForIdle()
        compose.onAllNodes(days).assertCountEquals(0)
        compose.onNode(hasSetTextAction() and hasText("Date")).assertExists()

        widthDp = 411
        compose.waitForIdle()
        compose.onAllNodes(days).assertCountEquals(30)
    }

    // April 2026: the second row is a full week, from the 5th (weeks start on Sunday) or the 6th (Monday, German).
    // Every day cell carries the Selected state, so the list index is the day of the month minus one.
    private fun assertEvenWeekdayPitch(firstDay: Int = 5) {
        val days = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
        val centres = (firstDay - 1..firstDay + 5).map { index ->
            val bounds = days[index].getUnclippedBoundsInRoot()
            (bounds.left + bounds.right).value / 2f
        }
        val pitches = centres.zipWithNext { a, b -> b - a }
        val spread = pitches.max() - pitches.min()
        assertTrue("column pitches differ: $pitches", spread < 1f)
    }

    @Test
    fun `the time dialog opens in the kit dialog`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openTimePicker()

        compose.onNodeWithText("Time").assertExists()
        compose.onNodeWithText("Hour").assertExists()
        compose.onNodeWithText("Minute").assertExists()
        compose.onNodeWithText("24-hour clock, as your phone is set.").assertExists()
        compose.onNodeWithText("Set").assertIsEnabled()
        capture("dive_edit_time_dialog.png")
    }

    @Test
    fun `an invalid minute explains the error and disables set`() {
        render(state(draft = DiveEditDraft.of(dive())))

        openTimePicker()
        compose.onNode(hasSetTextAction() and hasContentDescription("Minute")).performTextReplacement("75")

        compose.onNodeWithText("Enter a minute from 00 to 59.").assertExists()
        compose.onNodeWithText("Enter a valid time.").assertDoesNotExist()
        compose.onNodeWithText("Set").assertIsNotEnabled()
        capture("dive_edit_time_error.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the time dialog in german at two hundred percent`() {
        render(state(draft = DiveEditDraft.of(dive())), fontScale = 2f)

        openTimePicker(label = "Uhrzeit")

        compose.onNodeWithText("Uhrzeit").assertExists()
        compose.onNodeWithText("Stunde").assertExists()
        compose.onNodeWithText("Minute").assertExists()
        compose.onNodeWithText("Übernehmen").assertExists()
        capture("dive_edit_time_de_narrow_2x.png")
    }

    @Test
    fun `leaving a dirty dive asks before discarding`() {
        var backs = 0
        render(
            state(draft = DiveEditDraft.of(dive()).setNotes("Two barracuda, one turtle.")),
            onBack = { backs++ },
        )

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Discard changes?").assertExists()
        compose.onNodeWithText("Keep editing").assertExists()
        compose.onNodeWithText("Discard").assertExists()
        capture("dive_edit_leave_dialog.png")

        compose.onNodeWithText("Keep editing").performClick()
        compose.onNodeWithText("Discard changes?").assertDoesNotExist()
        assertEquals(0, backs)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Discard").performClick()
        assertEquals(1, backs)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the leave dialog in german at two hundred percent stacks its actions`() {
        render(
            state(draft = DiveEditDraft.of(dive()).setNotes("Zwei Barrakudas, eine Schildkröte.")),
            fontScale = 2f,
        )

        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithText("Änderungen verwerfen?").assertExists()
        compose.onNodeWithText("Weiter bearbeiten").assertExists()
        compose.onNodeWithText("Verwerfen").assertExists()
        capture("dive_edit_leave_de_narrow_2x.png")
    }

    private fun people() = listOf(
        DiveViewParticipantsItem(diverId = "anna", name = "Anna", role = "buddy"),
        DiveViewParticipantsItem(diverId = "ben", name = "Ben", role = "guide"),
    )

    private fun peopleWithInstructor() = people() + DiveViewParticipantsItem(
        diverId = "clara",
        name = "Alexandra Winterhalter",
        role = "instructor",
    )

    private fun openAddParticipant(label: String = "Add a participant") {
        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasText(label))
        compose.onNode(hasText(label) and hasClickAction()).performClick()
    }

    private fun openSitePicker() {
        compose.onNodeWithTag("dive_edit_scroll")
            .performScrollToNode(hasContentDescription("Current site. Lighthouse Reef"))
        compose.onNodeWithContentDescription("Current site. Lighthouse Reef").performClick()
    }

    private fun openDatePicker(label: String = "Date") {
        compose.onNode(hasContentDescription(label, substring = true) and hasClickAction())
            .performScrollTo()
            .performClick()
    }

    private fun openTimePicker(label: String = "Time") {
        compose.onNode(hasContentDescription(label, substring = true) and hasClickAction())
            .performScrollTo()
            .performClick()
    }

    private fun openRoleSheet(changeLabel: String = "Change the role for Anna") {
        compose.onNodeWithTag("dive_edit_scroll").performScrollToNode(hasContentDescription(changeLabel))
        compose.onNodeWithContentDescription(changeLabel).performClick()
    }

    private val jointNote =
        "In a joint dive, someone you add here also appears on the other divers’ dives. Removing someone here " +
            "leaves them on the others."

    private val sharedHint =
        "Every user of this Dive Hub sees the names of all divers and what their SSI code says: name, e-mail and " +
            "leader number. Nothing else about them."

    private fun diver(id: String, name: String) = Diver(
        id = id,
        name = name,
        isOwn = false,
        external = false,
        apneaCounts = false,
        divesBefore = 0,
    )

    private fun render(
        state: DiveEditUiState,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        units: String = "metric",
        onBack: () -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    DiveEditScreen(
                        state = state,
                        units = units,
                        onBack = onBack,
                        onEdit = {},
                        onSave = {},
                        onRetry = {},
                        onSearchParticipants = {},
                        onResetParticipantSearch = {},
                    )
                }
            }
        }
    }

    private fun renderState(
        state: State<DiveEditUiState>,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        units: String = "metric",
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    DiveEditScreen(
                        state = state.value,
                        units = units,
                        onBack = {},
                        onEdit = {},
                        onSave = {},
                        onRetry = {},
                        onSearchParticipants = {},
                        onResetParticipantSearch = {},
                    )
                }
            }
        }
    }

    private fun state(
        draft: DiveEditDraft?,
        loading: Boolean = false,
        missing: Boolean = false,
        saving: Boolean = false,
        failed: Boolean = false,
        online: Boolean = true,
        divers: List<Diver> = listOf(diver("diver-2", "Bea"), diver("diver-3", "Cleo")),
        participantSearch: DiverSearchState = DiverSearchState.Idle,
        seriesOptions: List<dev.divehub.shared.dive.DiveEditSeriesOption> = emptyList(),
        sites: List<DiveSite> = listOf(
            DiveSite(
                id = "site-1",
                name = "Lighthouse Reef",
                countryCode = "EG",
                payloadJson = """{"id":"site-1","name":"Lighthouse Reef","position":null,"country":"EG","waterBody":"Red Sea","description":null,"maxDepthM":null,"waterType":null,"externalIds":[],"version":1,"diveCount":0,"inUse":false,"canDelete":true,"mergedInto":null}""",
            ),
            DiveSite(
                id = "site-2",
                name = "Blue Hole",
                countryCode = "EG",
                payloadJson = """{"id":"site-2","name":"Blue Hole","position":null,"country":"EG","waterBody":"Red Sea","description":null,"maxDepthM":null,"waterType":null,"externalIds":[],"version":1,"diveCount":0,"inUse":false,"canDelete":true,"mergedInto":null}""",
            ),
        ),
    ) = DiveEditUiState(
        loading = loading,
        missing = missing,
        saving = saving,
        failed = failed,
        draft = draft,
        originalSiteName = "Lighthouse Reef",
        sites = sites,
        divers = divers,
        ownerDiverId = "diver",
        participantSearch = participantSearch,
        seriesOptions = seriesOptions,
        online = online,
    )

    private fun dive(
        overrides: List<String> = emptyList(),
        withGear: Boolean = false,
        participants: List<DiveViewParticipantsItem> = emptyList(),
        bare: Boolean = false,
        long: Boolean = false,
    ) = DiveView(
        id = "d1",
        diverId = "diver",
        version = 3,
        values = DiveViewValues(
            number = 42,
            startsAt = DiveViewValuesStartsAt("2026-04-02T09:00:00Z", 7200),
            durationSeconds = 3_000.0,
            maxDepthM = 24.3,
            avgDepthM = 12.0,
            waterTemperatureC = 18.0,
        ),
        overrides = overrides,
        utcOffsetSource = "device",
        fromProvider = null,
        fromRecording = DiveViewFromRecording(
            startsAt = DiveViewFromRecordingStartsAt("2026-04-02T09:00:00Z", 7200),
            durationSeconds = 3_000.0,
            maxDepthM = 20.0,
            avgDepthM = 12.0,
            waterTemperatureC = 18.0,
        ),
        notes = when {
            bare -> null
            long -> "Strong current at the arch, so we turned early and stayed above 25 m for the whole second " +
                "half. Visibility about 30 m, thermocline at 18 m. Two eagle rays on the way up, one turtle during " +
                "the safety stop. Buddy had a cold start; sorted at 5 m. Note for next time: bring the longer hose."
            else -> "Two barracuda on the wreck."
        },
        site = when {
            bare -> null
            long -> DiveViewSite(
                "site-1",
                "Ras Mohammed National Park, Shark and Yolanda Reef, Eastern Wall",
            )
            else -> DiveViewSite("site-1", "Lighthouse Reef")
        },
        waterType = "salt",
        waterMismatch = null,
        position = null,
        recordings = if (withGear) {
            listOf(
                DiveViewRecordingsItem(
                    id = "recording-1",
                    isPrimary = true,
                    device = DiveViewRecordingsItemDevice("garmin", "Descent Mk3", "123"),
                    startsAt = "2026-04-02T09:00:00Z",
                    durationSeconds = 3_000.0,
                    maxDepthM = 24.3,
                    parser = "fit",
                    partOf = null,
                    summary = DiveViewRecordingsItemSummary(),
                    channels = listOf("depth", "tankPressure"),
                ),
            )
        } else {
            emptyList()
        },
        cylinders = if (withGear) {
            listOf(
                DiveViewCylindersItem(
                    volumeL = 12.0,
                    workingPressureBar = 232.0,
                    material = "steel",
                    gas = DiveViewCylindersItemGas(o2 = 21.0, he = 0.0),
                    startPressureBar = 220.0,
                    endPressureBar = 70.0,
                    fromPod = true,
                    series = DiveViewCylindersItemSeries("recording-1", "tankPressure"),
                ),
                DiveViewCylindersItem(
                    volumeL = 11.0,
                    workingPressureBar = 200.0,
                    material = "aluminium",
                    gas = DiveViewCylindersItemGas(o2 = 32.0, he = 0.0),
                    startPressureBar = 200.0,
                    endPressureBar = 90.0,
                    fromPod = false,
                    series = null,
                ),
            )
        } else {
            emptyList()
        },
        lead = when {
            bare -> emptyList()
            withGear -> listOf(
                DiveViewLeadItem(amountKg = 4.0, placement = "belt"),
                DiveViewLeadItem(amountKg = 1.0, placement = "trim"),
            )
            else -> listOf(DiveViewLeadItem(amountKg = 4.0, placement = "belt"))
        },
        leadTotalKg = when {
            bare -> null
            withGear -> 5.0
            else -> 4.0
        },
        weightingFeedback = if (bare) null else DiveViewWeightingFeedback(felt = "right", amountKg = null),
        suit = if (bare) null else DiveViewSuit("wetsuit", 5.0, JsonPrimitive(true), null),
        sac = null,
        sacMissing = null,
        participants = if (bare) emptyList() else participants,
        verificationCodes = emptyList(),
    )

    private fun textLayout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
