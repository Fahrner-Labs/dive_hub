package dev.divehub.android.ui.places

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.shared.places.PlaceCentre
import dev.divehub.shared.store.SitePlace
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.android.ui.assertAllBoundsKept
import dev.divehub.android.ui.assertBoundsKept
import dev.divehub.android.ui.components.SettingsRowLeadIconTag
import dev.divehub.android.ui.components.SettingsRowSkeletonIconTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FAH-991: on Places the segment never moves, and a skeleton row stands exactly where its loaded row lands. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class PlacesLayoutShiftTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(PlacesUiState())

    private fun render(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale),
                    LocalAccountMenu provides AccountMenuModel("Mara Tauber", "mara@example.org", "https://dive.example"),
                ) {
                    PlacesScreen(state, onRetry = {}, onSelectSegment = {}, onQueryChange = {}, onOpenUrl = {})
                }
            }
        }
    }

    private fun segment(option: String) = { compose.onNodeWithText(option) }

    private fun assertSegmentAcrossStates() {
        val sites = segment("Dive sites")
        val centres = segment("Dive centres")
        state = PlacesUiState(loading = true)
        compose.mainClock.advanceTimeBy(250)
        compose.assertBoundsKept("sites option, loading to loaded", sites) { state = placesState() }
        compose.assertBoundsKept("sites option, Sites to Centres", sites) { state = placesState(PlacesSegment.Centres) }
        compose.assertBoundsKept("centres option, Centres to Sites", centres) { state = placesState() }
        compose.assertBoundsKept("sites option, loaded to syncing", sites) {
            state = placesState().copy(syncing = true, syncingDone = 1, syncingTotal = 4)
        }
    }

    // Short names: a long name that wraps at 2x makes its row taller by content, which no skeleton can know.
    private val shortCentres = listOf(
        PlaceCentre("c1", "Reef Divers", SitePlace("EG", "Red Sea"), 4),
        PlaceCentre("c2", "Blue Dive", SitePlace("EG", "Red Sea"), 2),
        PlaceCentre("c3", "Coral Co", SitePlace("EG", "Red Sea"), 1),
    )

    private fun assertSkeletonRows(loaded: PlacesUiState, rows: Int) {
        state = PlacesUiState(loading = true, segment = loaded.segment)
        compose.mainClock.advanceTimeBy(250)
        // Each loaded row's icon lands where the skeleton row's icon was: same row height, same alignment.
        compose.assertAllBoundsKept(
            "row icon",
            rows,
            { compose.onAllNodesWithTag(SettingsRowSkeletonIconTag, useUnmergedTree = true) },
            { compose.onAllNodesWithTag(SettingsRowLeadIconTag, useUnmergedTree = true) },
        ) {
            state = loaded
            compose.mainClock.advanceTimeBy(1000)
        }
    }

    @Test
    fun `the segment keeps its bounds across states at 1x`() {
        render(1f)
        assertSegmentAcrossStates()
    }

    @Test
    fun `the segment keeps its bounds across states at 2x`() {
        render(2f)
        assertSegmentAcrossStates()
    }

    @Test
    fun `site skeleton rows match the loaded site rows at 1x`() {
        render(1f)
        assertSkeletonRows(placesState(), rows = 3)
    }

    @Test
    fun `site skeleton rows match the loaded site rows at 2x`() {
        render(2f)
        assertSkeletonRows(placesState(), rows = 3)
    }

    @Test
    fun `centre skeleton rows match the loaded centre rows at 1x`() {
        render(1f)
        assertSkeletonRows(placesState(PlacesSegment.Centres, centres = shortCentres), rows = 3)
    }

    @Test
    fun `centre skeleton rows match the loaded centre rows at 2x`() {
        render(2f)
        assertSkeletonRows(placesState(PlacesSegment.Centres, centres = shortCentres), rows = 3)
    }
}
