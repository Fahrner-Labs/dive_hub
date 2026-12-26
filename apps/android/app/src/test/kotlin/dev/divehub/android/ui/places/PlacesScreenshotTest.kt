package dev.divehub.android.ui.places

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.shared.places.PlaceSite
import dev.divehub.shared.store.SitePlace
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class PlacesScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private var previousZone: TimeZone = TimeZone.getDefault()

    @Before
    fun pinZone() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
    }

    @After
    fun restore() {
        TimeZone.setDefault(previousZone)
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }

    @Test
    fun `default sites light`() {
        render(placesState())
        capture("places_default_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `default sites dark`() {
        render(placesState(), darkTheme = true)
        capture("places_default_dark.png")
    }

    @Test
    fun `centres`() {
        render(placesState(segment = PlacesSegment.Centres))
        capture("places_centres.png")
    }

    @Test
    fun `search with matches`() {
        render(placesState(query = "blue"))
        capture("places_search.png")
    }

    @Test
    fun `search with no match`() {
        render(placesState(query = "zzz"))
        capture("places_search_empty.png")
    }

    @Test
    fun `loading`() {
        render(PlacesUiState(loading = true))
        compose.mainClock.advanceTimeBy(250)
        capture("places_loading.png")
    }

    @Test
    fun `empty sites`() {
        render(placesState(sites = emptyList()))
        capture("places_empty.png")
    }

    @Test
    fun `empty centres`() {
        render(placesState(segment = PlacesSegment.Centres, centres = emptyList()))
        capture("places_centres_empty.png")
    }

    @Test
    fun `never loaded`() {
        render(PlacesUiState(loading = false, never = true))
        capture("places_never.png")
    }

    @Test
    fun `error`() {
        render(PlacesUiState(loading = false, error = true))
        capture("places_error.png")
    }

    @Test
    fun `centres error`() {
        render(PlacesUiState(loading = false, segment = PlacesSegment.Centres, error = true))
        capture("places_centres_error.png")
    }

    @Test
    fun `offline cached`() {
        render(placesState().copy(offline = true))
        capture("places_offline.png")
    }

    @Test
    fun `offline cached centres`() {
        render(placesState(segment = PlacesSegment.Centres).copy(offline = true))
        capture("places_centres_offline.png")
    }

    @Test
    fun `syncing sites with rows already held`() {
        render(placesState().copy(syncing = true, syncingDone = 40, syncingTotal = 142))
        capture("places_syncing.png")
    }

    @Test
    fun `long text`() {
        val long = placesSites().toMutableList()
        long[0] = PlaceSite(
            id = "site-long",
            name = "Sha’ab Abu Nuhas, Carnatic and Giannis D wreck area",
            place = SitePlace("EG", "Straits of Gubal, Hurghada, Red Sea Governorate"),
            diveCount = 31,
            attribution = null,
        )
        render(placesState(sites = long))
        capture("places_long.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `German at 320 dp and 200 percent`() {
        render(placesState(), fontScale = 2f)
        capture("places_de_narrow_2x.png")
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `German centres at 320 dp and 200 percent`() {
        render(placesState(segment = PlacesSegment.Centres), fontScale = 2f)
        capture("places_centres_de_narrow_2x.png")
    }

    private fun render(state: PlacesUiState, darkTheme: Boolean = false, fontScale: Float? = null) {
        compose.setContent {
            DiveHubTheme(darkTheme = darkTheme) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale ?: density.fontScale),
                    LocalAccountMenu provides AccountMenuModel(
                        name = "Mara Tauber",
                        email = "mara@example.org",
                        instanceUrl = "https://dive.example",
                    ),
                ) {
                    PlacesScreen(
                        state = state,
                        onRetry = {},
                        onSelectSegment = {},
                        onQueryChange = {},
                    )
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
