package dev.divehub.android.ui.navigation

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Radius
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The bottom bar's frames (FAH-317, FAH-756): destinations selected in light and dark, five-item layout, focus, narrow 2.0x, and scrolled content. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class BottomBarScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `home selected`() {
        render(AppTab.Home)
        capture("bottom_bar_home.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `home selected in dark`() {
        render(AppTab.Home, darkTheme = true)
        capture("bottom_bar_home_dark.png")
    }

    @Test
    fun `logbook selected`() {
        render(AppTab.Logbook)
        capture("bottom_bar_logbook.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `logbook selected in dark`() {
        render(AppTab.Logbook, darkTheme = true)
        capture("bottom_bar_logbook_dark.png")
    }

    @Test
    fun `plan selected`() {
        render(AppTab.Plan)
        capture("bottom_bar_plan.png")
    }

    @Test
    fun `places selected`() {
        render(AppTab.Places)
        capture("bottom_bar_places.png")
    }

    @Test
    fun `gear selected`() {
        render(AppTab.Gear)
        capture("bottom_bar_gear.png")
    }

    @Test
    fun `five destination layout frame only, icons follow icons_md`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxWidth().testTag("bar")) {
                    DiveHubBottomBar(
                        items = listOf(
                            BottomBarItem(R.drawable.ic_house, "Home", selected = false, onClick = {}),
                            BottomBarItem(R.drawable.ic_book, "Logbook", selected = true, onClick = {}),
                            BottomBarItem(R.drawable.ic_wrench, "Plan", selected = false, onClick = {}),
                            BottomBarItem(R.drawable.ic_map_pin, "Places", selected = false, onClick = {}),
                            BottomBarItem(R.drawable.ic_backpack, "Gear", selected = false, onClick = {}),
                        ),
                    )
                }
            }
        }
        capture("bottom_bar_five.png")
    }

    @Test
    fun `a focused destination shows the 2 dp ring`() {
        val focusSource = MutableInteractionSource()
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                Surface(Modifier.fillMaxWidth().testTag("bar")) {
                    DiveHubBottomBar(
                        items = listOf(
                            BottomBarItem(R.drawable.ic_book, "Logbook", selected = true, onClick = {}),
                            BottomBarItem(
                                R.drawable.ic_wrench,
                                "Plan",
                                selected = false,
                                onClick = {},
                                interactionSource = focusSource,
                            ),
                        ),
                    )
                }
            }
        }
        compose.runOnIdle { focusSource.tryEmit(FocusInteraction.Focus()) }
        compose.waitForIdle()
        capture("bottom_bar_focus.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the shipped five-item bar at 320 dp and 200 percent in German`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Surface(Modifier.fillMaxWidth().testTag("bar")) {
                        DiveHubBottomBar(selected = AppTab.Home, onSelect = {})
                    }
                }
            }
        }
        capture("bottom_bar_narrow_2x_de.png")
    }

    @Test
    fun `the Gear due count at 1_0x`() {
        render(AppTab.Home, dueCount = 3)
        capture("bottom_bar_due_count.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `the Gear due count on the selected item in dark`() {
        render(AppTab.Gear, darkTheme = true, dueCount = 3)
        capture("bottom_bar_due_count_dark.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `the Gear due count caps at 9 plus at 320 dp and 200 percent in German`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Surface(Modifier.fillMaxWidth().testTag("bar")) {
                        DiveHubBottomBar(selected = AppTab.Home, onSelect = {}, gearDueCount = 14)
                    }
                }
            }
        }
        capture("bottom_bar_due_count_narrow_2x_de.png")
    }

    @Test
    fun `scrolled content under the bar at 1_0x`() {
        renderScrolled(fontScale = 1f)
        compose.onRoot().captureRoboImage("src/test/screenshots/bottom_bar_scrolled_1x.png")
    }

    @Test
    fun `scrolled content under the bar at 2_0x`() {
        renderScrolled(fontScale = 2f)
        compose.onRoot().captureRoboImage("src/test/screenshots/bottom_bar_scrolled_2x.png")
    }

    private fun render(tab: AppTab, darkTheme: Boolean = false, dueCount: Int? = null) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxWidth().testTag("bar")) {
                    DiveHubBottomBar(selected = tab, onSelect = {}, gearDueCount = dueCount)
                }
            }
        }
    }

    private fun renderScrolled(fontScale: Float) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    Scaffold(
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = { DiveHubBottomBar(selected = AppTab.Logbook, onSelect = {}) },
                    ) { padding ->
                        Box(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().testTag("scrolled_content"),
                                state = rememberLazyListState(
                                    initialFirstVisibleItemIndex = 6,
                                    initialFirstVisibleItemScrollOffset = 120,
                                ),
                                contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = Spacing.s3),
                                verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                            ) {
                                items(DemoDives) { dive -> DemoDiveRow(dive) }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.onNodeWithTag("bar").captureRoboImage("src/test/screenshots/$name")
    }
}

private data class DemoDive(val number: Int, val site: String, val depth: String, val duration: String)

private val DemoDives = (42 downTo 13).map { number ->
    DemoDive(
        number = number,
        site = listOf("Rederijk", "Blue Hole", "Wreck of the Thistlegorm", "Coral Garden")[number % 4],
        depth = "%.1f m".format(12.4 + (number % 23)),
        duration = "${31 + (number % 29)} min",
    )
}

@androidx.compose.runtime.Composable
private fun DemoDiveRow(dive: DemoDive) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(Radius.tile),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(Spacing.s4), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Dive ${dive.number}",
                    style = DiveHubText.bodyStrong,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    dive.site,
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    dive.depth,
                    style = DiveHubText.bodyStrong,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    dive.duration,
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
