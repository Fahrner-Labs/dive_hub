package dev.divehub.android.ui.components

import android.provider.Settings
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
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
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
    fun `the waiting skeleton reserves the bars' layout`() {
        compose.mainClock.autoAdvance = false
        render { true }

        val waiting = compose.onNodeWithContentDescription("Loading…").getBoundsInRoot()
        val waitingWidth = waiting.right - waiting.left
        val waitingHeight = waiting.bottom - waiting.top
        assertTrue(waitingHeight.value > 0f)
        compose.mainClock.advanceTimeBy(151)
        val shown = compose.onNodeWithContentDescription("Loading…").getBoundsInRoot()
        assertEquals(waitingWidth.value, (shown.right - shown.left).value, 0.5f)
        assertEquals(waitingHeight.value, (shown.bottom - shown.top).value, 0.5f)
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
    fun `reduced motion keeps the bars still and clears them without a fade`() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            var loading by mutableStateOf(true)
            compose.mainClock.autoAdvance = false
            render { loading }

            compose.mainClock.advanceTimeBy(149)
            compose.mainClock.advanceTimeBy(2)
            compose.onNodeWithTag("skeleton_bars").assertExists()
            compose.mainClock.advanceTimeBy(450)
            loading = false
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(40)
            compose.onNodeWithText("Loaded").assertIsDisplayed()
            compose.onNodeWithTag("skeleton_bars").assertDoesNotExist()
        } finally {
            Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
    }

    @Test
    fun `reduced motion keeps the skeleton bars at full alpha`() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                Text("alpha=${rememberSkeletonAlpha("test")}")
            }
            compose.mainClock.advanceTimeBy(900)
            compose.onNodeWithText("alpha=1.0").assertExists()
        } finally {
            Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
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
