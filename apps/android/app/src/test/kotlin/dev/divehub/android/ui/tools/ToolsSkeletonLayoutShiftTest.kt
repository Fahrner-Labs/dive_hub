package dev.divehub.android.ui.tools

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.assertBoundsKept
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200Response
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseAdjustmentsItem
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseBasis
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseBasisDivesItem
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseLeftOut
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseRange
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseReserve
import dev.divehub.api.models.ApiDiversIdLeadEstimateGet200ResponseWeightCheck
import dev.divehub.api.models.ApiDiversIdLoadingsGet200Response
import dev.divehub.api.models.ApiDiversIdLoadingsGet200ResponseBasis
import dev.divehub.api.models.ApiDiversIdLoadingsGet200ResponseCns
import dev.divehub.api.models.ApiDiversIdLoadingsGet200ResponseN2
import dev.divehub.api.models.ApiDiversIdLoadingsGet200ResponseNoFly
import dev.divehub.api.models.ApiDiversIdLoadingsGet200ResponseNoFlySource
import dev.divehub.api.models.ApiDiversIdLoadingsGet200ResponseOtu
import dev.divehub.shared.planning.CylinderMaterial
import dev.divehub.shared.planning.PlanningSacResult
import dev.divehub.shared.planning.PlanningSacSource
import dev.divehub.shared.planning.SuitType
import dev.divehub.shared.tools.GasPlanToolDiver
import dev.divehub.shared.tools.GasPlanToolInput
import dev.divehub.shared.tools.GasPlanToolLevel
import dev.divehub.shared.tools.ToolDiverSource
import dev.divehub.shared.tools.ToolSources
import dev.divehub.shared.tools.WEIGHT_CHECK_STEPS
import dev.divehub.shared.tools.gasPlan
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * FAH-1004: the Gas plan, Lead estimate and Current loadings skeletons are as tall as their default loaded answers, so
 * nothing below them jumps; and the Gas plan's "No Divers" notice never shows while loading and leaves "Add a guest" where
 * it is. The default answers are the ones a Diver with synced dives sees first.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ToolsSkeletonLayoutShiftTest {
    private companion object {
        const val ToleranceDp = 0.5f
    }

    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
    }

    @After
    fun restoreZone() = TimeZone.setDefault(previousZone)

    private val ownDiver = ToolDiverSource(
        id = "diver",
        name = "Elena",
        isOwn = true,
        planningSac = PlanningSacResult(16.0, 12, PlanningSacSource.logbook),
    )

    private fun gasPlanInputs() = GasPlanInputs(
        levels = listOf(GasPlanLevelInput("30.0", "20.0")),
        divers = listOf(
            GasPlanDiverInput(diverId = "diver", name = "Elena", volume = "12.0", pressure = "200.0", sac = ""),
        ),
    )

    private fun gasPlanLoaded(known: List<ToolDiverSource>): GasPlanUiState {
        val sources = ToolSources(divers = known)
        return GasPlanUiState(
            loading = false,
            syncedAt = "2026-11-18T08:00:00Z",
            knownDivers = known,
            inputs = gasPlanInputs(),
            answer = gasPlan(
                GasPlanToolInput(
                    o2 = 21.0,
                    levels = listOf(GasPlanToolLevel(30.0, 20.0)),
                    divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, diverId = "diver")),
                ),
                sources,
            ),
        )
    }

    private fun leadLoaded() = LeadEstimateUiState(
        loading = false,
        personalized = true,
        syncedAt = "2026-11-18T08:00:00Z",
        inputs = LeadInputs(
            suit = SuitType.wetsuit,
            thickness = "5",
            cylinders = listOf(LeadCylinderInput("12", CylinderMaterial.steel)),
        ),
        answer = ApiDiversIdLeadEstimateGet200Response(
            unit = "kg",
            total = 8.5,
            range = ApiDiversIdLeadEstimateGet200ResponseRange(7.0, 10.0),
            confidence = "medium",
            basis = ApiDiversIdLeadEstimateGet200ResponseBasis(
                kind = "dives",
                dives = listOf(
                    ApiDiversIdLeadEstimateGet200ResponseBasisDivesItem(
                        diveId = "dive-1",
                        startsAt = "2026-11-17T09:00:00.000Z",
                        number = 12,
                        carried = 8.0,
                        needed = 8.0,
                        weight = 2.0,
                    ),
                ),
                personal = 5.0,
            ),
            adjustments = listOf(
                ApiDiversIdLeadEstimateGet200ResponseAdjustmentsItem(kind = "cylinder", amount = 1.5),
                ApiDiversIdLeadEstimateGet200ResponseAdjustmentsItem(kind = "water", amount = 0.5, water = "salt"),
            ),
            missing = emptyList(),
            reserve = ApiDiversIdLeadEstimateGet200ResponseReserve(bar = 50.0, fromDives = false),
            leftOut = ApiDiversIdLeadEstimateGet200ResponseLeftOut(noWaterType = 0),
            weightCheck = ApiDiversIdLeadEstimateGet200ResponseWeightCheck(steps = WEIGHT_CHECK_STEPS, reserveBar = 50.0),
        ),
    )

    private fun loadingsLoaded() = LoadingsUiState(
        loading = false,
        personalized = true,
        syncedAt = "2026-11-18T08:00:00Z",
        answer = ApiDiversIdLoadingsGet200Response(
            computedAt = "2026-11-19T12:00:00.000Z",
            basis = ApiDiversIdLoadingsGet200ResponseBasis(
                windowHours = 72,
                divesUsed = 2,
                divesSkippedNoProfile = 0,
                lastDiveEndedAt = "2026-11-19T09:00:00.000Z",
            ),
            n2 = ApiDiversIdLoadingsGet200ResponseN2(42.3, 85.0),
            cns = ApiDiversIdLoadingsGet200ResponseCns(percentNow = 20.0, percentAtLastDiveEnd = 40.0, halfLifeMinutes = 90),
            otu = ApiDiversIdLoadingsGet200ResponseOtu(12.5),
            noFly = ApiDiversIdLoadingsGet200ResponseNoFly(
                hours = 18,
                reason = "several",
                until = "2026-11-20T06:00:00.000Z",
                source = ApiDiversIdLoadingsGet200ResponseNoFlySource(
                    title = "DAN 2002: guidelines for flying after diving",
                    url = "https://dan.org/",
                ),
            ),
        ),
    )

    /** Renders [content] at [fontScale], lets the skeleton show, swaps to [loaded] and compares the tagged region. */
    private fun <S> assertAnswerKept(
        tag: String,
        fontScale: Float,
        loadingState: S,
        loaded: S,
        checkTop: Boolean = true,
        content: @androidx.compose.runtime.Composable (S) -> Unit,
    ) {
        var state by mutableStateOf(loadingState)
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    content(state)
                }
            }
        }
        compose.mainClock.advanceTimeBy(250)
        compose.waitForIdle()
        val before = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        state = loaded
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        val after = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        if (checkTop) assertEquals("$tag top", before.top.value, after.top.value, ToleranceDp)
        assertEquals("$tag height", (before.bottom - before.top).value, (after.bottom - after.top).value, ToleranceDp)
    }

    private fun gasPlanScreen(state: GasPlanUiState) = @androidx.compose.runtime.Composable {
        GasPlanScreen(
            state = state, imperial = false, onBack = {}, onChange = {}, onAddLevel = {}, onRemoveLevel = {},
            onAddDiver = {}, onAddGuest = {}, onRemoveDiver = {}, onReload = {},
        )
    }

    private fun gasPlanAnswerKept(fontScale: Float) {
        val inputs = gasPlanInputs()
        // FAH-1027: the picker slot is held, so the answer keeps its top as well as its height.
        assertAnswerKept(GasPlanAnswerTag, fontScale, GasPlanUiState(loading = true, inputs = inputs), gasPlanLoaded(listOf(ownDiver))) {
            gasPlanScreen(it)()
        }
    }

    private fun manyDivers(count: Int) = List(count) { index ->
        ToolDiverSource(id = "d$index", name = "Diver number $index", isOwn = index == 0, planningSac = PlanningSacResult(16.0, 12, PlanningSacSource.logbook))
    }

    /** FAH-1027: "Add a guest" and the answer keep their place when the synced Divers (or the read error) arrive. */
    private fun gasPlanControlsKept(fontScale: Float, loaded: GasPlanUiState) {
        var state by mutableStateOf(GasPlanUiState(loading = true, inputs = gasPlanInputs()))
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    gasPlanScreen(state)()
                }
            }
        }
        compose.mainClock.advanceTimeBy(250)
        compose.waitForIdle()
        val guest = { compose.onNode(hasText("Add a guest") and hasClickAction()).getUnclippedBoundsInRoot() }
        val answer = { compose.onNodeWithTag(GasPlanAnswerTag).getUnclippedBoundsInRoot() }
        val guestBefore = guest()
        val answerBefore = answer()
        state = loaded
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertEquals("Add a guest top", guestBefore.top.value, guest().top.value, ToleranceDp)
        assertEquals("answer top", answerBefore.top.value, answer().top.value, ToleranceDp)
    }

    @Test
    fun `Add a guest keeps its place when one synced Diver arrives at 1x and 2x`() {
        gasPlanControlsKept(1f, gasPlanLoaded(listOf(ownDiver)))
    }

    @Test
    fun `Add a guest keeps its place when one synced Diver arrives at 2x`() {
        gasPlanControlsKept(2f, gasPlanLoaded(listOf(ownDiver)))
    }

    @Test
    fun `Add a guest keeps its place when twelve synced Divers arrive at 1x`() {
        gasPlanControlsKept(1f, gasPlanLoaded(manyDivers(12)))
    }

    @Test
    fun `Add a guest keeps its place when twelve synced Divers arrive at 2x`() {
        gasPlanControlsKept(2f, gasPlanLoaded(manyDivers(12)))
    }

    @Test
    fun `Add a guest keeps its place when the read fails at 1x`() {
        gasPlanControlsKept(1f, GasPlanUiState(loading = false, storeError = GasPlanViewModel.STORE_UNREADABLE, inputs = gasPlanInputs()))
    }

    @Test
    fun `Add a guest keeps its place when the read fails at 2x`() {
        gasPlanControlsKept(2f, GasPlanUiState(loading = false, storeError = GasPlanViewModel.STORE_UNREADABLE, inputs = gasPlanInputs()))
    }

    @Test
    fun `the picker hint is real text while loading and the none line replaces the row`() {
        var state by mutableStateOf(GasPlanUiState(loading = true, inputs = gasPlanInputs()))
        compose.setContent { DiveHubTheme(darkTheme = false) { gasPlanScreen(state)() } }
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("From your synced Divers:").assertExists()
        state = gasPlanLoaded(emptyList())
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("No synced Divers yet.").assertExists()
    }

    private fun leadAnswerKept(fontScale: Float) {
        val loaded = leadLoaded()
        assertAnswerKept(LeadAnswerTag, fontScale, LeadEstimateUiState(loading = true, inputs = loaded.inputs), loaded) {
            LeadEstimateScreen(
                state = it, imperial = false, onBack = {}, onOpenDive = {}, onChange = {}, onAddCylinder = {},
                onRemoveCylinder = {}, onReload = {},
            )
        }
    }

    private fun loadingsAnswerKept(fontScale: Float) =
        assertAnswerKept(LoadingsAnswerTag, fontScale, LoadingsUiState(loading = true), loadingsLoaded()) {
            LoadingsScreen(state = it, onBack = {}, onReload = {})
        }

    @Test
    fun `the gas plan skeleton matches the default plan's answer at 1x`() = gasPlanAnswerKept(1f)

    @Test
    fun `the gas plan skeleton matches the default plan's answer at 2x`() = gasPlanAnswerKept(2f)

    @Test
    fun `the lead skeleton matches the default estimate at 1x`() = leadAnswerKept(1f)

    @Test
    fun `the lead skeleton matches the default estimate at 2x`() = leadAnswerKept(2f)

    @Test
    fun `the loadings skeleton matches the default answer at 1x`() = loadingsAnswerKept(1f)

    @Test
    fun `the loadings skeleton matches the default answer at 2x`() = loadingsAnswerKept(2f)

    @Test
    fun `the no Divers notice never shows while loading`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                gasPlanScreen(GasPlanUiState(loading = true, inputs = gasPlanInputs()))()
            }
        }
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("No Divers are synced", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the no Divers notice does not claim there are none when the store could not be read`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                gasPlanScreen(GasPlanUiState(loading = false, storeError = GasPlanViewModel.STORE_UNREADABLE))()
            }
        }
        compose.onNodeWithText("No Divers are synced", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the no Divers notice arrives below Add a guest and leaves it in place`() {
        var state by mutableStateOf(GasPlanUiState(loading = true, inputs = gasPlanInputs()))
        compose.setContent {
            DiveHubTheme(darkTheme = false) { gasPlanScreen(state)() }
        }
        compose.mainClock.advanceTimeBy(250)
        compose.assertBoundsKept(
            name = "Add a guest",
            find = { compose.onNode(hasText("Add a guest") and hasClickAction()) },
            change = { state = gasPlanLoaded(emptyList()) },
        )
        val guest = compose.onNode(hasText("Add a guest") and hasClickAction()).getBoundsInRoot()
        val notice = compose.onNodeWithText("No Divers are synced", substring = true)
        notice.assertExists()
        assertEquals(true, notice.getBoundsInRoot().top >= guest.bottom)
    }
}
