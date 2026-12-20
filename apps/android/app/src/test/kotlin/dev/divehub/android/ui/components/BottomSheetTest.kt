package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.DiveHubText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit BottomSheet (K8, components.md row 9): 48 dp rows, a loading skeleton and the search no-match state. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class BottomSheetTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a sheet row is a 48 dp button that clicks`() {
        var picked = 0
        render {
            BottomSheet(onDismissRequest = {}) {
                BottomSheetRow("Add photo", onClick = { picked++ }, icon = R.drawable.ic_plus)
            }
        }

        compose.onNodeWithText("Add photo")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, picked)
    }

    @Test
    fun `a loading sheet shows skeleton rows and names its loading state`() {
        render {
            BottomSheet(onDismissRequest = {}, loading = true) {
                BottomSheetRow("Add photo", onClick = {})
            }
        }

        compose.onNodeWithText("Add photo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun `a search sheet shows the status line and the way on when nothing matches`() {
        var added = 0
        render {
            BottomSheet(onDismissRequest = {}) {
                SearchField(
                    value = "Atlantis",
                    onValueChange = {},
                    label = "Search a site",
                )
                Text(
                    "No match. Add it as a new site.",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BottomSheetRow("Add it as a new site", onClick = { added++ }, icon = R.drawable.ic_plus)
            }
        }

        compose.onNodeWithText("No match. Add it as a new site.").assertIsDisplayed()
        compose.onNodeWithText("Add it as a new site").assertIsDisplayed().performClick()
        assertEquals(1, added)
    }

    @Test
    fun `a sheet row with an icon keeps the icon decorative`() {
        render {
            BottomSheet(onDismissRequest = {}) {
                BottomSheetRow("Share", onClick = {}, icon = R.drawable.ic_chevron_right)
            }
        }

        compose.onNodeWithText("Share").assertIsDisplayed()
        compose.onNodeWithContentDescription("Share").assertDoesNotExist()
    }

    private fun render(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }
}
