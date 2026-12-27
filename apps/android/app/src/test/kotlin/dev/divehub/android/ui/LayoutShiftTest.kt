package dev.divehub.android.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FAH-991: the layout-shift helpers pass for a control that stays put and fail for one that moves or resizes. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class LayoutShiftTest {
    @get:Rule
    val compose = createComposeRule()

    private var above by mutableStateOf(20)

    @Test
    fun `a control that keeps its bounds passes`() {
        host(pushed = false)
        compose.assertBoundsKept("control", { compose.onNodeWithTag("control") }) { above = 80 }
    }

    @Test
    fun `a control pushed down by content above it fails`() {
        host(pushed = true)
        val failure = assertThrows(AssertionError::class.java) {
            compose.assertBoundsKept("control", { compose.onNodeWithTag("control") }) { above = 80 }
        }
        assertEquals(true, failure.message!!.contains("control"))
    }

    @Test
    fun `a skeleton row with the loaded row's height and icon position passes`() {
        host(pushed = false, skeletonHeight = 56)
        assertRowsMatch()
    }

    @Test
    fun `a skeleton row shorter than the loaded row fails`() {
        host(pushed = false, skeletonHeight = 40)
        assertThrows(AssertionError::class.java) { assertRowsMatch() }
    }

    /** With [pushed] the control sits below a spacer of `above` dp; otherwise it is pinned to the top. */
    private fun host(pushed: Boolean, skeletonHeight: Int = 56) {
        compose.setContent {
            Column {
                if (pushed) Box(Modifier.height(above.dp))
                Box(Modifier.size(100.dp, 40.dp).testTag("control"))
                Row("loaded", 56)
                Row("skeleton", skeletonHeight)
            }
        }
    }

    @Composable
    private fun Row(tag: String, height: Int) {
        Box(Modifier.size(100.dp, height.dp).testTag(tag)) {
            Box(Modifier.padding(8.dp).size(24.dp).testTag("$tag-icon"))
        }
    }

    private fun assertRowsMatch() = compose.assertSkeletonRowMatches(
        skeletonRow = { compose.onNodeWithTag("skeleton") },
        skeletonIcon = { compose.onNodeWithTag("skeleton-icon") },
        loadedRow = { compose.onNodeWithTag("loaded") },
        loadedIcon = { compose.onNodeWithTag("loaded-icon") },
    )
}
