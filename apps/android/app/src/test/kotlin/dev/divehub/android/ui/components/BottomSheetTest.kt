package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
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
import androidx.compose.ui.test.onNodeWithTag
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
    fun `a load that ends within 150 ms never shows the sheet skeleton`() {
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        render {
            BottomSheet(onDismissRequest = {}, loading = loading) {
                BottomSheetRow("Add photo", onClick = {})
            }
        }
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertDoesNotExist()

        compose.mainClock.advanceTimeBy(140)
        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(500)

        compose.onNodeWithText("Add photo").assertIsDisplayed()
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertDoesNotExist()
    }

    @Test
    fun `once shown the sheet skeleton stays for at least 400 ms`() {
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        render {
            BottomSheet(onDismissRequest = {}, loading = loading) {
                BottomSheetRow("Add photo", onClick = {})
            }
        }
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertDoesNotExist()

        compose.mainClock.advanceTimeBy(140)
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(20)
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertExists()

        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(320)
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertExists()
        compose.onNodeWithText("Add photo").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag(BottomSheetSkeletonTag).assertDoesNotExist()
        compose.onNodeWithText("Add photo").assertIsDisplayed()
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
                    "No match.",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BottomSheetRow("Add it as a new site", onClick = { added++ }, icon = R.drawable.ic_plus)
            }
        }

        compose.onNodeWithText("No match.").assertIsDisplayed()
        compose.onNodeWithText("Add it as a new site").assertIsDisplayed().performClick()
        assertEquals(1, added)
    }

    @Test
    fun `a sheet row with a supporting line keeps 48 dp and clicks the whole row`() {
        var clicked = 0
        render {
            BottomSheet(onDismissRequest = {}) {
                BottomSheetRow(
                    text = "Sign out",
                    onClick = { clicked++ },
                    icon = R.drawable.ic_log_out,
                    subtitle = "2 changes not synced. You are asked first.",
                )
            }
        }

        compose.onNodeWithText("Sign out")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.onNodeWithText("2 changes not synced. You are asked first.").assertIsDisplayed()
        assertEquals(1, clicked)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a sheet row with a supporting line at large text stays at least 48 dp`() {
        render {
            BottomSheet(onDismissRequest = {}) {
                BottomSheetRow(
                    text = "Sign out",
                    onClick = {},
                    subtitle = "2 changes not synced. You are asked first.",
                )
            }
        }

        compose.onNodeWithText("Sign out").assertHeightIsAtLeast(48.dp)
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
