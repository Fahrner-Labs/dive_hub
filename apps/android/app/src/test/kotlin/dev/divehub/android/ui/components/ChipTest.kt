package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DarkPalette
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `FilterChip` and `Segment` (K6b, row 11): the selected mark, the count, the 48 dp target and disabled taps. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ChipTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a chip toggles its selected state and announces it as a checkbox`() {
        var selected by mutableStateOf(false)
        render {
            FilterChip("Night dives", selected = selected, onClick = { selected = !selected })
        }

        compose.onNodeWithText("Night dives")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
            .performClick()
        compose.onNodeWithText("Night dives").assertIsSelected()
    }

    @Test
    fun `a single-select chip announces itself as a radio button`() {
        render {
            FilterChip("Buddy", selected = true, onClick = {}, role = Role.RadioButton)
        }

        compose.onNodeWithText("Buddy")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
    }

    @Test
    fun `a chip carries its count in the same label`() {
        var clicks = 0
        render {
            FilterChip("No recording", selected = false, count = 14, onClick = { clicks += 1 })
        }

        compose.onNodeWithText("No recording\u00A014").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a chip keeps a 48 dp target and a disabled chip ignores taps`() {
        var clicks = 0
        render {
            Column {
                FilterChip("Night dives", selected = true, onClick = { clicks += 1 })
                FilterChip("Wreck", selected = false, count = 0, enabled = false, onClick = { clicks += 1 })
            }
        }

        compose.onNodeWithText("Night dives").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Wreck\u00A00").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `a segment selects an option and moves the selected mark`() {
        var selected by mutableIntStateOf(0)
        render {
            Segment(
                options = listOf("Mine", "Buddies"),
                selectedIndex = selected,
                onSelect = { selected = it },
            )
        }

        compose.onNodeWithText("Mine")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        compose.onNodeWithText("Buddies").performClick()

        assertEquals(1, selected)
        compose.onNodeWithText("Buddies").assertIsSelected()
        compose.onNodeWithText("Mine")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    @Test
    fun `every segment option keeps a 48 dp target`() {
        render {
            Segment(options = listOf("Mine", "Buddies"), selectedIndex = 0, onSelect = {})
        }

        compose.onNodeWithText("Mine").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Buddies").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `segment labels stay on one line at large text`() {
        render(fontScale = 2f) {
            Box(Modifier.fillMaxSize().padding(24.dp)) {
                Segment(
                    options = listOf("Tauchplätze", "Tauchbasen"),
                    selectedIndex = 0,
                    onSelect = {},
                    modifier = Modifier.fillMaxWidth(),
                    fullWidth = true,
                )
            }
        }

        val sites = compose.onNodeWithText("Tauchplätze").getUnclippedBoundsInRoot()
        assertTrue("the sites label stays on one line", sites.bottom - sites.top <= 48.dp)
        val centres = compose.onNodeWithText("Tauchbasen").getUnclippedBoundsInRoot()
        assertTrue("the centres label stays on one line", centres.bottom - centres.top <= 48.dp)
    }

    @Test
    fun `unselected chip and segment use the control border in the light scheme`() {
        render(darkTheme = false) { UnselectedSpecimen() }

        assertTopBorder("chip", LightPalette.borderStrong)
        assertTopBorder("segment", LightPalette.borderStrong)
    }

    @Test
    fun `unselected chip and segment use the control border in the dark scheme`() {
        render(darkTheme = true) { UnselectedSpecimen() }

        assertTopBorder("chip", DarkPalette.borderStrong)
        assertTopBorder("segment", DarkPalette.borderStrong)
    }

    @Composable
    private fun UnselectedSpecimen() {
        Column {
            Box(Modifier.testTag("chip")) {
                FilterChip("Night dives", selected = false, onClick = {})
            }
            Box(Modifier.testTag("segment")) {
                Segment(options = listOf("Mine", "Buddies"), selectedIndex = 0, onSelect = {})
            }
        }
    }

    private fun assertTopBorder(tag: String, expected: Color) {
        val image = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        assertEquals(
            "top border of $tag should be the control-border token",
            expected.toArgb(),
            image.getPixel(image.width / 2, 1),
        )
    }

    private fun render(
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize()) { content() }
                    }
                }
            }
        }
    }
}
