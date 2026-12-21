package dev.divehub.android.ui

import android.provider.Settings
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.components.Radius
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The top bar's kit states (K4, FAH-755): default, dark, focus, pressed, loading title, stacked 2.0x German and scrolled content. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class TopBarScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `top bar default`() {
        renderBar { DefaultBar() }
        captureBar("top_bar_default.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `top bar default in dark`() {
        renderBar(darkTheme = true) { DefaultBar() }
        captureBar("top_bar_default_dark.png")
    }

    @Test
    fun `a focused menu action shows the 2 dp ring`() {
        val source = MutableInteractionSource()
        renderBar {
            DiveHubTopBar(title = "Dive 1 of 3", onBack = {}, onMenu = {}, menuInteractionSource = source)
        }
        compose.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        captureBar("top_bar_focus.png")
    }

    @Test
    fun `a pressed action shows the ripple`() {
        renderBar { DefaultBar() }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Back").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(120)
        captureBar("top_bar_pressed.png")
    }

    @Test
    fun `the loading title shows the skeleton after 150 ms`() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        val previous = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            renderBar {
                DiveHubTopBar(title = "Dive 1 of 3", onBack = {}, onMenu = {}, loading = true)
            }
            compose.mainClock.advanceTimeBy(200)
            captureBar("top_bar_loading.png")
        } finally {
            Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, previous)
        }
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the title stacks at 320 dp and 200 percent in German`() {
        renderBar(fontScale = 2f) {
            DiveHubTopBar(
                title = "Tauchgang 42",
                onBack = {},
                onMenu = {},
                stackedTitle = true,
            )
        }
        captureBar("top_bar_narrow_2x_de.png")
    }

    @Test
    fun `scrolled content under the top bar`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        DiveHubTopBar(
                            title = "Dive 42",
                            onBack = {},
                            onMenu = {},
                            titleModifier = Modifier.semantics { heading() },
                        )
                    },
                ) { padding ->
                    Surface(
                        modifier = Modifier.padding(padding).fillMaxSize(),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("scrolled_content"),
                            state = rememberLazyListState(
                                initialFirstVisibleItemIndex = 6,
                                initialFirstVisibleItemScrollOffset = 90,
                            ),
                            contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = Spacing.s3),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                        ) {
                            items(DemoFacts) { fact -> DemoFactRow(fact) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/top_bar_scrolled.png")
    }

    @Composable
    private fun DefaultBar() {
        DiveHubTopBar(
            title = "Dive 1 of 3",
            onBack = {},
            onMenu = {},
        )
    }

    private fun renderBar(
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                ) {
                    Surface(
                        Modifier.fillMaxWidth().testTag("bar"),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box { content() }
                    }
                }
            }
        }
    }

    private fun captureBar(name: String) {
        compose.onNodeWithTag("bar").captureRoboImage("src/test/screenshots/$name")
    }
}

private data class DemoFact(val label: String, val value: String)

private val DemoFacts = listOf(
    "Dive number" to "42",
    "Start" to "Thu 2 Apr 2026, 11:00 (UTC+2)",
    "Duration" to "48 min",
    "Max depth" to "32.4 m",
    "Average depth" to "18.6 m",
    "Water temperature" to "27 °C",
    "Surface interval" to "2 h 05 min",
    "Site" to "Blue Hole",
    "Gas" to "EAN32",
    "Cylinder" to "12 L, 232 bar",
    "Weighting" to "11 kg",
    "Suit" to "5 mm wetsuit",
    "Visibility" to "25 m",
    "Notes" to "Two barracuda on the wreck.",
).map { (label, value) -> DemoFact(label, value) }

@Composable
private fun DemoFactRow(fact: DemoFact) {
    Surface(
        shape = RoundedCornerShape(Radius.tile),
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.s3)) {
            Text(
                fact.label,
                style = DiveHubText.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                fact.value,
                style = DiveHubText.body,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
