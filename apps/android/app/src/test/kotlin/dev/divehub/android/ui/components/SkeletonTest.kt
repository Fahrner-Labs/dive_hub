package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The kit's skeleton timing and semantics (K6c, Q6): 150 ms delay, 400 ms minimum display, hidden label and busy state. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class SkeletonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the skeleton waits 150 ms before its bars appear`() {
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        render { loading }

        compose.onNodeWithContentDescription("Loading…").assertExists()
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.onNodeWithText("Loaded").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(149)
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(2)
        compose.onNodeWithTag("skeleton_bars").assertExists()
        compose.onNodeWithText("Loaded").assertDoesNotExist()
    }

    @Test
    fun `a load that finishes within 150 ms never shows the skeleton`() {
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        render { loading }
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(100)
        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(60)
        compose.onNodeWithText("Loaded").assertIsDisplayed()
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.onNodeWithText("Loaded").assertIsDisplayed()
    }

    @Test
    fun `once shown the skeleton stays for at least 400 ms`() {
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        render { loading }
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(149)
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(2)
        compose.onNodeWithTag("skeleton_bars").assertExists()

        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(350)
        compose.onNodeWithTag("skeleton_bars").assertExists()
        compose.onNodeWithText("Loaded").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(60)
        compose.onNodeWithText("Loaded").assertExists()
        compose.onNodeWithTag("skeleton_bars").assertExists()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.onNodeWithText("Loaded").assertIsDisplayed()
    }

    @Test
    fun `after the minimum has passed the content reveals and the skeleton clears`() {
        var loading by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        render { loading }
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(149)
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(2)
        compose.onNodeWithTag("skeleton_bars").assertExists()
        compose.mainClock.advanceTimeBy(500)
        loading = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(40)

        compose.onNodeWithText("Loaded").assertExists()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        compose.onNodeWithText("Loaded").assertIsDisplayed()
    }

    @Test
    fun `the skeleton exposes a hidden Loading label and a busy state`() {
        compose.mainClock.autoAdvance = false
        render { true }

        compose.onNodeWithContentDescription("Loading…")
            .assertExists()
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
        compose.onNodeWithText("Loading…").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(151)
        compose.onNodeWithContentDescription("Loading…")
            .assertExists()
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
        compose.onNodeWithText("Loading…").assertDoesNotExist()
    }

    private fun render(loading: () -> Boolean) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Skeleton(
                        loading = loading(),
                        skeleton = {
                            Column(Modifier.testTag("skeleton_bars")) {
                                SkeletonBar(Modifier.fillMaxWidth(0.8f))
                                SkeletonBar(Modifier.fillMaxWidth(0.55f))
                            }
                        },
                        content = { Text("Loaded") },
                    )
                }
            }
        }
    }
}
