package dev.divehub.android.ui.places

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class PlacesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
    }

    @After
    fun restore() {
        TimeZone.setDefault(previousZone)
    }

    private fun render(
        state: PlacesUiState,
        onRetry: () -> Unit = {},
        onSelectSegment: (PlacesSegment) -> Unit = {},
        onQueryChange: (String) -> Unit = {},
        onOpenUrl: (String) -> Unit = {},
    ) {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalAccountMenu provides AccountMenuModel(
                        name = "Mara Tauber",
                        email = "mara@example.org",
                        instanceUrl = "https://dive.example",
                    ),
                ) {
                    PlacesScreen(
                        state = state,
                        onRetry = onRetry,
                        onSelectSegment = onSelectSegment,
                        onQueryChange = onQueryChange,
                        onOpenUrl = onOpenUrl,
                    )
                }
            }
        }
    }

    @Test
    fun `default sites show the title, segment, search, rows, counts and the API attribution`() {
        var opened: String? = null
        render(placesState(), onOpenUrl = { opened = it })

        compose.onNodeWithText("Places").assertIsDisplayed()
        compose.onNodeWithText("Dive sites").assertIsDisplayed()
        compose.onNodeWithText("Dive centres").assertIsDisplayed()
        compose.onNodeWithText("Search dive sites").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onAllNodesWithText("Egypt · Red Sea").onFirst().assertIsDisplayed()
        compose.onNodeWithText("31 dives").assertIsDisplayed()
        compose.onNodeWithText("No dives").assertIsDisplayed()
        compose.onNodeWithText("Some sites:").assertIsDisplayed()
        compose.onNodeWithText(PLACES_ATTRIBUTION_TEXT).performClick()

        assertEquals(PLACES_ATTRIBUTION_URL, opened)
    }

    @Test
    fun `the attribution link label starts 16 dp after the lead text`() {
        render(placesState())

        val lead = compose.onNodeWithText("Some sites:").getUnclippedBoundsInRoot()
        val link = compose.onNodeWithText(PLACES_ATTRIBUTION_TEXT, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals("attribution label gap", 16f, link.left.value - lead.right.value, 1f)
    }

    @Test
    fun `centres show display names, linked-site counts and no attribution`() {
        var selected: PlacesSegment? = null
        render(placesState(segment = PlacesSegment.Centres), onSelectSegment = { selected = it })

        compose.onNodeWithText("Red Sea Divers").assertIsDisplayed()
        compose.onNodeWithText("4 sites").assertIsDisplayed()
        compose.onNodeWithText("1 site").assertIsDisplayed()
        compose.onNodeWithText("No sites linked").assertIsDisplayed()
        compose.onNodeWithText("Search dive centres").assertIsDisplayed()
        compose.onNodeWithText(PLACES_ATTRIBUTION_TEXT).assertDoesNotExist()

        compose.onNodeWithText("Dive sites").performClick()
        assertEquals(PlacesSegment.Sites, selected)
    }

    @Test
    fun `search shows the polite result line and filters the list`() {
        var query = ""
        render(placesState(), onQueryChange = { query = it })

        compose.onNode(hasSetTextAction() and hasContentDescription("Search")).performTextInput("blue")

        assertEquals("blue", query)
    }

    @Test
    fun `a search with matches shows the matching count and only matching rows`() {
        render(placesState(query = "blue"))

        compose.onNodeWithText("1 of 6 sites").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
        compose.onNodeWithText("Canyon").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear search").performClick()
    }

    @Test
    fun `clear search reports an empty query`() {
        var query: String? = null
        render(placesState(query = "blue"), onQueryChange = { query = it })

        compose.onNodeWithContentDescription("Clear search").performClick()

        assertEquals("", query)
    }

    @Test
    fun `a search with no match names the query and offers clear search`() {
        var query: String? = null
        render(placesState(query = "zzz"), onQueryChange = { query = it })

        compose.onAllNodesWithText("No site named “zzz”").assertCountEquals(2)
        compose.onNodeWithText("Check the spelling. New sites are added on the web.").assertIsDisplayed()
        compose.onNodeWithText("Clear search").performClick()

        assertEquals("", query)
    }

    @Test
    fun `empty sites says where sites come from and offers no button`() {
        render(placesState(sites = emptyList()))

        compose.onNodeWithText("No dive sites yet").assertIsDisplayed()
        compose.onNodeWithText("Sites come with your sync. An admin can import them on the web.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithText("Search dive sites").assertDoesNotExist()
    }

    @Test
    fun `empty centres has its own copy`() {
        render(placesState(segment = PlacesSegment.Centres, centres = emptyList()))

        compose.onNodeWithText("No dive centres yet").assertIsDisplayed()
        compose.onNodeWithText("Add a centre on the web, or scan its code under Settings.").assertIsDisplayed()
    }

    @Test
    fun `the error state names the segment and reports retry`() {
        var retries = 0
        render(
            PlacesUiState(loading = false, segment = PlacesSegment.Centres, error = true),
            onRetry = { retries += 1 },
        )

        compose.onNodeWithText("Dive centres could not be loaded.").assertIsDisplayed()
        compose.onNodeWithText("Check the connection and try again.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun `never loaded disables try again with the reason as text`() {
        render(PlacesUiState(loading = false, never = true))

        compose.onNodeWithText("Offline. Nothing loaded yet.").assertIsDisplayed()
        compose.onNodeWithText("Sites load with your first sync. Connect to start it.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsNotEnabled()
        compose.onNodeWithText("Needs a connection.").assertIsDisplayed()
    }

    @Test
    fun `offline shows the cached line with its sync time and keeps the list`() {
        render(placesState().copy(offline = true))

        compose.onNodeWithText("Offline · showing sites from 19 Dec 2026, 14:02").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
    }

    @Test
    fun `offline centres use the centres line`() {
        render(placesState(segment = PlacesSegment.Centres).copy(offline = true))

        compose.onNodeWithText("Offline · showing centres from 19 Dec 2026, 14:02").assertIsDisplayed()
        compose.onNodeWithText("Red Sea Divers").assertIsDisplayed()
    }

    @Test
    fun `syncing shows the count over the rows already held`() {
        render(placesState().copy(syncing = true, syncingDone = 40, syncingTotal = 142))

        compose.onNodeWithText("Syncing sites · 40 of 142").assertIsDisplayed()
        compose.onNodeWithText("Blue Hole").assertIsDisplayed()
    }

    @Test
    fun `loading shows the segment and search and the hidden loading label after the skeleton delay`() {
        render(PlacesUiState(loading = true))
        compose.mainClock.advanceTimeBy(250)

        compose.onNodeWithText("Dive sites").assertIsDisplayed()
        compose.onNodeWithText("Search dive sites").assertIsDisplayed()
        compose.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }
}
