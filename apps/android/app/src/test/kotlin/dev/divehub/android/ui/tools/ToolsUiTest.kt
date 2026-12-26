package dev.divehub.android.ui.tools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The shared Tools blocks: the store-error notice and its Try again button. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ToolsUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the try again target reaches into the gutter so its outline starts and ends on the notice edges`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                    StoreErrorBlock(onRetry = {})
                }
            }
        }

        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val retry = compose.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals((root.left + 14.dp).value - 4f, retry.left.value, 0.5f)
        assertEquals((root.right - 14.dp).value + 4f, retry.right.value, 0.5f)
    }
}
