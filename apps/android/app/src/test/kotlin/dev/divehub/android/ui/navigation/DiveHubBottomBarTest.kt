package dev.divehub.android.ui.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The custom bottom bar (components.md row 4): up to five destinations, one selected mark and a capped label. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DiveHubBottomBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h891dp-xxhdpi")
    fun `five destinations share the bar and each keeps a 48 dp target`() {
        val labels = listOf("Home", "Logbook", "Plan", "Places", "Gear")
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveHubBottomBar(
                    items = labels.map { label ->
                        BottomBarItem(
                            icon = R.drawable.ic_book,
                            label = label,
                            selected = label == "Logbook",
                            onClick = {},
                        )
                    },
                )
            }
        }

        val widths = labels.map { label ->
            val destination = compose.onNodeWithText(label).assertIsDisplayed()
            destination.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            val bounds = destination.getBoundsInRoot()
            (bounds.right - bounds.left).value
        }

        assertTrue("the five widths are equal: $widths", widths.max() - widths.min() <= 1f)
        assertTrue("each destination is at least 48 dp wide: $widths", widths.all { it >= 48f })
    }

    @Test
    fun `the bar ships home logbook plan places and gear and no empty destination`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveHubBottomBar(selected = AppTab.Home, onSelect = {})
            }
        }

        compose.onNodeWithText("Home").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("Logbook").assertIsDisplayed()
        compose.onNodeWithText("Plan").assertIsDisplayed()
        compose.onNodeWithText("Places").assertIsDisplayed()
        compose.onNodeWithText("Gear").assertIsDisplayed()
    }

    @Test
    fun `the current destination is a selected tab and tapping another moves the mark`() {
        var selected by mutableStateOf(AppTab.Logbook)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveHubBottomBar(selected = selected, onSelect = { selected = it })
            }
        }

        compose.onNodeWithText("Logbook")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))

        compose.onNodeWithText("Plan").performClick()

        compose.runOnIdle { assertEquals(AppTab.Plan, selected) }
        compose.onNodeWithText("Plan").assertIsSelected()
        compose.onNodeWithText("Logbook").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    @Test
    fun `the label stops scaling at 1_2x and the current label is weight 600`() {
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    DiveHubBottomBar(selected = AppTab.Logbook, onSelect = {})
                }
            }
        }

        compose.waitForIdle()
        val labelAt1x = labelLayout("Logbook")
        val currentAt1x = labelLayout("Plan")
        compose.runOnIdle { fontScale = 2f }
        compose.waitForIdle()
        val labelAt2x = labelLayout("Logbook")

        assertEquals(1f, labelAt1x.fontScale, 0.001f)
        assertEquals(1.2f, labelAt2x.fontScale, 0.001f)
        assertEquals(11f, labelAt1x.fontSize, 0.001f)
        assertEquals(FontWeight.SemiBold, labelAt1x.fontWeight)
        assertEquals(FontWeight.Normal, currentAt1x.fontWeight)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the German Gear bar label fits and its full title stays for TalkBack`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    DiveHubBottomBar(selected = AppTab.Gear, onSelect = {})
                }
            }
        }

        compose.onNodeWithText("Material").assertIsDisplayed().assertIsSelected()
        assertTrue("the German Gear bar label is not ellipsized", !labelLayout("Material").ellipsized)
        assertTrue("the German Gear label fits beside Logbuch", !labelLayout("Logbuch").ellipsized)
        compose.onNodeWithText("Material").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Ausrüstung")),
        )
    }

    @Test
    fun `a due count shows on the Gear item, caps its display and TalkBack reads the exact number`() {
        var dueCount by mutableStateOf<Int?>(3)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveHubBottomBar(selected = AppTab.Home, onSelect = {}, gearDueCount = dueCount)
            }
        }

        compose.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Gear, 3 equipment services due").assertIsDisplayed()

        compose.runOnIdle { dueCount = 12 }
        compose.waitForIdle()
        compose.onNodeWithText("9+", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Gear, 12 equipment services due").assertIsDisplayed()

        compose.runOnIdle { dueCount = 0 }
        compose.waitForIdle()
        compose.onNodeWithText("9+", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("0", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Gear, 12 equipment services due").assertDoesNotExist()
        compose.onNodeWithContentDescription("Gear").assertIsDisplayed()
    }

    @Test
    fun `one due service reads singular for TalkBack`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveHubBottomBar(selected = AppTab.Home, onSelect = {}, gearDueCount = 1)
            }
        }

        compose.onNodeWithText("1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Gear, 1 equipment service due").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the German Gear item reads the due count with its full title`() {
        var dueCount by mutableStateOf(1)
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    DiveHubBottomBar(selected = AppTab.Gear, onSelect = {}, gearDueCount = dueCount)
                }
            }
        }

        compose.onNodeWithText("Material").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Ausrüstung, 1 Wartung fällig").assertIsSelected()

        compose.runOnIdle { dueCount = 3 }
        compose.waitForIdle()
        compose.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Ausrüstung, 3 Wartungen fällig").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the capped due count fits inside its 18 dp circle at 2_0x`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    DiveHubBottomBar(selected = AppTab.Home, onSelect = {}, gearDueCount = 14)
                }
            }
        }

        compose.onNodeWithTag("bottom_bar_count", useUnmergedTree = true)
            .assertWidthIsEqualTo(18.dp)
            .assertHeightIsEqualTo(18.dp)
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("9+", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val naturalWidth = layout.multiParagraph.maxIntrinsicWidth
        assertTrue(
            "the capped count is not clipped horizontally: measured=${layout.size.width} natural=$naturalWidth",
            layout.size.width >= naturalWidth,
        )
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `a long destination name truncates visually but stays whole for TalkBack`() {
        val labels = listOf("One", "Two", "Three", "Four", "Einstellungen")
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    DiveHubBottomBar(
                        items = labels.map { label ->
                            BottomBarItem(
                                icon = R.drawable.ic_book,
                                label = label,
                                selected = label == "Einstellungen",
                                onClick = {},
                            )
                        },
                    )
                }
            }
        }

        val layout = labelLayout("Einstellungen")
        assertTrue("the long label is ellipsized", layout.ellipsized)
        compose.onNodeWithText("Einstellungen").assertIsDisplayed().assertIsSelected()
    }

    private data class LabelLayout(
        val fontScale: Float,
        val fontSize: Float,
        val fontWeight: FontWeight?,
        val ellipsized: Boolean,
    )

    private fun labelLayout(label: String): LabelLayout {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(label, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        return LabelLayout(
            fontScale = layout.layoutInput.density.fontScale,
            fontSize = layout.layoutInput.style.fontSize.value,
            fontWeight = layout.layoutInput.style.fontWeight,
            ellipsized = layout.isLineEllipsized(0),
        )
    }
}
