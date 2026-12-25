package dev.divehub.android.ui.dive

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.ProfileChartHeight
import dev.divehub.api.models.DiveView
import dev.divehub.api.models.DiveViewCylindersItem
import dev.divehub.api.models.DiveViewCylindersItemGas
import dev.divehub.api.models.DiveViewFromRecording
import dev.divehub.api.models.DiveViewFromRecordingStartsAt
import dev.divehub.api.models.DiveViewLeadItem
import dev.divehub.api.models.DiveViewParticipantsItem
import dev.divehub.api.models.DiveViewPosition
import dev.divehub.api.models.DiveViewSac
import dev.divehub.api.models.DiveViewRecordingsItem
import dev.divehub.api.models.DiveViewRecordingsItemDevice
import dev.divehub.api.models.DiveViewRecordingsItemSummary
import dev.divehub.api.models.DiveViewRecordingsItemSummaryGasesItem
import dev.divehub.api.models.DiveViewRecordingsItemSummarySurfaceBreaksItem
import dev.divehub.api.models.DiveViewSite
import dev.divehub.api.models.DiveViewSuit
import dev.divehub.api.models.DiveViewValues
import dev.divehub.api.models.DiveViewValuesStartsAt
import dev.divehub.api.models.DiveViewWaterMismatch
import dev.divehub.api.models.DiveViewWeightingFeedback
import dev.divehub.api.models.NeighboursView
import dev.divehub.api.models.NeighboursViewNext
import dev.divehub.api.models.NeighboursViewPrevious
import dev.divehub.api.models.RecordingSamplesView
import dev.divehub.api.models.RecordingSamplesViewSeriesItem
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.logbook.ProviderDirectory
import kotlinx.serialization.json.JsonPrimitive
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The contract-visible dive-page states as pictures (client contract, Dives): an edited value with what the recording
 * says, the time-zone note, a Dive without a Recording, the water mismatch, and Surface breaks in the profile. They
 * are rendered from a fixed state, so a drawing change shows up as a changed image.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DiveDetailScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        // A still skeleton: the pulse is ADR 0064 motion, and a moving bar is not a stable golden.
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(previousZone)
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun `an edited value says what the recording had`() {
        render(
            state(
                dive = dive(
                    overrides = listOf("maxDepthM", "startsAt"),
                    fromRecording = fromRecording(maxDepthM = 20.0),
                ),
            ),
        )
        compose.onNodeWithText("edited · recording: 20.0\u00A0m").assertIsDisplayed()
        capture("dive_edited_mark.png")
    }

    @Test
    fun `the summary card leads with four figures including gas used`() {
        render(state(dive = dive()))
        compose.onNodeWithText("MAX DEPTH").assertIsDisplayed()
        compose.onNodeWithText("DURATION").assertIsDisplayed()
        compose.onNodeWithText("GAS USED").assertIsDisplayed()
        compose.onNodeWithText("AVERAGE DEPTH").assertIsDisplayed()
        compose.onNodeWithText("24.3").assertIsDisplayed()
        compose.onNodeWithText("50").assertIsDisplayed()
        compose.onNodeWithText("150").assertIsDisplayed()
        capture("dive_default.png")
    }

    @Test
    fun `the time zone note says where the offset came from`() {
        render(state(dive = dive(source = "position")))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Time zone from the dive’s position"))
        compose.onNodeWithText("Time zone from the dive’s position").assertIsDisplayed()
        capture("dive_time_zone_note.png")
    }

    @Test
    fun `a dive without a recording names the provider and what comes next`() {
        render(
            state(
                dive = dive(recordings = emptyList(), fromProvider = "ssi", waterType = null),
                neighbours = null,
            ),
        )
        compose.onNodeWithText("This dive has no recording.").assertIsDisplayed()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(
            hasText("When you import the dive computer’s file", substring = true),
        )
        compose.onNodeWithText(
            "No recording yet: this dive comes from your SSI logbook, typed in by hand. " +
                "When you import the dive computer’s file, its recording is added, and its values replace these.",
        ).assertIsDisplayed()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(
            hasText("The water type comes from the dive site. Choose a site to set it."),
        )
        compose.onNodeWithText(
            "The water type comes from the dive site. Choose a site to set it.",
        ).assertIsDisplayed()
        capture("dive_no_recording.png")
    }

    @Test
    fun `a water mismatch names both waters and how the depths read`() {
        render(
            state(
                dive = dive(
                    waterType = "fresh",
                    waterMismatch = DiveViewWaterMismatch(computer = "salt", site = "fresh", depthPercent = -2.0),
                ),
            ),
        )
        compose.onNodeWithTag("dive_scroll").performScrollToNode(
            hasText("Water type differs from the site"),
        )
        compose.onNodeWithText("Water type differs from the site").assertIsDisplayed()
        compose.onNodeWithText(
            "Your computer was set to salt water; this site is fresh water. " +
                "Its depths read about 2\u00A0% shallow.",
        ).assertIsDisplayed()
        capture("dive_water_mismatch.png")
    }

    @Test
    fun `surface breaks are a band in the profile with each break's length`() {
        render(
            state(
                dive = dive(
                    recordings = listOf(
                        recording(
                            breaks = listOf(
                                DiveViewRecordingsItemSummarySurfaceBreaksItem(30.0, 270.0),
                                DiveViewRecordingsItemSummarySurfaceBreaksItem(420.0, 540.0),
                            ),
                        ),
                    ),
                ),
                neighbours = NeighboursView(
                    previous = null,
                    next = NeighboursViewNext("d2"),
                    position = 1,
                    total = 312,
                ),
            ),
        )
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Surface break 4\u00A0min"))
        compose.onNodeWithText("Surface break 4\u00A0min").assertIsDisplayed()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Surface break 2\u00A0min"))
        compose.onNodeWithText("Surface break 2\u00A0min").assertIsDisplayed()
        capture("dive_surface_breaks.png")
    }

    @Test
    fun `scrubbing the profile reads the values at the touched position`() {
        render(state(dive = dive()))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        val before = compose.onNodeWithTag("dive_profile_chart").getBoundsInRoot()
        compose.onNodeWithTag("dive_profile_chart").performTouchInput {
            click(Offset(width * 0.5f, height / 2f))
        }
        assertEquals(before, compose.onNodeWithTag("dive_profile_chart").getBoundsInRoot())
        compose.onNodeWithText("Time").assertIsDisplayed()
        compose.onNodeWithText("Depth").assertIsDisplayed()
        compose.onNodeWithText("Temperature").assertIsDisplayed()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("EAN32, 12\u00A0L"))
        compose.onNodeWithText("EAN32, 12\u00A0L").assertIsDisplayed()
        compose.onNodeWithText("Deepest point").assertDoesNotExist()
        capture("dive_profile_scrub.png")
    }

    @Test
    fun `dragging across the profile moves the readout instead of switching dives`() {
        val opened = mutableListOf<String>()
        render(state(dive = dive()), onOpenDive = opened::add)
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        compose.onNodeWithTag("dive_profile_chart").performTouchInput {
            swipe(start = Offset(0f, height / 2f), end = Offset(width.toFloat(), height / 2f), durationMillis = 200)
        }
        assertTrue(opened.isEmpty())
        compose.onNodeWithText("50:00").assertIsDisplayed()
        compose.onNodeWithText("0.0\u00A0m").assertIsDisplayed()
        compose.onNodeWithText("50\u00A0bar").assertIsDisplayed()
    }

    @Test
    fun `a pager page with a stored profile draws its chart from the first frame`() {
        compose.mainClock.autoAdvance = false
        val next = neighbourDive()
        render(state(dive = dive(), nextDive = next, nextProfile = ProfileRead(samples = samples())))
        compose.onNodeWithTag("dive_pager").performTouchInput {
            down(Offset(width * 0.9f, height * 0.25f))
            moveTo(Offset(width * 0.7f, height * 0.25f))
            moveTo(Offset(width * 0.5f, height * 0.25f))
            moveTo(Offset(width * 0.3f, height * 0.25f))
            moveTo(Offset(width * 0.1f, height * 0.25f))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        assertNeighbourChartShown()
        compose.onNode(
            hasTestTag("dive_profile_chart") and hasAnyAncestor(hasTestTag("dive_next_page")),
        ).assert(hasContentDescription("Deepest point 24.3\u00A0m after 27\u00A0min; 50\u00A0min in total.", substring = true))
        compose.onNode(
            hasTestTag("dive_profile_chart") and hasAnyAncestor(hasTestTag("dive_next_page")),
        ).assert(hasContentDescription("Average 9.0\u00A0m", substring = true))
        capture("dive_neighbour_stored.png")
    }

    @Test
    fun `a pager page whose profile is pending keeps its chart slot from the first frame`() {
        compose.mainClock.autoAdvance = false
        val next = neighbourDive()
        render(state(dive = dive(), nextDive = next, nextProfile = ProfileRead(samplesPending = true)))
        compose.onNodeWithTag("dive_pager").performTouchInput {
            down(Offset(width * 0.9f, height * 0.25f))
            moveTo(Offset(width * 0.7f, height * 0.25f))
            moveTo(Offset(width * 0.5f, height * 0.25f))
            moveTo(Offset(width * 0.3f, height * 0.25f))
            moveTo(Offset(width * 0.1f, height * 0.25f))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        // The skeleton is still hidden during its 150 ms delay, but the chart slot is reserved from the first frame.
        val waiting = compose.onNodeWithTag("dive_profile_pending_slot").getBoundsInRoot()
        assertEquals(ProfileChartHeight.value, (waiting.bottom - waiting.top).value, 0.5f)
        compose.mainClock.advanceTimeBy(200)
        val shown = compose.onNodeWithTag("dive_profile_pending_slot").getBoundsInRoot()
        assertEquals(waiting.top.value, shown.top.value, 0.5f)
        assertEquals(waiting.bottom.value, shown.bottom.value, 0.5f)
        compose.onAllNodesWithText("The depth profile is still syncing; it appears when the sync finishes.").onFirst().assertExists()
        capture("dive_neighbour_pending.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the neighbour page with a stored profile follows the dark theme`() {
        renderNeighbourFrame(ProfileRead(samples = samples()), darkTheme = true)
        assertNeighbourChartShown()
        capture("dive_neighbour_stored_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the neighbour page with a stored profile in german at 320 dp and 200 percent`() {
        renderNeighbourFrame(
            ProfileRead(samples = samples()),
            fontScale = 2f,
            scrollToProfile = "Profil als Tabelle",
        )
        assertNeighbourChartShown()
        val heading = compose.onNode(
            hasText("Tiefenprofil") and hasAnyAncestor(hasTestTag("dive_next_page")),
        )
        heading.assertIsDisplayed()
        compose.onNode(
            hasTestTag("dive_profile_chart") and hasAnyAncestor(hasTestTag("dive_next_page")),
        ).assertIsDisplayed()
        val table = compose.onNode(
            hasText("Profil als Tabelle") and hasAnyAncestor(hasTestTag("dive_next_page")),
        )
        table.assertIsDisplayed()
        val viewport = compose.onRoot().getBoundsInRoot()
        assertTrue(heading.getBoundsInRoot().top >= viewport.top)
        assertTrue(table.getBoundsInRoot().bottom <= viewport.bottom)
        capture("dive_neighbour_stored_de_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the neighbour page with a pending profile follows the dark theme`() {
        renderNeighbourFrame(ProfileRead(samplesPending = true), darkTheme = true)
        assertNeighbourPendingShown()
        capture("dive_neighbour_pending_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the neighbour page with a pending profile in german at 320 dp and 200 percent`() {
        val notice = "Das Tiefenprofil wird noch synchronisiert; es erscheint, sobald die Synchronisierung fertig ist."
        renderNeighbourFrame(ProfileRead(samplesPending = true), fontScale = 2f, scrollToProfile = notice)
        assertNeighbourPendingShown()
        val heading = compose.onNode(
            hasText("Tiefenprofil") and hasAnyAncestor(hasTestTag("dive_next_page")),
        )
        heading.assertIsDisplayed()
        compose.onNode(
            hasTestTag("dive_profile_pending_slot") and hasAnyAncestor(hasTestTag("dive_next_page")),
        ).assertIsDisplayed()
        val noticeNode = compose.onNode(
            hasText(notice) and hasAnyAncestor(hasTestTag("dive_next_page")),
        )
        noticeNode.assertIsDisplayed()
        assertNoticeBreaksAtWordBoundaries(notice)
        val viewport = compose.onRoot().getBoundsInRoot()
        assertTrue(heading.getBoundsInRoot().top >= viewport.top)
        assertTrue(noticeNode.getBoundsInRoot().bottom <= viewport.bottom)
        capture("dive_neighbour_pending_de_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the profile pending notice in german at 320 dp and 200 percent breaks words at a hyphen`() {
        val notice = "Das Tiefenprofil wird noch synchronisiert; es erscheint, sobald die Synchronisierung fertig ist."
        render(state(dive = dive(), profileSamples = null, samplesPending = true), fontScale = 2f)
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText(notice))
        compose.onNodeWithText(notice).assertIsDisplayed()
        assertNoticeBreaksAtWordBoundaries(notice)
        capture("dive_profile_pending_de_narrow_2x.png")
    }

    @Test
    fun `swiping to a neighbour opens it and re-anchors on the new dive`() {
        val opened = mutableListOf<String>()
        val next = dive(number = 43).copy(id = "d2", site = DiveViewSite("site-2", "Canyon"))
        val first = state(dive = dive(), nextDive = next)
        val second = state(
            dive = next,
            neighbours = NeighboursView(
                previous = NeighboursViewPrevious("d1"),
                next = NeighboursViewNext("d3"),
                position = 13,
                total = 312,
            ),
            // A real following Dive, so the second swipe has a page to drag in (FAH-421 review).
            nextDive = dive(number = 44).copy(id = "d3"),
        )
        compose.setContent {
            var current by remember { mutableStateOf(first) }
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = current,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = { id ->
                        opened += id
                        if (id == "d2") current = second
                    },
                )
            }
        }
        // Hold the finger mid-swipe: the next Dive's own page is already under it, not an empty page (FAH-421).
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("dive_pager").performTouchInput {
            down(Offset(width * 0.9f, height * 0.25f))
            moveTo(Offset(width * 0.7f, height * 0.25f))
            moveTo(Offset(width * 0.5f, height * 0.25f))
            moveTo(Offset(width * 0.3f, height * 0.25f))
            moveTo(Offset(width * 0.1f, height * 0.25f))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        compose.onAllNodesWithText("Canyon").onFirst().assertIsDisplayed()
        compose.onNodeWithTag("dive_pager").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(listOf("d2"), opened)
        compose.onNodeWithText("Dive 43").assertIsDisplayed()

        // The second swipe uses the new Dive's neighbours: it opens d3, not d2 again.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals(listOf("d2", "d3"), opened)
    }

    @Test
    fun `a released swipe keeps the new dive under the finger until its page is read`() {
        val opened = mutableListOf<String>()
        val next = dive(number = 43).copy(id = "d2", site = DiveViewSite("site-2", "Canyon"))
        val first = state(dive = dive(), nextDive = next)
        val second = state(
            dive = next,
            neighbours = NeighboursView(
                previous = NeighboursViewPrevious("d1"),
                next = NeighboursViewNext("d3"),
                position = 13,
                total = 312,
            ),
            // A real following Dive: the frozen dragged page must not flip to it before the re-anchor (FAH-421 review).
            nextDive = dive(number = 44).copy(id = "d3"),
        )
        val current = mutableStateOf(first)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = current.value,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = { id -> opened += id },
                )
            }
        }
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals(listOf("d2"), opened)
        // The page is not read yet: the pager still holds the dragged page, not the middle page of the departed Dive.
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        compose.onAllNodesWithText("Canyon").onFirst().assertIsDisplayed()

        // The page arrives: the re-anchor lands on the same Dive, so the departed page is never shown again.
        compose.runOnIdle { current.value = second }
        compose.waitForIdle()
        compose.onNodeWithTag("dive_scroll").assertIsDisplayed()
        compose.onNodeWithText("Dive 43").assertIsDisplayed()
    }

    @Test
    fun `a store write during the drag keeps the page and opens the dive the drag started on`() {
        val opened = mutableListOf<String>()
        val d2 = dive(number = 43).copy(id = "d2", site = DiveViewSite("site-2", "Canyon"))
        val d3 = dive(number = 44).copy(id = "d3", site = DiveViewSite("site-2", "Deep Reef"))
        val first = state(
            dive = dive(),
            neighbours = NeighboursView(
                previous = null,
                next = NeighboursViewNext("d2"),
                position = 12,
                total = 312,
            ),
            nextDive = d2,
        )
        val changed = first.copy(
            neighbours = first.neighbours?.copy(next = NeighboursViewNext("d3")),
            nextDive = NeighbourDive(d3, null),
        )
        val current = mutableStateOf(first)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = current.value,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = { id -> opened += id },
                )
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("dive_pager").performTouchInput {
            down(Offset(width * 0.9f, height * 0.25f))
            moveTo(Offset(width * 0.7f, height * 0.25f))
            moveTo(Offset(width * 0.5f, height * 0.25f))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        // A sync lands mid-drag and the live list now says the next Dive is d3. The frozen page must stay d2.
        compose.runOnIdle { current.value = changed }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        compose.onAllNodesWithText("Canyon").onFirst().assertIsDisplayed()
        compose.onNodeWithTag("dive_pager").performTouchInput {
            moveTo(Offset(width * 0.1f, height * 0.25f))
            up()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(listOf("d2"), opened)
        // Still the Dive the drag started on, not the d3 the store write put in the live list.
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        compose.onAllNodesWithText("Canyon").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Deep Reef").assertDoesNotExist()
    }

    @Test
    fun `a swipe towards a neighbour with no stored page springs back instead of opening it`() {
        val opened = mutableListOf<String>()
        renderSwipe(
            first = state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = null,
                    next = NeighboursViewNext("d2"),
                    position = 12,
                    total = 312,
                ),
                nextDive = null,
            ),
            next = mapOf("d2" to state(dive = dive(number = 43).copy(id = "d2"))),
            opened = opened,
        )
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertTrue(opened.isEmpty())
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
    }

    @Test
    fun `swiping the other way opens the previous dive`() {
        val opened = mutableListOf<String>()
        renderSwipe(
            first = state(dive = dive(), previousDive = dive(number = 41).copy(id = "d0")),
            next = mapOf("d0" to state(dive = dive(number = 41).copy(id = "d0"))),
            opened = opened,
        )
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.1f, height * 0.25f), end = Offset(width * 0.9f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals(listOf("d0"), opened)
        compose.onNodeWithTag("dive_scroll").assertIsDisplayed()
    }

    @Test
    fun `swiping before the first dive springs back without opening one`() {
        val opened = mutableListOf<String>()
        renderSwipe(
            first = state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = null,
                    next = NeighboursViewNext("d2"),
                    position = 1,
                    total = 312,
                ),
            ),
            next = mapOf("d2" to state(dive = dive(number = 43).copy(id = "d2"))),
            opened = opened,
        )
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.1f, height * 0.25f), end = Offset(width * 0.9f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertTrue(opened.isEmpty())
        compose.onNodeWithTag("dive_scroll").assertIsDisplayed()
    }

    @Test
    fun `swiping past the last dive springs back without opening one`() {
        val opened = mutableListOf<String>()
        render(
            state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = NeighboursViewPrevious("d0"),
                    next = null,
                    position = 312,
                    total = 312,
                ),
            ),
            onOpenDive = opened::add,
        )
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertTrue(opened.isEmpty())
        compose.onNodeWithTag("dive_scroll").assertIsDisplayed()
    }

    @Test
    fun `a valid swipe still opens a neighbour after an end-stop springs back`() {
        val opened = mutableListOf<String>()
        renderSwipe(
            first = state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = null,
                    next = NeighboursViewNext("d2"),
                    position = 1,
                    total = 312,
                ),
                nextDive = dive(number = 43).copy(id = "d2"),
            ),
            next = mapOf("d2" to state(dive = dive(number = 43).copy(id = "d2"))),
            opened = opened,
        )
        // The start-of-list end-stop: swipe right, let it spring back.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.1f, height * 0.25f), end = Offset(width * 0.9f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertTrue(opened.isEmpty())
        compose.onNodeWithTag("dive_scroll").assertIsDisplayed()

        // The collector survived the spring-back: the valid direction still opens the next Dive.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals(listOf("d2"), opened)
    }

    @Test
    fun `a swipe that interrupts the end-stop spring-back still re-springs onto the dive`() {
        val opened = mutableListOf<String>()
        renderSwipe(
            first = state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = null,
                    next = NeighboursViewNext("d2"),
                    position = 1,
                    total = 312,
                ),
                nextDive = dive(number = 43).copy(id = "d2"),
            ),
            next = mapOf("d2" to state(dive = dive(number = 43).copy(id = "d2"))),
            opened = opened,
        )
        compose.mainClock.autoAdvance = false
        // The start-of-list end-stop; stop the clock while its spring-back is under way.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.1f, height * 0.25f), end = Offset(width * 0.9f, height * 0.25f), durationMillis = 200)
        }
        compose.mainClock.advanceTimeBy(250)
        // A second end-stop drag interrupts the spring-back and settles back on the same empty page.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.1f, height * 0.25f), end = Offset(width * 0.9f, height * 0.25f), durationMillis = 200)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue(opened.isEmpty())
        compose.onNodeWithTag("dive_scroll").assertIsDisplayed()

        // The interrupted spring-back still leaves the gesture listener alive.
        compose.onNodeWithTag("dive_pager").performTouchInput {
            swipe(start = Offset(width * 0.9f, height * 0.25f), end = Offset(width * 0.1f, height * 0.25f), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals(listOf("d2"), opened)
    }

    @Test
    fun `the header's arrows open the neighbouring dives`() {
        val opened = mutableListOf<String>()
        render(state(dive = dive()), onOpenDive = opened::add)
        compose.onNodeWithContentDescription("Next dive").performClick()
        compose.onNodeWithContentDescription("Previous dive").performClick()
        assertEquals(listOf("d2", "d0"), opened)
    }

    @Test
    fun `the first dive disables Previous with a list-neutral state and keeps Next enabled`() {
        render(
            state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = null,
                    next = NeighboursViewNext("d2"),
                    position = 1,
                    total = 312,
                ),
            ),
        )
        compose.onNodeWithContentDescription("Previous dive")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "No previous dive in this list"))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Next dive")
            .assertIsEnabled()
            .assertHasClickAction()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        capture("dive_first.png")
    }

    @Test
    fun `the last dive disables Next with a list-neutral state and keeps Previous enabled`() {
        render(
            state(
                dive = dive(),
                neighbours = NeighboursView(
                    previous = NeighboursViewPrevious("d0"),
                    next = null,
                    position = 312,
                    total = 312,
                ),
            ),
        )
        compose.onNodeWithContentDescription("Previous dive").assertIsEnabled()
        compose.onNodeWithContentDescription("Next dive")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "No next dive in this list"))
        capture("dive_last.png")
    }

    @Test
    fun `a one-dive list disables both arrows and the back arrow is there`() {
        render(
            state(
                dive = dive(),
                neighbours = NeighboursView(previous = null, next = null, position = 1, total = 1),
            ),
        )
        compose.onNodeWithContentDescription("Back").assertIsEnabled()
        compose.onNodeWithContentDescription("Previous dive")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "No previous dive in this list"))
        compose.onNodeWithContentDescription("Next dive")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "No next dive in this list"))
        compose.onNodeWithContentDescription("More actions").assertDoesNotExist()
    }

    @Test
    fun `a dive outside the list shows no neighbour arrows or overflow menu`() {
        render(
            state(
                dive = dive(),
                neighbours = NeighboursView(previous = null, next = null, position = null, total = 0),
            ),
        )
        compose.onNodeWithContentDescription("Previous dive").assertDoesNotExist()
        compose.onNodeWithContentDescription("Next dive").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").assertDoesNotExist()
    }

    @Test
    fun `the header's back arrow returns to the logbook`() {
        var backs = 0
        render(state(dive = dive()), onBack = { backs++ })
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the edit action is a pencil in the top app bar`() {
        var edits = 0
        render(state(dive = dive()), showEdit = true, onEdit = { edits++ })
        val edit = compose.onNodeWithContentDescription("Edit")
        edit.assertIsDisplayed()
        // The app bar sits above the scrolling page: the action keeps the same place whatever the content does.
        val pagerTop = compose.onNodeWithTag("dive_pager").getBoundsInRoot().top.value
        assertTrue(edit.getBoundsInRoot().bottom.value <= pagerTop)
        val next = compose.onNodeWithContentDescription("Next dive").getBoundsInRoot()
        assertTrue(
            "Edit keeps s2 from Next: $next ${edit.getBoundsInRoot()}",
            edit.getBoundsInRoot().left - next.right >= Spacing.s2,
        )
        edit.performClick()
        assertEquals(1, edits)
        capture("dive_edit_action.png")
    }

    @Test
    fun `the top bar lays out back, title, Previous, Next and Edit in order with 48 dp targets`() {
        render(state(dive = dive()), showEdit = true)
        val back = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        val title = compose.onNodeWithText("Dive 42").getBoundsInRoot()
        val previous = compose.onNodeWithContentDescription("Previous dive").getBoundsInRoot()
        val next = compose.onNodeWithContentDescription("Next dive").getBoundsInRoot()
        val edit = compose.onNodeWithContentDescription("Edit").getBoundsInRoot()
        assertTrue("the title starts after the back target: $back $title", title.left >= back.right)
        assertTrue("Previous follows the title: $title $previous", previous.left >= title.right)
        assertTrue("Next follows Previous: $previous $next", next.left >= previous.right)
        assertTrue("Edit keeps s2 from Next: $next $edit", edit.left - next.right >= Spacing.s2)
        listOf("Previous dive", "Next dive", "Edit").forEach { label ->
            compose.onNodeWithContentDescription(label)
                .assertHasClickAction()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the edit action follows the dark theme`() {
        render(state(dive = dive()), showEdit = true, darkTheme = true)
        compose.onNodeWithContentDescription("Edit").assertIsDisplayed()
        capture("dive_edit_action_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `the edit action speaks german`() {
        render(state(dive = dive()), showEdit = true)
        compose.onNodeWithContentDescription("Bearbeiten").assertIsDisplayed()
        capture("dive_edit_action_de.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-night-xxhdpi")
    fun `the german edit action follows the dark theme`() {
        render(state(dive = dive()), showEdit = true, darkTheme = true)
        compose.onNodeWithContentDescription("Bearbeiten").assertIsDisplayed()
        capture("dive_edit_action_de_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the edit action at 320 dp and 200 percent`() {
        render(state(dive = dive()), showEdit = true, fontScale = 2f)
        compose.onNodeWithContentDescription("Edit").assertIsDisplayed()
        capture("dive_edit_action_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the german top bar at 320 dp and 200 percent fits the back arrow, arrows and Edit in the stacked icon row`() {
        render(state(dive = dive()), showEdit = true, fontScale = 2f)
        listOf("Zurück", "Vorheriger Tauchgang", "Nächster Tauchgang", "Bearbeiten").forEach { label ->
            compose.onNodeWithContentDescription(label)
                .assertIsDisplayed()
                .assertHasClickAction()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        val back = compose.onNodeWithContentDescription("Zurück").getBoundsInRoot()
        val previous = compose.onNodeWithContentDescription("Vorheriger Tauchgang").getBoundsInRoot()
        val next = compose.onNodeWithContentDescription("Nächster Tauchgang").getBoundsInRoot()
        val edit = compose.onNodeWithContentDescription("Bearbeiten").getBoundsInRoot()
        val title = compose.onNodeWithText("Tauchgang 42").getBoundsInRoot()
        val root = compose.onRoot().getBoundsInRoot()
        assertTrue("the back arrow starts the row: $back $root", back.left >= root.left)
        assertTrue("the chevrons follow each other: $previous $next", previous.right <= next.left)
        assertTrue("Edit follows Next: $next $edit", next.right <= edit.left)
        assertTrue("Edit fits the width: $edit $root", edit.right <= root.right)
        assertTrue("the title stacks under the back arrow: $title $back", title.top >= back.bottom)
        assertTrue("the title stacks under the icons: $title $edit", title.top >= edit.bottom)
        capture("dive_edit_action_de_narrow_2x.png")
    }

    @Test
    fun `the neighbour arrows stay put while the edit slot is loading`() {
        val edit = mutableStateOf<Boolean?>(null)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = state(dive = dive()),
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = {},
                    showEdit = edit.value,
                )
            }
        }
        val loading = compose.onNodeWithContentDescription("Next dive").getBoundsInRoot()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
        compose.runOnIdle { edit.value = true }
        compose.waitForIdle()
        val loaded = compose.onNodeWithContentDescription("Next dive").getBoundsInRoot()
        assertEquals(loading.left.value, loaded.left.value, 0.5f)
        assertEquals(loading.right.value, loaded.right.value, 0.5f)
        compose.onNodeWithContentDescription("Edit").assertIsDisplayed()
    }

    @Test
    fun `a read-only server drops the edit slot after loading and the arrows stay put on switches`() {
        val edit = mutableStateOf<Boolean?>(null)
        val current = mutableStateOf(state(dive = dive()))
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = current.value,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = {},
                    showEdit = edit.value,
                )
            }
        }
        compose.runOnIdle { edit.value = false }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
        val first = compose.onNodeWithContentDescription("Next dive").getBoundsInRoot()
        compose.runOnIdle { current.value = state(dive = dive(number = 43).copy(id = "d2")) }
        compose.waitForIdle()
        val second = compose.onNodeWithContentDescription("Next dive").getBoundsInRoot()
        assertEquals(first.left.value, second.left.value, 0.5f)
        assertEquals(first.right.value, second.right.value, 0.5f)
    }

    @Test
    fun `the edit slot is reserved while writability loads`() {
        render(state(dive = dive()), showEdit = null)
        compose.onNodeWithContentDescription("Next dive").assertIsDisplayed()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
        capture("dive_edit_slot_loading.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the reserved edit slot follows the dark theme`() {
        render(state(dive = dive()), showEdit = null, darkTheme = true)
        compose.onNodeWithContentDescription("Next dive").assertIsDisplayed()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
        capture("dive_edit_slot_loading_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the reserved edit slot at 320 dp and 200 percent in german`() {
        render(state(dive = dive()), showEdit = null, fontScale = 2f)
        compose.onNodeWithContentDescription("Nächster Tauchgang").assertIsDisplayed()
        compose.onNodeWithContentDescription("Bearbeiten").assertDoesNotExist()
        capture("dive_edit_slot_loading_de_narrow_2x.png")
    }

    @Test
    fun `a read-only server draws the app bar without the edit action`() {
        render(state(dive = dive()))
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous dive").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next dive").assertIsDisplayed()
        compose.onNodeWithContentDescription("More actions").assertDoesNotExist()
    }

    @Test
    fun `a writable server shows no edit action when the dive failed to load`() {
        render(DiveDetailUiState(loading = false, error = "not_found"), showEdit = true)
        compose.onNodeWithText("Dive not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
    }

    @Test
    fun `adding the edit action does not move the title`() {
        val shown = mutableStateOf(false)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = state(dive = dive()),
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = {},
                    showEdit = shown.value,
                )
            }
        }
        val without = compose.onNodeWithText("Dive 42").getBoundsInRoot()
        compose.runOnIdle { shown.value = true }
        compose.waitForIdle()
        val with = compose.onNodeWithText("Dive 42").getBoundsInRoot()
        assertEquals(without.left, with.left)
        assertEquals(without.right, with.right)
    }

    @Test
    @Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
    fun `a long german title stays put when the edit action appears`() {
        val shown = mutableStateOf(false)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = state(dive = dive()),
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = {},
                    showEdit = shown.value,
                )
            }
        }
        // The German title is the one long enough to reach the bar's actions, so it proves the reserved slot.
        val without = compose.onNodeWithText("Tauchgang 42").getBoundsInRoot()
        compose.runOnIdle { shown.value = true }
        compose.waitForIdle()
        val with = compose.onNodeWithText("Tauchgang 42").getBoundsInRoot()
        assertEquals(without.left, with.left)
        assertEquals(without.right, with.right)
    }

    @Test
    fun `the profile table is the text alternative and includes tank pressure`() {
        render(state(dive = dive()))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Profile as a table"))
        compose.onNodeWithText("Profile as a table").performClick()
        compose.onAllNodesWithText("EAN32, 12\u00A0L").onLast().assertExists()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("170\u00A0bar"))
        compose.onNodeWithText("170\u00A0bar").assertIsDisplayed()
    }

    @Test
    fun `TalkBack can move the scrub and read the values`() {
        render(state(dive = dive()))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        compose.onNodeWithTag("dive_profile_chart").performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        compose.onNodeWithText("12:40").assertIsDisplayed()
        compose.onNodeWithText("162\u00A0bar").assertIsDisplayed()
    }

    @Test
    fun `several tanks are numbered and keep the size they hold`() {
        render(
            state(
                dive = dive(
                    recordings = listOf(
                        recording(
                            gases = listOf(
                                gas(o2 = 32.0, volumeL = 12.0),
                                gas(o2 = 50.0, volumeL = 11.1, startPressureBar = 150.0, endPressureBar = 80.0),
                            ),
                        ),
                    ),
                ),
                profileSamples = samples(twoTanks = true),
            ),
        )
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        compose.onNodeWithTag("dive_profile_chart").performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Tank 2 (EAN50, 11.1\u00A0L)"))
        compose.onNodeWithText("Tank 1 (EAN32, 12\u00A0L)").assertIsDisplayed()
        compose.onNodeWithText("Tank 2 (EAN50, 11.1\u00A0L)").assertIsDisplayed()
    }

    @Test
    fun `the profile marks the average depth as its reference line`() {
        render(state(dive = dive()))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription("Average 12.0\u00A0m", substring = true))
    }

    @Test
    fun `the profile summary sentence is the TalkBack text`() {
        render(state(dive = dive()))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription("Deepest point 24.3\u00A0m after 27\u00A0min; 50\u00A0min in total.", substring = true))
        compose.onNodeWithText("Deepest point 24.3\u00A0m after 27\u00A0min; 50\u00A0min in total.", substring = true)
            .assertExists()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the german profile names the average like the summary and writes one closing period`() {
        render(state(dive = dive()), fontScale = 2f)
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription("Mittlere Tiefe 12,0\u00A0m", substring = true))
        compose.onNodeWithTag("dive_profile_chart")
            .assert(hasContentDescription("Tiefster Punkt 24,3\u00A0m nach 27\u00A0Min.; insgesamt 50\u00A0Min.", substring = true))
        compose.onNodeWithText("50\u00A0Min..", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the sync line says it is polling and when the store was last filled`() {
        render(state(dive = dive(), syncedAt = "2026-11-18T12:00:00Z"))
        compose.onNodeWithText("Polling — last synced 18 Nov 2026, 13:00.").assertIsDisplayed()
        capture("dive_synced.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the polling sync line at 320 dp and 200 percent`() {
        render(state(dive = dive(), syncedAt = "2026-11-18T12:00:00Z"), fontScale = 2f)
        compose.onNodeWithText("Polling — last synced 18 Nov 2026, 13:00.").assertIsDisplayed()
        capture("dive_polling_narrow_2x.png")
    }

    @Test
    fun `while connected the sync line stays quiet`() {
        render(state(dive = dive(), syncedAt = "2026-11-18T12:00:00Z", connected = true))
        compose.onNodeWithText("Polling", substring = true).assertDoesNotExist()
        capture("dive_connected.png")
    }

    @Test
    fun `offline with a cached dive shows it and its age`() {
        render(state(dive = dive(), syncedAt = "2026-11-18T12:00:00Z", offline = true))
        compose.onNodeWithText("No connection. Showing this dive synced as of 18 Nov 2026, 13:00.").assertIsDisplayed()
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        capture("dive_offline_cached.png")
    }

    @Test
    fun `offline before the first sync is an empty state, not a stale dive`() {
        render(DiveDetailUiState(loading = false, offline = true))
        compose.onNodeWithText("No connection").assertIsDisplayed()
        compose.onNodeWithText("Check your connection and try again.").assertIsDisplayed()
        capture("dive_offline_empty.png")
    }

    @Test
    fun `a server error says what happened and offers a retry`() {
        render(DiveDetailUiState(loading = false, error = ErrorCodes.SERVER_ERROR))
        compose.onNodeWithText("Something went wrong").assertIsDisplayed()
        compose.onNodeWithText("The instance had a problem. Try again later.").assertIsDisplayed()
        capture("dive_error.png")
    }

    @Test
    fun `a missing dive says it is not there and goes back to the logbook`() {
        var backs = 0
        render(DiveDetailUiState(loading = false, error = "not_found"), onBack = { backs++ })
        compose.onNodeWithText("Dive not found").assertIsDisplayed()
        compose.onNodeWithText("This dive doesn’t exist or isn’t yours.").assertIsDisplayed()
        compose.onNodeWithText("Back to the logbook").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the first load is the page's skeleton, not a spinner`() {
        render(DiveDetailUiState(loading = true))
        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous dive").assertDoesNotExist()
        compose.onNodeWithContentDescription("Next dive").assertDoesNotExist()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(250)
        capture("dive_loading.png")
    }

    @Test
    fun `the page skeleton waits 150 ms so a fast load does not flash`() {
        compose.mainClock.autoAdvance = false
        render(DiveDetailUiState(loading = true))
        compose.onNodeWithTag("dive_skeleton_bars").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(149)
        compose.onNodeWithTag("dive_skeleton_bars").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(2)
        compose.onNodeWithTag("dive_skeleton_bars").assertExists()
    }

    @Test
    fun `a read-only dive whose profiles are still syncing says so`() {
        render(state(dive = dive(), profileSamples = null, samplesPending = true))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("The depth profile is still syncing; it appears when the sync finishes."))
        compose.onNodeWithText("The depth profile is still syncing; it appears when the sync finishes.").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(250)
        capture("dive_profile_pending.png")
    }

    @Test
    fun `the pending profile slot has the height of the real chart`() {
        val current = mutableStateOf(state(dive = dive(), profileSamples = null, samplesPending = true))
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = current.value,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = {},
                )
            }
        }
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_pending_slot"))
        val slot = compose.onNodeWithTag("dive_profile_pending_slot").getBoundsInRoot()
        val slotHeight = (slot.bottom - slot.top).value
        compose.runOnIdle { current.value = current.value.copy(samples = samples(), samplesPending = false) }
        compose.waitForIdle()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        val chart = compose.onNodeWithTag("dive_profile_chart").getBoundsInRoot()
        assertEquals(slotHeight, (chart.bottom - chart.top).value, 0.5f)
    }

    @Test
    fun `a failed profile says so and keeps the values above`() {
        render(state(dive = dive(), profileSamples = null, samplesError = "internal_error"))
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("The values above are not affected."))
        compose.onNodeWithText("The depth profile couldn’t be drawn.").assertIsDisplayed()
        compose.onNodeWithText("The values above are not affected.").assertIsDisplayed()
        compose.onNodeWithText("The instance had a problem. Try again later.").assertDoesNotExist()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        capture("dive_profile_failed.png")
    }

    @Test
    fun `the synced gear, weighting and notes are shown`() {
        render(
            state(
                dive = dive(
                    notes = "Drifted along the wall and met a turtle.",
                    cylinders = listOf(
                        DiveViewCylindersItem(
                            volumeL = 12.0,
                            workingPressureBar = 232.0,
                            material = "steel",
                            gas = DiveViewCylindersItemGas(o2 = 21.0, he = 0.0),
                            startPressureBar = 200.0,
                            endPressureBar = 50.0,
                            fromPod = false,
                            series = null,
                        ),
                    ),
                    sac = DiveViewSac(litresPerMinute = 16.5, barPerMinute = 11.0),
                    suit = DiveViewSuit(type = "wetsuit", thicknessMm = 5.0, hood = JsonPrimitive(true), undergarment = null),
                    lead = listOf(
                        DiveViewLeadItem(amountKg = 4.0, placement = "belt"),
                        DiveViewLeadItem(amountKg = 1.0, placement = "trim"),
                    ),
                    leadTotalKg = 5.0,
                    weightingFeedback = DiveViewWeightingFeedback(felt = "too_heavy", amountKg = 1.0),
                ),
            ),
        )
        val list = compose.onNodeWithTag("dive_scroll")
        list.performScrollToNode(hasText("Cylinder 1"))
        compose.onNodeWithText("12\u00A0L · Steel · 232\u00A0bar working pressure · Air").assertIsDisplayed()
        compose.onNodeWithText("200\u00A0bar → 50\u00A0bar (150\u00A0bar used)").assertIsDisplayed()
        list.performScrollToNode(hasText("16.5\u00A0L/min"))
        compose.onNodeWithText("16.5\u00A0L/min").assertIsDisplayed()
        compose.onNodeWithText("11.0\u00A0bar/min").assertIsDisplayed()
        list.performScrollToNode(hasText("Weighting"))
        compose.onNodeWithText("Wetsuit, 5\u00A0mm, with hood").assertIsDisplayed()
        compose.onNodeWithText("4.0\u00A0kg on a belt\n1.0\u00A0kg trim\nTotal 5.0\u00A0kg").assertIsDisplayed()
        compose.onNodeWithText("Too heavy by 1.0\u00A0kg").assertIsDisplayed()
        list.performScrollToNode(hasText("Drifted along the wall and met a turtle."))
        compose.onNodeWithText("Drifted along the wall and met a turtle.").assertIsDisplayed()
        capture("dive_gear_weighting_notes.png")
    }

    @Test
    fun `the SAC rate is whole psi and a decimal in bar`() {
        render(
            state(
                dive = dive(
                    cylinders = listOf(
                        DiveViewCylindersItem(
                            volumeL = 12.0,
                            workingPressureBar = 232.0,
                            material = "steel",
                            gas = DiveViewCylindersItemGas(o2 = 21.0, he = 0.0),
                            startPressureBar = 200.0,
                            endPressureBar = 50.0,
                            fromPod = false,
                            series = null,
                        ),
                    ),
                    sac = DiveViewSac(litresPerMinute = 16.5, barPerMinute = 11.0),
                ),
            ),
            units = "imperial",
        )
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("160\u00A0psi/min"))
        compose.onNodeWithText("160\u00A0psi/min").assertIsDisplayed()
    }

    @Test
    fun `a too short dive says why there is no SAC without repeating the label`() {
        render(
            state(
                dive = dive(
                    cylinders = listOf(
                        DiveViewCylindersItem(
                            volumeL = 12.0,
                            workingPressureBar = 232.0,
                            material = "steel",
                            gas = DiveViewCylindersItemGas(o2 = 21.0, he = 0.0),
                            startPressureBar = 200.0,
                            endPressureBar = 50.0,
                            fromPod = false,
                            series = null,
                        ),
                    ),
                    durationSeconds = 600.0,
                    sacMissing = "too_short",
                ),
            ),
        )
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("The dive is shorter than 15 minutes."))
        compose.onNodeWithText("SAC")
            .assertTextEquals("SAC", "Not known", "The dive is shorter than 15 minutes.")
        compose.onNodeWithText("The dive is shorter than 15 minutes.").assertIsDisplayed()
        capture("dive_sac_missing.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the dive page in the dark scheme`() {
        render(
            state(dive = dive(notes = "Drifted along the wall and met a turtle.")),
            darkTheme = true,
        )
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        capture("dive_dark.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        capture("dive_profile_dark.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Recordings"))
        capture("dive_recordings_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the dive page at 320 dp and 200 percent`() {
        render(
            state(
                dive = dive(
                    waterMismatch = DiveViewWaterMismatch(computer = "salt", site = "fresh", depthPercent = -2.0),
                ),
            ),
            fontScale = 2f,
        )
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        capture("dive_narrow_2x.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Water type differs from the site"))
        capture("dive_narrow_2x_water.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        capture("dive_narrow_2x_profile.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `a numberless dive is titled by its start date at 320 dp and 200 percent`() {
        render(state(dive = dive(number = null)), fontScale = 2f)
        compose.onAllNodesWithText("Thu 2 Apr 2026, 11:00 (UTC+2)").onFirst().assertIsDisplayed()
        capture("dive_no_number_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the german numberless dive is titled by its start date at 320 dp and 200 percent`() {
        render(state(dive = dive(number = null)), fontScale = 2f)
        compose.onAllNodesWithText("Do. 2. Apr. 2026, 11:00 (UTC+2)").onFirst().assertIsDisplayed()
        capture("dive_de_no_number_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the german dive page at 320 dp and 200 percent with crowded data`() {
        render(
            state(
                dive = dive(
                    notes = "Entlang der Steilwand gedriftet und eine Schildkröte getroffen.",
                    participants = listOf(
                        DiveViewParticipantsItem("diver-2", "Anastasia von Hohenberg", "buddy"),
                        DiveViewParticipantsItem("diver-3", "Bo Chen", "guide"),
                    ),
                ),
            ),
            fontScale = 2f,
        )
        compose.onNodeWithText("Tauchgang 42").assertIsDisplayed()
        compose.onAllNodesWithText("MITTLERE TIEFE").onFirst().assertIsDisplayed()
        compose.onNodeWithText("DURCHSCHNITTLICHE TIEFE").assertDoesNotExist()
        val labels = listOf("MAXIMALE TIEFE", "DAUER", "GASVERBRAUCH", "MITTLERE TIEFE")
        val first = compose.onNodeWithText(labels.first()).getBoundsInRoot()
        val firstHeight = first.bottom.value - first.top.value
        labels.drop(1).forEach { label ->
            val bounds = compose.onNodeWithText(label).getBoundsInRoot()
            assertEquals(firstHeight, bounds.bottom.value - bounds.top.value, 0.5f)
        }
        capture("dive_de_narrow_2x.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Aufzeichnungen"))
        capture("dive_de_narrow_2x_recordings.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Anastasia von Hohenberg", substring = true))
        compose.onNodeWithText("Anastasia von Hohenberg", substring = true).assertIsDisplayed()
        capture("dive_de_narrow_2x_participants.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the profile table is readable at 320 dp and 200 percent`() {
        render(state(dive = dive()), fontScale = 2f)
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Profile as a table"))
        compose.onNodeWithText("Profile as a table").performClick()
        compose.onNodeWithTag("dive_profile_table").assertExists()
        compose.onNodeWithTag("dive_scroll").performTouchInput {
            swipe(start = Offset(width / 2f, height * 0.8f), end = Offset(width / 2f, height * 0.2f), durationMillis = 200)
        }
        capture("dive_table_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the german profile table is readable at 320 dp and 200 percent`() {
        render(state(dive = dive()), fontScale = 2f)
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Profil als Tabelle"))
        compose.onNodeWithText("Profil als Tabelle").performClick()
        compose.onNodeWithTag("dive_profile_table").assertExists()
        compose.onNodeWithTag("dive_scroll").performTouchInput {
            swipe(start = Offset(width / 2f, height * 0.8f), end = Offset(width / 2f, height * 0.2f), durationMillis = 200)
        }
        capture("dive_table_de_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-night-xxhdpi")
    fun `the dark dive page at 320 dp and 200 percent`() {
        render(
            state(dive = dive(notes = "Drifted along the wall and met a turtle.")),
            darkTheme = true,
            fontScale = 2f,
        )
        capture("dive_dark_narrow_2x.png")
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasTestTag("dive_profile_chart"))
        capture("dive_dark_narrow_2x_profile.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the dive page at 320 dp`() {
        // Read-only at the design system's narrowest width: the pencil's reserved slot leaves the tightest title band,
        // so this is where the stable-not-centred clamp is visible (FAH-508 critique).
        render(state(dive = dive()))
        compose.onNodeWithText("Dive 42").assertIsDisplayed()
        capture("dive_320.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h891dp-xxhdpi")
    fun `the dive page at 360 dp`() {
        render(state(dive = dive()))
        capture("dive_360.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w390dp-h891dp-xxhdpi")
    fun `the dive page at 390 dp`() {
        render(state(dive = dive()))
        capture("dive_390.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the offline empty state at 320 dp and 200 percent`() {
        render(DiveDetailUiState(loading = false, offline = true), fontScale = 2f)
        compose.onNodeWithText("No connection").assertIsDisplayed()
        capture("dive_offline_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the error empty state at 320 dp and 200 percent`() {
        render(DiveDetailUiState(loading = false, error = ErrorCodes.SERVER_ERROR), fontScale = 2f)
        compose.onNodeWithText("Something went wrong").assertIsDisplayed()
        capture("dive_error_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the first load in the dark`() {
        render(DiveDetailUiState(loading = true), darkTheme = true)
        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.mainClock.advanceTimeBy(250)
        capture("dive_loading_dark.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `the first load at 320 dp and 200 percent`() {
        render(DiveDetailUiState(loading = true), fontScale = 2f)
        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.mainClock.advanceTimeBy(250)
        capture("dive_loading_narrow_2x.png")
    }

    @Test
    fun `the primary recording is marked`() {
        render(state(dive = dive()))
        compose.onNodeWithTag("dive_scroll").performScrollToNode(hasText("Primary", substring = true))
        compose.onNodeWithText("Recording 1 · Primary").assertIsDisplayed()
    }

    @Test
    fun `the last section keeps the body rhythm above the bottom of the page`() {
        render(state(dive = dive(position = DiveViewPosition(52.1, 4.3))))
        val scroll = compose.onNodeWithTag("dive_scroll")
        scroll.performScrollToNode(hasTestTag("dive_position"))
        // Past the end, the list stops with the content padding showing: the body's bottom rhythm.
        scroll.performTouchInput {
            swipe(start = Offset(width / 2f, height * 0.9f), end = Offset(width / 2f, 0f), durationMillis = 200)
        }
        compose.waitForIdle()
        val gap = compose.onNodeWithTag("dive_scroll").getBoundsInRoot().bottom -
            compose.onNodeWithTag("dive_position").getBoundsInRoot().bottom
        assertEquals(DiveBodyBottomPadding.value, gap.value, 0.5f)
        capture("dive_bottom_spacing.png")
    }

    private fun renderNeighbourFrame(
        profile: ProfileRead,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        scrollToProfile: String? = null,
    ) {
        compose.mainClock.autoAdvance = false
        val next = neighbourDive()
        render(state(dive = dive(), nextDive = next, nextProfile = profile), darkTheme = darkTheme, fontScale = fontScale)
        compose.onNodeWithTag("dive_pager").performTouchInput {
            down(Offset(width * 0.9f, height * 0.25f))
            moveTo(Offset(width * 0.7f, height * 0.25f))
            moveTo(Offset(width * 0.5f, height * 0.25f))
            moveTo(Offset(width * 0.3f, height * 0.25f))
            moveTo(Offset(width * 0.1f, height * 0.25f))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithTag("dive_next_page").assertIsDisplayed()
        if (scrollToProfile != null) {
            // Let the scroll and the assertions that follow settle on frames even while the finger holds the pager.
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            compose.onNodeWithTag("dive_next_page").performScrollToNode(
                hasText(scrollToProfile) and hasAnyAncestor(hasTestTag("dive_next_page")),
            )
        }
    }

    private fun assertNeighbourChartShown() {
        compose.onNode(
            hasTestTag("dive_profile_chart") and hasAnyAncestor(hasTestTag("dive_next_page")),
        ).assertExists()
        compose.onNodeWithTag("dive_profile_pending_slot").assertDoesNotExist()
        compose.onNodeWithText("The depth profile is still syncing; it appears when the sync finishes.").assertDoesNotExist()
    }

    private fun assertNeighbourPendingShown() {
        compose.onNode(
            hasTestTag("dive_profile_pending_slot") and hasAnyAncestor(hasTestTag("dive_next_page")),
        ).assertExists()
    }

    private fun assertNoticeBreaksAtWordBoundaries(notice: String) {
        val hyphenation = "Das Tiefen\u00ADprofil wird noch syn\u00ADchronisiert; es erscheint, so\u00ADbald die Syn\u00ADchronisierung fertig ist."
        assertEquals(notice, hyphenation.replace("\u00AD", ""))
        val allowed = mutableSetOf<Int>()
        val softBreaks = mutableSetOf<Int>()
        var visible = 0
        hyphenation.forEach { char ->
            when {
                char == '\u00AD' -> {
                    allowed += visible
                    softBreaks += visible
                }
                char.isWhitespace() -> {
                    allowed += visible
                    visible++
                    allowed += visible
                }
                else -> visible++
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(notice, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map {
            text.substring(layout.getLineStart(it), layout.getLineEnd(it))
        }
        assertTrue("the notice wraps: $lines", layout.lineCount > 1)
        val breaks = (0 until layout.lineCount - 1).map { layout.getLineEnd(it) }
        assertTrue("every break is a word boundary or hyphenation point: $lines", breaks.all { it in allowed })
        assertTrue("the narrow notice hyphenates long words: $lines", breaks.any { it in softBreaks })
    }

    private fun render(
        state: DiveDetailUiState,
        units: String = "metric",
        onBack: () -> Unit = {},
        onOpenDive: (String) -> Unit = {},
        showEdit: Boolean? = false,
        onEdit: () -> Unit = {},
        darkTheme: Boolean = false,
        fontScale: Float? = null,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    DiveDetailScreen(
                        state = state,
                        units = units,
                        onBack = onBack,
                        onRetry = {},
                        onOpenDive = onOpenDive,
                        showEdit = showEdit,
                        onEdit = onEdit,
                    )
                }
            }
        }
    }

    /** A screen that moves to the named Dive when a swipe settles on it, so the re-anchor gate can resolve. */
    private fun renderSwipe(
        first: DiveDetailUiState,
        next: Map<String, DiveDetailUiState>,
        opened: MutableList<String>,
    ) {
        compose.setContent {
            var current by remember { mutableStateOf(first) }
            DiveHubTheme(darkTheme = false) {
                DiveDetailScreen(
                    state = current,
                    units = "metric",
                    onBack = {},
                    onRetry = {},
                    onOpenDive = { id ->
                        opened += id
                        next[id]?.let { current = it }
                    },
                )
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }

    private fun state(
        dive: DiveView,
        neighbours: NeighboursView? = NeighboursView(
            previous = NeighboursViewPrevious("d0"),
            next = NeighboursViewNext("d2"),
            position = 12,
            total = 312,
        ),
        previousDive: DiveView? = null,
        nextDive: DiveView? = null,
        previousProfile: ProfileRead = ProfileRead(),
        nextProfile: ProfileRead = ProfileRead(),
        profileSamples: RecordingSamplesView? = samples(),
        samplesError: String? = null,
        samplesPending: Boolean = false,
        syncedAt: String? = null,
        offline: Boolean = false,
        connected: Boolean = false,
    ) = DiveDetailUiState(
        diveId = dive.id,
        loading = false,
        dive = dive,
        providers = ProviderDirectory(names = mapOf("ssi" to "SSI")),
        neighbours = neighbours,
        previousDive = previousDive?.let { NeighbourDive(it, null, previousProfile) },
        nextDive = nextDive?.let { NeighbourDive(it, null, nextProfile) },
        samples = profileSamples,
        samplesError = samplesError,
        samplesPending = samplesPending,
        syncedAt = syncedAt,
        offline = offline,
        connected = connected,
    )

    /** A neighbour whose average depth differs from the current Dive, so the golden proves whose reference line it draws. */
    private fun neighbourDive() = dive(number = 43, avgDepthM = 9.0)
        .copy(id = "d2", site = DiveViewSite("site-2", "Canyon"))

    private fun dive(
        number: Int? = 42,
        overrides: List<String> = emptyList(),
        source: String = "device",
        recordings: List<DiveViewRecordingsItem> = listOf(recording()),
        fromProvider: String? = null,
        waterType: String? = "salt",
        waterMismatch: DiveViewWaterMismatch? = null,
        fromRecording: DiveViewFromRecording? = fromRecording(),
        durationSeconds: Double = 3_000.0,
        avgDepthM: Double = 12.0,
        notes: String? = null,
        cylinders: List<DiveViewCylindersItem> = emptyList(),
        sac: DiveViewSac? = null,
        sacMissing: String? = null,
        suit: DiveViewSuit? = null,
        lead: List<DiveViewLeadItem> = emptyList(),
        leadTotalKg: Double? = null,
        weightingFeedback: DiveViewWeightingFeedback? = null,
        participants: List<DiveViewParticipantsItem> = listOf(
            DiveViewParticipantsItem("diver-2", "Ada Byron", "buddy"),
            DiveViewParticipantsItem("diver-3", "Bo Chen", "guide"),
        ),
        position: DiveViewPosition? = null,
    ) = DiveView(
        id = "d1",
        diverId = "diver",
        version = 3,
        values = DiveViewValues(
            number = number,
            startsAt = DiveViewValuesStartsAt("2026-04-02T09:00:00Z", 7200),
            durationSeconds = durationSeconds,
            maxDepthM = 24.3,
            avgDepthM = avgDepthM,
            waterTemperatureC = 18.0,
        ),
        overrides = overrides,
        utcOffsetSource = source,
        fromProvider = fromProvider,
        fromRecording = fromRecording,
        notes = notes,
        site = if (fromProvider == null) dev.divehub.api.models.DiveViewSite("site-1", "Lighthouse Reef") else null,
        waterType = waterType,
        waterMismatch = waterMismatch,
        position = position,
        recordings = recordings,
        cylinders = cylinders,
        lead = lead,
        leadTotalKg = leadTotalKg,
        weightingFeedback = weightingFeedback,
        suit = suit,
        sac = sac,
        sacMissing = sacMissing,
        participants = participants,
        verificationCodes = emptyList(),
    )

    private fun fromRecording(maxDepthM: Double = 20.0) = DiveViewFromRecording(
        startsAt = DiveViewFromRecordingStartsAt("2026-04-02T09:00:00Z", 7200),
        durationSeconds = 3_000.0,
        maxDepthM = maxDepthM,
        avgDepthM = 12.0,
        waterTemperatureC = 18.0,
    )

    private fun recording(
        breaks: List<DiveViewRecordingsItemSummarySurfaceBreaksItem>? = null,
        gases: List<DiveViewRecordingsItemSummaryGasesItem> = listOf(gas()),
    ) = DiveViewRecordingsItem(
        id = "r1",
        isPrimary = true,
        device = DiveViewRecordingsItemDevice("garmin", "Descent Mk3", "777"),
        startsAt = "2026-04-02T09:00:00Z",
        durationSeconds = 3_000.0,
        maxDepthM = 24.3,
        parser = "fit",
        partOf = null,
        summary = DiveViewRecordingsItemSummary(
            diveNumber = 57,
            diveMode = "open_circuit",
            waterType = "salt",
            gases = gases,
            surfaceBreaks = breaks,
        ),
        channels = listOf("depth", "temperature", "tankPressure") +
            if (gases.size > 1) listOf("tankPressure:2") else emptyList(),
    )

    private fun gas(
        o2: Double = 32.0,
        volumeL: Double = 12.0,
        startPressureBar: Double = 200.0,
        endPressureBar: Double = 50.0,
    ) = DiveViewRecordingsItemSummaryGasesItem(
        o2 = o2,
        he = 0.0,
        tankVolumeL = volumeL,
        startPressureBar = startPressureBar,
        endPressureBar = endPressureBar,
    )

    /** A profile of ten minutes with a dive to 24 m, the same every run so the picture does not change by itself. */
    private fun samples(twoTanks: Boolean = false): RecordingSamplesView {
        val offsets = (0..75).map { it * 40_000 }
        val depths = offsets.mapIndexed { index, _ ->
            when {
                index <= 8 -> index * 2.8
                index <= 40 -> 22.4 + (index - 8) * 0.06
                else -> (24.3 - (index - 40) * 0.7).coerceAtLeast(0.0)
            }
        }
        val series = mutableListOf(
            RecordingSamplesViewSeriesItem("depth", offsets, depths),
            RecordingSamplesViewSeriesItem("temperature", offsets, offsets.map { 18.0 + it / 600_000.0 }),
            RecordingSamplesViewSeriesItem("tankPressure", offsets, offsets.mapIndexed { index, _ -> 200.0 - index * 2.0 }),
        )
        if (twoTanks) {
            series += RecordingSamplesViewSeriesItem("tankPressure:2", offsets, offsets.mapIndexed { index, _ -> 150.0 - index })
        }
        return RecordingSamplesView(
            recordingId = "r1",
            series = series,
        )
    }
}
