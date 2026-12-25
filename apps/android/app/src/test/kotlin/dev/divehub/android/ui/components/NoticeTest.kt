package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.VerbatimTtsAnnotation
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The kit's four notice levels and their live-region rule (K7). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class NoticeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a notice already on the page has no live role`() {
        render {
            Notice(text = "This dive stayed inside all your limits.", level = NoticeLevel.Good)
        }

        compose.onNodeWithText("This dive stayed inside all your limits.")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `an information, good or warning notice that appears after an action is polite`() {
        render {
            Column {
                Notice(text = "Your dives sync when you are online.", level = NoticeLevel.Info, announce = true)
                Notice(text = "Within all limits.", level = NoticeLevel.Good, announce = true)
                Notice(text = "A limit is near.", level = NoticeLevel.Warning, announce = true)
            }
        }

        for (text in listOf(
            "Your dives sync when you are online.",
            "Within all limits.",
            "A limit is near.",
        )) {
            compose.onNodeWithText(text)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        }
    }

    @Test
    fun `a danger notice that appears after an action is an assertive alert`() {
        render {
            Notice(text = "42 m is deeper than your 40 m limit.", level = NoticeLevel.Danger, announce = true)
        }

        compose.onNodeWithText("42 m is deeper than your 40 m limit.")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
    }

    @Test
    fun `a loud warning or danger notice shows its title and body`() {
        render {
            Column {
                Notice(
                    text = "A limit is near.",
                    level = NoticeLevel.Warning,
                    title = "Limit near",
                    loud = true,
                )
                Notice(
                    text = "42 m is deeper than your 40 m limit.",
                    level = NoticeLevel.Danger,
                    title = "Limit exceeded",
                    loud = true,
                )
            }
        }

        compose.onNodeWithText("Limit near").assertIsDisplayed()
        compose.onNodeWithText("A limit is near.").assertIsDisplayed()
        compose.onNodeWithText("Limit exceeded").assertIsDisplayed()
        compose.onNodeWithText("42 m is deeper than your 40 m limit.").assertIsDisplayed()
    }

    @Test
    fun `a notice carries an optional title and action`() {
        var clicked = 0
        render {
            Notice(
                text = "The plan does not fit.",
                level = NoticeLevel.Warning,
                title = "Short on gas",
                action = { Button("View", onClick = { clicked += 1 }, variant = ButtonVariant.Quiet) },
            )
        }

        compose.onNodeWithText("Short on gas").assertIsDisplayed()
        compose.onNodeWithText("The plan does not fit.").assertIsDisplayed()
        compose.onNodeWithText("View").performClick()
        assertEquals(1, clicked)
    }

    @Test
    fun `a notice with ppO2 gives TalkBack a plain spoken form`() {
        render {
            Notice(text = "The plan is beyond the MOD of 39.6\u00A0m at the contingency ppO₂.", level = NoticeLevel.Danger)
        }

        val node = compose.onNodeWithText(
            "The plan is beyond the MOD of 39.6\u00A0m at the contingency ppO₂.",
        ).fetchSemanticsNode()
        val text = node.config[SemanticsProperties.Text].single()
        assertEquals("The plan is beyond the MOD of 39.6\u00A0m at the contingency ppO₂.", text.text)
        assertTrue(text.getTtsAnnotations(0, text.length).any { it.item == VerbatimTtsAnnotation("ppO2") })
    }

    private fun render(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) { content() }
        }
    }
}
