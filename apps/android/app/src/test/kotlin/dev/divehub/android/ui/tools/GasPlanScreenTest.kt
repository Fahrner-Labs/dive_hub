package dev.divehub.android.ui.tools

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LightPalette
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.shared.tools.GasPlanToolDiver
import dev.divehub.shared.tools.GasPlanToolInput
import dev.divehub.shared.tools.GasPlanToolLevel
import dev.divehub.shared.tools.RULE_RESERVE
import dev.divehub.shared.tools.ToolDiverSource
import dev.divehub.shared.tools.ToolSources
import dev.divehub.shared.tools.gasPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The gas plan screen's one live region per answer and its default rate hints (FAH-928). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class GasPlanScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a does-not-fit plan that is also below rock bottom and recent announces only the verdict`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(30.0, 40.0)),
            divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 18.0, diverId = "diver")),
            rule = RULE_RESERVE,
            bar = "50",
            sources = ToolSources(
                divers = listOf(
                    ToolDiverSource(
                        id = "diver",
                        name = "Elena",
                        isOwn = true,
                        recentDiveEndedAt = "2026-11-18T09:00:00Z",
                    ),
                ),
            ),
        )
        assertTrue(state.answer?.fits == false)
        assertTrue(state.answer?.divers.orEmpty().any { it.belowRockBottom })
        assertTrue(state.answer?.divers.orEmpty().any { it.recentDiveEndedAt != null })

        render(state)

        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertCountEquals(1)
        compose.onNodeWithText("The plan does not fit.")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
        compose.onNodeWithText("This rule leaves less than rock bottom.")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        compose.onNodeWithText("A Diver dived within the last 48 hours; the real limit is shorter than shown.")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        compose.onNodeWithText(
            "This plan checks the gas, the MOD and 40\u00A0m. It does not check the no-decompression limit over several levels: your dive computer does.",
        ).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `a fitting plan announces only the fits line`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 20.0), GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Elena", 15.0, 240.0, sacLpm = 16.0)),
        )
        assertTrue(state.answer?.fits == true)

        render(state)

        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertCountEquals(1)
        compose.onNodeWithText("The plan fits.", substring = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `a fitting plan draws the verdict line in body strong and keeps its live region`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 20.0), GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Elena", 15.0, 240.0, sacLpm = 16.0)),
        )
        assertTrue(state.answer?.fits == true)

        render(state)

        compose.onNodeWithText("The plan fits.", substring = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("The plan fits.", substring = true, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val style = layouts.single().layoutInput.style
        assertEquals(16f, style.fontSize.value, 0.001f)
        assertEquals(DiveHubText.bodyStrong.fontSize.value, style.fontSize.value, 0.001f)
        assertEquals(DiveHubText.bodyStrong.lineHeight.value, style.lineHeight.value, 0.001f)
        assertEquals(FontWeight.Medium, style.fontWeight)
        assertEquals(LightPalette.text, style.color)
    }

    @Test
    fun `a fitting plan says the last level ends at its dive minute`() {
        val state = state(
            levels = listOf(GasPlanToolLevel(18.0, 20.0), GasPlanToolLevel(30.0, 10.0)),
            divers = listOf(GasPlanToolDiver("Elena", 15.0, 240.0, sacLpm = 16.0)),
        )
        assertTrue(state.answer?.fits == true)
        val minute = Math.floor(state.answer!!.leaveLastLevelAtMinute!!).toInt()

        render(state)

        compose.onNode(hasScrollAction()).performScrollToNode(
            hasText("The plan fits. Last level until dive minute $minute."),
        )
        compose.onNodeWithText("The plan fits. Last level until dive minute $minute.").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the EN 13319 water chip keeps its density on one line at 320 dp`() {
        render(GasPlanUiState(loading = false))

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("EN 13319", substring = true))
        val chip = compose.onNodeWithText("EN 13319", substring = true, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        chip.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) }
        assertTrue("the chip wraps: $lines", layout.lineCount > 1)
        val density = lines.single { it.contains("1020") }
        assertTrue("the density sits on one line: $lines", density.contains("m³"))
        assertEquals(
            "the chip breaks only before the density: $lines",
            listOf("EN 13319", "(1020\u00A0kg/m³)"),
            lines.map { it.replace("\u2060", "").trim() },
        )
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the level and Diver titles read whole on one line next to the remove button at 320 dp`() {
        render(state(levels = listOf(GasPlanToolLevel(18.0, 10.0)), divers = listOf(GasPlanToolDiver("Elena", 12.0, 200.0, sacLpm = 16.0))))
        for (title in listOf("Tiefe 1", "Person 1")) {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(title))
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(title, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals("$title breaks", 1, layouts.single().lineCount)
        }
    }

    @Test
    fun `the empty descent and ascent fields show the default rates in metric`() {
        render(GasPlanUiState(loading = false))

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("18"))
        compose.onNodeWithText("18").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("9"))
        compose.onNodeWithText("9").assertIsDisplayed()
    }

    @Test
    fun `the empty descent and ascent fields show the default rates rounded in imperial`() {
        render(GasPlanUiState(loading = false), imperial = true)

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("59"))
        compose.onNodeWithText("59").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("30"))
        compose.onNodeWithText("30").assertIsDisplayed()
    }

    @Test
    fun `the add level and add guest fills span the field edges`() {
        render(GasPlanUiState(loading = false))
        val field = compose.onNode(hasSetTextAction() and hasContentDescription("Mix (O₂ %)", substring = true))
            .getUnclippedBoundsInRoot()

        listOf("Add a level", "Add a guest").forEach { label ->
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(label))
            val button = compose.onNode(hasText(label) and hasClickAction()).getUnclippedBoundsInRoot()
            assertEquals("$label visible left edge", field.left.value, (button.left + ButtonRingSpace).value, 1f)
            assertEquals("$label visible right edge", field.right.value, (button.right - ButtonRingSpace).value, 1f)
        }
    }

    private fun render(state: GasPlanUiState, imperial: Boolean = false) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                GasPlanScreen(
                    state = state,
                    imperial = imperial,
                    onBack = {},
                    onChange = {},
                    onAddLevel = {},
                    onRemoveLevel = {},
                    onAddDiver = {},
                    onAddGuest = {},
                    onRemoveDiver = {},
                    onReload = {},
                )
            }
        }
    }

    private fun state(
        levels: List<GasPlanToolLevel>,
        divers: List<GasPlanToolDiver>,
        rule: String? = null,
        bar: String = "",
        sources: ToolSources = ToolSources(),
    ): GasPlanUiState {
        val inputs = GasPlanInputs(
            o2 = "",
            levels = levels.map { GasPlanLevelInput(it.depthM.toString(), it.minutes.toString()) },
            divers = divers.map {
                GasPlanDiverInput(
                    diverId = it.diverId,
                    name = it.name,
                    volume = it.volumeL.toString(),
                    pressure = it.startPressureBar.toString(),
                    sac = it.sacLpm?.toString() ?: "",
                )
            },
            rule = rule,
            bar = bar,
        )
        return GasPlanUiState(
            loading = false,
            knownDivers = sources.divers,
            inputs = inputs,
            answer = gasPlan(
                GasPlanToolInput(
                    o2 = 21.0,
                    levels = levels,
                    divers = divers,
                    rule = rule,
                    bar = bar.toDoubleOrNull(),
                ),
                sources,
            ),
        )
    }
}
