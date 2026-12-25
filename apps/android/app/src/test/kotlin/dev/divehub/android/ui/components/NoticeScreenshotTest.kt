package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The four notice levels in both schemes, and the loud fill (K7, kit row 10). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class NoticeScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `four notice levels and the loud fill in light`() {
        render(darkTheme = false)

        compose.onNodeWithText("Info").assertIsDisplayed()
        compose.onAllNodesWithText("Limit exceeded").onFirst().assertIsDisplayed()
        capture("notices_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `four notice levels and the loud fill in dark`() {
        render(darkTheme = true)

        compose.onNodeWithText("Info").assertIsDisplayed()
        compose.onAllNodesWithText("Limit exceeded").onFirst().assertIsDisplayed()
        capture("notices_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h1080dp-xxhdpi", fontScale = 2f)
    fun `notices wrap at 320 dp and 200 percent`() {
        render(darkTheme = false, narrow = true)

        val info = compose.onNodeWithText("Deine Tauchgänge werden synchronisiert", substring = true, useUnmergedTree = true)
        info.assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        info.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) }
        assertTrue("the info notice wraps: $lines", layout.lineCount > 1)
        assertTrue(
            "no line may start with a comma: $lines",
            lines.drop(1).none { it.trimStart().startsWith(",") },
        )
        compose.onNodeWithText("Dieser Tauchgang blieb in allen deinen Limits.").assertIsDisplayed()
        compose.onNodeWithText("82\u00A0% deines Tiefenlimits von 40\u00A0m.").assertIsDisplayed()
        val dangerBody = compose.onNodeWithText("42\u00A0m ist tiefer als dein Limit von 40\u00A0m.")
        dangerBody.assertIsDisplayed()
        val specimen = compose.onNodeWithTag("notices").getBoundsInRoot()
        assertTrue(
            "the danger body is inside the specimen: ${dangerBody.getBoundsInRoot()} $specimen",
            dangerBody.getBoundsInRoot().bottom <= specimen.bottom,
        )
        capture("notices_narrow_2x_light.png")
    }

    private fun render(darkTheme: Boolean, narrow: Boolean = false) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (narrow) NarrowNotices() else AllLevels()
                }
            }
        }
    }

    @Composable
    private fun AllLevels() {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("notices"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Notice(
                text = "Your dives sync when you are online.",
                level = NoticeLevel.Info,
                title = "Info",
            )
            Notice(
                text = "This dive stayed inside all your limits.",
                level = NoticeLevel.Good,
                title = "Within limits",
            )
            Notice(
                text = "82\u00A0% of your 40\u00A0m depth limit.",
                level = NoticeLevel.Warning,
                title = "Limit near",
            )
            Notice(
                text = "42\u00A0m is deeper than your 40\u00A0m limit.",
                level = NoticeLevel.Danger,
                title = "Limit exceeded",
            )
            Notice(
                text = "82\u00A0% of your 40\u00A0m depth limit.",
                level = NoticeLevel.Warning,
                title = "Limit near",
                loud = true,
            )
            Notice(
                text = "42\u00A0m is deeper than your 40\u00A0m limit.",
                level = NoticeLevel.Danger,
                title = "Limit exceeded",
                loud = true,
            )
        }
    }

    @Composable
    private fun NarrowNotices() {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s4).testTag("notices"),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Notice(
                text = "Deine Tauchgänge werden synchronisiert, sobald du online bist.",
                level = NoticeLevel.Info,
                title = "Info",
            )
            Notice(
                text = "Dieser Tauchgang blieb in allen deinen Limits.",
                level = NoticeLevel.Good,
                title = "Innerhalb der Limits",
            )
            Notice(
                text = "82\u00A0% deines Tiefenlimits von 40\u00A0m.",
                level = NoticeLevel.Warning,
                title = "Limit nah",
            )
            Notice(
                text = "42\u00A0m ist tiefer als dein Limit von 40\u00A0m.",
                level = NoticeLevel.Danger,
                title = "Limit überschritten",
                loud = true,
            )
        }
    }

    private fun capture(name: String) {
        compose.onNodeWithTag("notices").captureRoboImage("src/test/screenshots/$name")
    }
}
