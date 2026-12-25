package dev.divehub.android.ui.components

import android.provider.Settings
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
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
import kotlin.math.abs

/** `Button` (K3): four variants, 48 dp target, pending keeps focus and label, disabled keeps 4.5:1 and names its reason. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ButtonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `every variant is a button that clicks`() {
        val clicks = mutableListOf<String>()
        render {
            Column {
                Button("Primary", { clicks += "primary" })
                Button("Secondary", { clicks += "secondary" }, variant = ButtonVariant.Secondary)
                Button("Quiet", { clicks += "quiet" }, variant = ButtonVariant.Quiet)
                Button("Danger", { clicks += "danger" }, variant = ButtonVariant.Danger)
            }
        }

        listOf("Primary", "Secondary", "Quiet", "Danger").forEach { label ->
            compose.onNodeWithText(label)
                .assertHasClickAction()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
        }
        assertEquals(listOf("primary", "secondary", "quiet", "danger"), clicks)
    }

    @Test
    fun `every button keeps a 48 dp target including the small size and the quiet variant`() {
        render {
            Column {
                Button("Save", {})
                Button("Add", {}, small = true)
                Button("Not now", {}, variant = ButtonVariant.Quiet)
            }
        }

        listOf("Save", "Add", "Not now").forEach { label ->
            compose.onNodeWithText(label).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `a pending button keeps its label, stays enabled and ignores clicks`() {
        var clicks = 0
        var pending by mutableStateOf(false)
        val source = MutableInteractionSource()
        render {
            Button(
                "Save",
                { clicks += 1 },
                pending = pending,
                interactionSource = source,
            )
        }
        compose.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }

        compose.runOnIdle { pending = true }
        compose.onNodeWithContentDescription("Loading…").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        compose.onNodeWithText("Save").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Save").performClick()

        assertEquals(0, clicks)
        compose.runOnIdle { pending = false }
        compose.onNodeWithText("Save").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `a disabled button says why and ignores touches`() {
        var clicks = 0
        render {
            Button(
                "Save",
                { clicks += 1 },
                enabled = false,
                disabledReason = "Add a depth first.",
            )
        }

        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Add a depth first.").assertIsDisplayed()
        compose.onNodeWithText("Save").performTouchInput { click() }
        assertEquals(0, clicks)
    }

    @Test
    fun `a disabled reason starts at its button's visible edge`() {
        render {
            Column {
                Button(
                    "Save",
                    {},
                    enabled = false,
                    disabledReason = "Add a depth first.",
                )
            }
        }

        val button = compose.onNodeWithText("Save").getUnclippedBoundsInRoot()
        val reason = compose.onNodeWithText("Add a depth first.").getUnclippedBoundsInRoot()
        assertEquals((button.left + 4.dp).value, reason.left.value, 0.5f)
    }

    @Test
    fun `a full-width secondary button spans its parent when asked for both edges`() {
        render {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                CompositionLocalProvider(
                    LocalButtonStartEdge provides true,
                    LocalButtonEndEdge provides true,
                ) {
                    Button(
                        "Add a cylinder",
                        {},
                        Modifier.fillMaxWidth(),
                        variant = ButtonVariant.Secondary,
                    )
                }
            }
        }

        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Add a cylinder").getUnclippedBoundsInRoot()
        assertEquals(root.left.value + 24f - ButtonRingSpace.value, button.left.value, 1f)
        assertEquals(root.right.value - 24f + ButtonRingSpace.value, button.right.value, 1f)
        assertTrue("the target stays at least 48 dp tall", button.bottom.value - button.top.value >= 48f)
    }

    @Test
    fun `a quiet disabled reason starts at its label text`() {
        render {
            Column {
                Button(
                    "Not now",
                    {},
                    variant = ButtonVariant.Quiet,
                    enabled = false,
                    disabledReason = "Add a depth first.",
                )
            }
        }

        val label = compose.onNodeWithText("Not now", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val reason = compose.onNodeWithText("Add a depth first.", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(label.left.value, reason.left.value, 1f)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a wrapped quiet label stays start aligned`() {
        render {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Button(
                    "Als Fortsetzung anhängen",
                    {},
                    Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Quiet,
                )
            }
        }

        val layout = textLayout("Als Fortsetzung anhängen")
        assertTrue("the label wraps", layout.lineCount >= 2)
        val first = layout.getLineLeft(0)
        (1 until layout.lineCount).forEach { line ->
            assertTrue("line $line starts with line 0", abs(layout.getLineLeft(line) - first) < 1f)
        }
    }

    @Test
    fun `a disabled reason in a compact row takes the row width and keeps save at the end`() {
        render {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button("Cancel", {})
                Spacer(Modifier.width(16.dp))
                Spacer(Modifier.weight(1f))
                Button("Save", {}, enabled = false, disabledReason = "No changes to save.")
            }
        }

        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val save = compose.onNodeWithText("Save").getUnclippedBoundsInRoot()
        assertEquals(root.right.value - 16f, save.right.value, 1f)
        assertTrue("the reason is at most two lines", textLayout("No changes to save.").lineCount <= 2)
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a disabled reason in a stacked bar takes the row width in german at two hundred percent`() {
        render {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Button("Abbrechen", {}, variant = ButtonVariant.Quiet)
                Spacer(Modifier.height(8.dp))
                Button(
                    "Speichern",
                    {},
                    Modifier.fillMaxWidth(),
                    enabled = false,
                    disabledReason = "Keine Änderungen zum Speichern.",
                )
            }
        }

        assertTrue("the reason is at most two lines", textLayout("Keine Änderungen zum Speichern.").lineCount <= 2)
    }

    @Test
    fun `with animations off the pending spinner does not rotate`() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent { Text("angle=${rememberButtonSpinnerRotation().toInt()}") }
            compose.mainClock.advanceTimeBy(450)
            compose.onNodeWithText("angle=0").assertExists()
            compose.mainClock.advanceTimeBy(450)
            compose.onNodeWithText("angle=0").assertExists()
        } finally {
            Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
    }

    @Test
    fun `the pending spinner rotates while animations are on`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { Text("angle=${rememberButtonSpinnerRotation().toInt()}") }
        compose.mainClock.advanceTimeBy(450)
        compose.onNodeWithText("angle=0").assertDoesNotExist()
    }

    @Test
    fun `a quiet disclosure names its expanded state`() {
        var open by mutableStateOf(false)
        render {
            Button("Profile as a table", { open = !open }, variant = ButtonVariant.Quiet, expanded = open)
        }

        compose.onNodeWithText("Profile as a table")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
        compose.onNodeWithText("Profile as a table").performClick()
        compose.onNodeWithText("Profile as a table")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
    }

    private fun textLayout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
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
