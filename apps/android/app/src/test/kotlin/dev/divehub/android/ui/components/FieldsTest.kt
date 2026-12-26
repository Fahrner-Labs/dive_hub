package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit field family (K8, components.md row 7): label, error, disabled reason, unit, eye toggle and search. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class FieldsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a text field edits its value`() {
        var value by mutableStateOf("Blue")
        render {
            TextField(value = value, onValueChange = { value = it }, label = "Dive site")
        }

        compose.onNodeWithText("Dive site").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertTextContains("Blue").performTextReplacement("Blue Hole")
        assertEquals("Blue Hole", value)
    }

    @Test
    fun `an error names the field as invalid and shows its message`() {
        render {
            TextField(
                value = "140",
                onValueChange = {},
                label = "Max depth",
                error = "Depth must be between 0 and 100 m.",
            )
        }

        compose.onNode(hasSetTextAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Depth must be between 0 and 100 m."))
        compose.onNodeWithText("Depth must be between 0 and 100 m.").assertIsDisplayed()
    }

    @Test
    fun `a disabled field shows its reason as help and ignores edits`() {
        var value = "Blue Hole"
        render {
            TextField(
                value = value,
                onValueChange = { value = it },
                label = "Dive site",
                enabled = false,
                disabledReason = "Locked while the dive is synced.",
            )
        }

        compose.onNodeWithText("Blue Hole").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithText("Locked while the dive is synced.").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `a number field shows its unit suffix`() {
        render {
            NumberField(
                value = "42",
                onValueChange = {},
                label = "Max depth",
                unit = "m",
                help = "Metres, 0 to 100.",
            )
        }

        compose.onNode(hasSetTextAction()).assertTextContains("42")
        compose.onNodeWithText("m").assertIsDisplayed()
        compose.onNodeWithText("Metres, 0 to 100.").assertIsDisplayed()
    }

    @Test
    fun `a number field shows its placeholder when empty`() {
        render {
            NumberField(
                value = "",
                onValueChange = {},
                label = "Descent",
                unit = "m/min",
                placeholder = "18",
            )
        }

        compose.onNodeWithText("18").assertIsDisplayed()
    }

    @Test
    fun `a password field has a named 48 dp eye toggle that keeps its name and reports its state`() {
        var visible by mutableStateOf(false)
        render {
            PasswordField(
                value = "secret",
                onValueChange = {},
                label = "Password",
                visible = visible,
                onToggleVisibility = { visible = !visible },
            )
        }

        compose.onNodeWithContentDescription("Show: Password")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performClick()
        assertTrue(visible)
        compose.onNodeWithContentDescription("Show: Password")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test
    fun `a field names its label and hint for TalkBack`() {
        render {
            TextField(value = "", onValueChange = {}, label = "Dive site", help = "Shown in the logbook.")
            TextField(
                value = "Blue Hole",
                onValueChange = {},
                label = "Locked site",
                enabled = false,
                disabledReason = "Locked while the dive is synced.",
            )
        }

        compose.onNodeWithContentDescription("Dive site. Shown in the logbook.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Locked site. Locked while the dive is synced.").assertIsDisplayed()
    }

    @Test
    fun `a search field clears its text and replaces the clear button with a spinner while searching`() {
        var value by mutableStateOf("Blue")
        var searching by mutableStateOf(false)
        render {
            SearchField(
                value = value,
                onValueChange = { value = it },
                label = "Search field",
                placeholder = "Search a site",
                searching = searching,
            )
        }

        compose.onNodeWithContentDescription("Clear the search").performClick()
        assertEquals("", value)
        compose.onNodeWithContentDescription("Clear the search").assertDoesNotExist()

        compose.runOnIdle { searching = true }
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        compose.onNodeWithText("Loading…").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear the search").assertDoesNotExist()
    }

    @Test
    fun `a search field takes a custom clear name`() {
        var value by mutableStateOf("Blue")
        render {
            SearchField(
                value = value,
                onValueChange = { value = it },
                label = "Search a site",
                clearContentDescription = "Clear the site search",
            )
        }

        compose.onNodeWithContentDescription("Clear the site search").performClick()
        assertEquals("", value)
    }

    @Test
    fun `a picker field is one button that names its label and value`() {
        var clicks = 0
        render {
            PickerField(
                value = "Blue Hole",
                onClick = { clicks += 1 },
                contentDescription = "Current site",
                trailingIcon = dev.divehub.android.R.drawable.ic_map_pin,
                label = "Current site",
                onClickLabel = "Choose a dive site",
            )
        }

        compose.onNodeWithText("Current site").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithContentDescription("Current site. Blue Hole")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a loading field shows its label and unit instead of an editable value`() {
        render {
            NumberField(
                value = "",
                onValueChange = {},
                label = "Duration",
                unit = "min",
                loading = true,
            )
        }

        compose.onNodeWithText("Duration").assertIsDisplayed()
        compose.onNodeWithText("min").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `a picker field without a visible label keeps its accessible name`() {
        render {
            PickerField(
                value = "19 Dec 2026",
                onClick = {},
                contentDescription = "Date",
                trailingIcon = dev.divehub.android.R.drawable.ic_calendar,
            )
        }

        compose.onNodeWithContentDescription("Date. 19 Dec 2026").assertIsDisplayed()
    }

    @Test
    fun `a focused field accepts the kit focus interaction`() {
        val source = MutableInteractionSource()
        render {
            TextField(
                value = "Blue Hole",
                onValueChange = {},
                label = "Dive site",
                interactionSource = source,
            )
        }

        compose.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        assertFalse(compose.onNode(hasSetTextAction()).fetchSemanticsNode().config.contains(SemanticsProperties.Disabled))
    }

    @Test
    fun `a time field keeps room around its focus ring inside its box`() {
        val source = MutableInteractionSource()
        render {
            TimeField(value = "10", onValueChange = {}, label = "Hour", interactionSource = source)
        }

        compose.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        val bounds = compose.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
        assertTrue("the field leaves ring space on the left", bounds.left >= 4.dp)
        assertTrue("the field leaves ring space at the top", bounds.top >= 4.dp)
        assertEquals(96f, (bounds.right - bounds.left).value, 0.5f)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `a search placeholder stays on one line and shrinks at large text`() {
        render(fontScale = 2f) {
            Box(Modifier.fillMaxSize().padding(24.dp)) {
                SearchField(
                    value = "",
                    onValueChange = {},
                    label = "Taucher suchen",
                    placeholder = "Taucher suchen",
                    showLabel = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        val field = compose.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
        assertTrue("the search field stays on one line", field.bottom - field.top <= 64.dp)
        val placeholder = compose.onNodeWithText("Taucher suchen", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("the placeholder stays on one line", placeholder.bottom - placeholder.top <= 64.dp)
    }

    private fun render(
        fontScale: Float? = null,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize()) { content() }
                    }
                }
            }
        }
    }
}
