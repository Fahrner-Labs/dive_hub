package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Badge, avatar and avatar-menu target states (K6b, row 14 plus the F1 stack and F2 target): neutral, success and
 * danger badges with an icon; the 34 dp avatar, its 48 dp menu target in focus and pressed, and the 26 dp stack with
 * +N; light, dark and 320 dp at 200 % in German.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
@OptIn(ExperimentalLayoutApi::class)
class BadgeAvatarScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `badge and avatar states in light`() {
        val focused = MutableInteractionSource()
        val pressed = MutableInteractionSource()
        render(darkTheme = false) { BadgeAvatarSpecimen(focused, pressed) }
        emitStates(focused, pressed)
        compose.onNodeWithText("Failed").assertExists()
        capture("badge_avatar_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `badge and avatar states in dark`() {
        val focused = MutableInteractionSource()
        val pressed = MutableInteractionSource()
        render(darkTheme = true) { BadgeAvatarSpecimen(focused, pressed) }
        emitStates(focused, pressed)
        compose.onNodeWithText("Failed").assertExists()
        capture("badge_avatar_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h1080dp-xxhdpi")
    fun `badge and avatar at 320 dp and 200 percent in German`() {
        render(darkTheme = false, fontScale = 2f) { NarrowGermanSpecimen() }
        compose.onNodeWithText("Fehlgeschlagen").assertExists()
        capture("badge_avatar_narrow_2x_de_light.png")
    }

    @Test
    fun `no-name avatar states in light`() {
        val focused = MutableInteractionSource()
        val pressed = MutableInteractionSource()
        render(darkTheme = false) { NoNameAvatarSpecimen(focused, pressed) }
        emitStates(focused, pressed)
        compose.onNodeWithTag("badge_avatar_no_name").assertExists()
        compose.onNodeWithTag("badge_avatar_no_name").captureRoboImage("src/test/screenshots/badge_avatar_no_name_light.png")
    }

    private fun emitStates(focused: MutableInteractionSource, pressed: MutableInteractionSource) {
        compose.runOnIdle {
            focused.tryEmit(FocusInteraction.Focus())
            pressed.tryEmit(PressInteraction.Press(Offset.Zero))
        }
        compose.waitForIdle()
    }

    @Composable
    private fun BadgeAvatarSpecimen(focused: MutableInteractionSource, pressed: MutableInteractionSource) {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("badge_avatar"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Caption("Badges: neutral, success, danger")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Badge("New")
                Badge("Saved", tone = BadgeTone.Success)
                Badge("OK", icon = R.drawable.ic_check)
                Badge("Failed", tone = BadgeTone.Danger)
            }
            Spacer(Modifier.height(Spacing.s1))
            Caption("Avatar: 34 dp, account target with focus and pressed")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                Avatar("MT")
                AvatarButton("MT", "Account menu", onClick = {})
                AvatarButton("MT", "Account menu", onClick = {}, interactionSource = focused)
                AvatarButton("MT", "Account menu", onClick = {}, interactionSource = pressed)
            }
            Spacer(Modifier.height(Spacing.s1))
            Caption("Avatar stack: 26 dp, three then +N")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s4), verticalAlignment = Alignment.CenterVertically) {
                AvatarStack(listOf("MT", "JK", "AL"))
                AvatarStack(listOf("MT", "JK", "AL", "BS", "CD"))
            }
        }
    }

    @Composable
    private fun NoNameAvatarSpecimen(focused: MutableInteractionSource, pressed: MutableInteractionSource) {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("badge_avatar_no_name"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Caption("No name: user icon circle and account target")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                Avatar(initials = null)
                AvatarButton(initials = null, contentDescription = "Account menu", onClick = {})
                AvatarButton(initials = null, contentDescription = "Account menu", onClick = {}, interactionSource = focused)
                AvatarButton(initials = null, contentDescription = "Account menu", onClick = {}, interactionSource = pressed)
            }
        }
    }

    @Composable
    private fun NarrowGermanSpecimen() {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("badge_avatar"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Caption("Badges")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Badge("Neu")
                Badge("Gespeichert", tone = BadgeTone.Success)
                Badge("Fehlgeschlagen", tone = BadgeTone.Danger)
            }
            Spacer(Modifier.height(Spacing.s1))
            Caption("Avatar")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically) {
                Avatar("MT")
                AvatarButton("MT", "Kontomenü", onClick = {})
            }
            Spacer(Modifier.height(Spacing.s1))
            Caption("Avatar-Stapel")
            AvatarStack(listOf("BS", "AL", "JK", "MT", "CD"))
        }
    }

    @Composable
    private fun Caption(text: String) {
        Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    private fun render(darkTheme: Boolean, fontScale: Float? = null, content: @Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        content()
                    }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onNodeWithTag("badge_avatar").captureRoboImage("src/test/screenshots/$name")
    }
}
