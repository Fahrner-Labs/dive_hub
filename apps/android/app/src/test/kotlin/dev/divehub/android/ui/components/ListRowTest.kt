package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `ListRow` (K6a, row 12): DiveRow, SettingsRow and the inline error row at their behaviour seams. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ListRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a dive row is one target and names its facts for TalkBack`() {
        var clicks = 0
        render {
            DiveRow(
                title = "Blue Hole",
                depth = "32.4",
                depthUnit = "m",
                duration = "48 min",
                facts = listOf("Dahab", "12 May"),
                onClick = { clicks += 1 },
            )
        }

        compose.onNodeWithText("Blue Hole").assertHasClickAction().performClick()
        assertEquals(1, clicks)
        compose.onNodeWithContentDescription("Dahab, 12 May").assertExists()
        compose.onNodeWithText("32.4 m").assertExists()
        compose.onNodeWithText("48 min").assertExists()
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `a dive row moves its figures under the title at 200 percent`() {
        render(fontScale = 2f) {
            DiveRow(
                title = "Sha’ab Abu Nuhas",
                depth = "32.4",
                depthUnit = "m",
                duration = "48 min",
                facts = listOf("Dahab", "12. Mai"),
                onClick = {},
            )
        }

        val facts = compose.onNodeWithContentDescription("Dahab, 12. Mai", useUnmergedTree = true).getBoundsInRoot()
        val duration = compose.onNodeWithText("48\u00A0min", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("expected figures below facts: facts=$facts duration=$duration", duration.top >= facts.bottom - 0.5.dp)
    }

    @Test
    fun `a settings row clicks and a disabled row keeps its reason and ignores taps`() {
        var clicks = 0
        render {
            Column {
                SettingsRow(
                    title = "Language",
                    subtitle = "English",
                    icon = R.drawable.ic_globe,
                    onClick = { clicks += 1 },
                )
                SettingsRow(
                    title = "Export data",
                    subtitle = "CSV",
                    icon = R.drawable.ic_download,
                    enabled = false,
                    disabledReason = "Needs a connection.",
                    onClick = { clicks += 10 },
                )
            }
        }

        compose.onNodeWithText("Language").performClick()
        assertEquals(1, clicks)

        compose.onNodeWithText("Export data").assertIsNotEnabled()
        compose.onNodeWithText("Needs a connection.").assertIsDisplayed()
        compose.onNodeWithText("Export data").performTouchInput { click() }
        assertEquals(1, clicks)
    }

    @Test
    fun `a settings row of two lines keeps its lead icon centred`() {
        render {
            SettingsRow(
                title = "Two\nlines",
                icon = R.drawable.ic_globe,
                showChevron = false,
            )
        }

        assertIconCentredOnTitle("Two\nlines")
    }

    @Test
    fun `a settings row of two lines at 200 percent keeps its lead icon centred`() {
        render(fontScale = 2f) {
            SettingsRow(
                title = "Two\nlines",
                icon = R.drawable.ic_globe,
                showChevron = false,
            )
        }

        assertIconCentredOnTitle("Two\nlines")
    }

    @Test
    fun `a settings row of exactly three lines places its lead icon beside the title`() {
        render {
            SettingsRow(
                title = "Two\nlines",
                subtitle = "and a third",
                icon = R.drawable.ic_globe,
                showChevron = false,
                trailing = { Text("Action", style = DiveHubText.meta) },
            )
        }

        assertIconBesideTitle("Two\nlines")
        val title = titleBounds("Two\nlines")
        val subtitle = compose.onNodeWithText("and a third", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val trailing = compose.onNodeWithText("Action", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertEquals(
            "the trailing slot stays centred on the row",
            ((title.top + subtitle.bottom) / 2).value,
            ((trailing.top + trailing.bottom) / 2).value,
            0.5f,
        )
    }

    @Test
    fun `a settings row of exactly three lines at 200 percent places its lead icon beside the title`() {
        render(fontScale = 2f) {
            SettingsRow(
                title = "Sync queue",
                icon = R.drawable.ic_list_checks,
                showChevron = false,
            ) {
                Text("0 waiting · 0 failed\n· 0 conflicted", style = DiveHubText.meta)
            }
        }

        assertIconBesideTitle("Sync queue")
    }

    @Test
    fun `a settings row over three lines places its lead icon on the title's first line`() {
        render {
            SettingsRow(
                title = "Diagnostics",
                icon = R.drawable.ic_bug,
                showChevron = false,
            ) {
                Text(
                    "This Dive Hub accepts diagnostics.\nLocal capture is on.\nEntries kept: 12.",
                    style = DiveHubText.meta,
                )
            }
        }

        assertIconBesideTitle("Diagnostics")
    }

    @Test
    fun `a settings row shows its status content and hides the chevron when asked`() {
        var clicks = 0
        render {
            Tile {
                SettingsRow(
                    title = "Sync now",
                    icon = R.drawable.ic_refresh_cw,
                    showChevron = false,
                    onClick = { clicks += 1 },
                ) {
                    Text("Syncing…")
                }
            }
        }

        compose.onNodeWithText("Syncing…").assertIsDisplayed()
        compose.onNodeWithText("Sync now").assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a settings row puts a trailing action beside its text`() {
        var clicks = 0
        render {
            SettingsRow(
                title = "Instance",
                subtitle = "https://dive.example",
                icon = R.drawable.ic_globe,
                trailing = {
                    Button(text = "Check again", onClick = { clicks += 1 }, variant = ButtonVariant.Quiet, small = true)
                },
            ) {
                Text("Not reachable")
            }
        }

        compose.onNodeWithText("Not reachable").assertIsDisplayed()
        compose.onNodeWithText("Check again").assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a grouped settings tile shows rows with a hairline and a status line`() {
        var clicks = 0
        render {
            SettingsTile {
                SettingsRow(
                    title = "Instance",
                    subtitle = "https://dive.example",
                    icon = R.drawable.ic_globe,
                    showChevron = true,
                    onClick = { clicks += 1 },
                ) {
                    Text("Connected")
                }
                SettingsRow(
                    title = "Sync now",
                    icon = R.drawable.ic_refresh_cw,
                    enabled = false,
                    dimmed = true,
                    disabledReason = "Needs a connection.",
                    showTopDivider = true,
                    onClick = { clicks += 10 },
                )
            }
        }

        compose.onNodeWithText("Connected").assertIsDisplayed()
        compose.onNodeWithText("Needs a connection.").assertIsDisplayed()
        compose.onNodeWithText("Instance").performClick()
        assertEquals(1, clicks)
        compose.onNodeWithText("Sync now").assertIsNotEnabled()
    }

    @Test
    fun `an inline error row announces itself and retries`() {
        var retries = 0
        render {
            ListRowError(
                message = "Dives could not be loaded.",
                retry = "Try again",
                onRetry = { retries += 1 },
            )
        }

        compose.onNodeWithText("Dives could not be loaded.")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
        compose.onNodeWithText("Try again").assertHasClickAction().performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `a fact row keeps a long label on one line beside its value`() {
        render {
            Box(Modifier.padding(16.dp)) {
                FactRow(label = "No-decompression", value = "24 min")
            }
        }

        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("No-decompression", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals("the label broke inside its word", 1, layouts.single().lineCount)
        val label = compose.onNodeWithText("No-decompression", useUnmergedTree = true).getBoundsInRoot()
        val value = compose.onNodeWithText("24 min", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("expected the value beside the label: label=$label value=$value", value.left >= label.right)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `a fact row puts its value under its label at 200 percent`() {
        render(fontScale = 2f) {
            FactRow(label = "Wassertemperatur", value = "27 °C", notes = listOf("Kommt vom Tauchplatz"))
        }

        val label = compose.onNodeWithText("Wassertemperatur", useUnmergedTree = true).getBoundsInRoot()
        val value = compose.onNodeWithText("27 °C", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("expected the value below the label: label=$label value=$value", value.top >= label.bottom - 0.5.dp)
    }

    private fun iconBounds() = compose.onNodeWithTag(SettingsRowLeadIconTag, useUnmergedTree = true)
        .getUnclippedBoundsInRoot()

    private fun titleBounds(title: String) = compose.onNodeWithText(title, useUnmergedTree = true)
        .getUnclippedBoundsInRoot()

    private fun assertIconCentredOnTitle(title: String) {
        val icon = iconBounds()
        val bounds = titleBounds(title)
        assertEquals(
            "the lead icon centre matches the text column centre",
            ((bounds.top + bounds.bottom) / 2).value,
            ((icon.top + icon.bottom) / 2).value,
            0.5f,
        )
    }

    private fun firstLineCentre(title: String): Dp {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(title, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val firstLineCentre = (layout.getLineTop(0) + layout.getLineBottom(0)) / 2 / compose.density.density
        return titleBounds(title).top + firstLineCentre.dp
    }

    private fun assertIconBesideTitle(title: String) {
        val icon = iconBounds()
        assertEquals("the lead icon stays 22 dp", 22f, (icon.right - icon.left).value, 0.01f)
        assertEquals("the lead icon stays 22 dp", 22f, (icon.bottom - icon.top).value, 0.01f)
        assertEquals(
            "the lead icon centre matches the title's first line centre",
            firstLineCentre(title).value,
            ((icon.top + icon.bottom) / 2).value,
            0.5f,
        )
    }

    private fun render(fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.padding(14.dp)) { content() }
                    }
                }
            }
        }
    }
}
