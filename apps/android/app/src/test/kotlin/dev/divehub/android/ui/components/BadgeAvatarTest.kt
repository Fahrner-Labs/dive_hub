package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.testTag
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

/** `Badge`, `Avatar`, `AvatarStack` and `AvatarButton` (K6b, row 14 plus the approved F1/F2 additions). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class BadgeAvatarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a badge shows its short state and optional icon`() {
        render {
            Column {
                Badge("New")
                Badge("Saved", tone = BadgeTone.Success, icon = R.drawable.ic_check)
                Badge("Failed", tone = BadgeTone.Danger)
            }
        }

        compose.onNodeWithText("New").assertIsDisplayed()
        compose.onNodeWithText("Saved").assertIsDisplayed()
        compose.onNodeWithText("Failed").assertIsDisplayed()
    }

    @Test
    fun `an avatar is a 34 dp decorative circle`() {
        render {
            Box(Modifier.testTag("avatar")) { Avatar("MT") }
        }

        val bounds = compose.onNodeWithTag("avatar").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(34f, (bounds.right - bounds.left).value, 0.5f)
        assertEquals(34f, (bounds.bottom - bounds.top).value, 0.5f)
    }

    @Test
    fun `an avatar stack overlaps 26 dp circles and adds the plus count after three`() {
        render {
            Column {
                Box(Modifier.testTag("three")) { AvatarStack(listOf("MT", "JK", "AL")) }
                Box(Modifier.testTag("five")) { AvatarStack(listOf("MT", "JK", "AL", "BS", "CD")) }
            }
        }

        val three = compose.onNodeWithTag("three").getUnclippedBoundsInRoot()
        val five = compose.onNodeWithTag("five").getUnclippedBoundsInRoot()
        assertEquals(26f, (three.bottom - three.top).value, 0.5f)
        assertEquals(26f, (five.bottom - five.top).value, 0.5f)
        assertEquals(72f, (three.right - three.left).value, 0.5f)
        assertTrue("five people add a +N circle: ${five.right - five.left}", (five.right - five.left).value > (three.right - three.left).value)
    }

    @Test
    fun `an avatar button is a 48 dp target with a name and click`() {
        var clicks = 0
        render {
            AvatarButton(
                initials = "MT",
                contentDescription = "Account menu",
                onClick = { clicks += 1 },
            )
        }

        compose.onNodeWithContentDescription("Account menu")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a no-name avatar button is a 48 dp target with the user icon and click`() {
        var clicks = 0
        render {
            Column {
                Box(Modifier.testTag("no_name_avatar")) { Avatar(initials = null) }
                AvatarButton(
                    initials = null,
                    contentDescription = "Account menu",
                    onClick = { clicks += 1 },
                )
            }
        }

        val avatar = compose.onNodeWithTag("no_name_avatar").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(34f, (avatar.right - avatar.left).value, 0.5f)
        assertEquals(34f, (avatar.bottom - avatar.top).value, 0.5f)
        compose.onNodeWithContentDescription("Account menu")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, clicks)
    }

    private fun render(content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }
}
