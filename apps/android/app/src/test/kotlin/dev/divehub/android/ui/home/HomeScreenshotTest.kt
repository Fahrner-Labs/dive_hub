package dev.divehub.android.ui.home

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.divehub.android.ui.AccountMenuModel
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LocalAccountMenu
import dev.divehub.api.models.DiveListViewTotals
import dev.divehub.api.models.EquipmentDueDueMonths
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.sync.SyncProgress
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
class HomeScreenshotTest {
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
    fun `default in light`() {
        render(homeLogbook(), HomeDueState(due = listOf(homeDueItem())))
        capture("home_default_light.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
    fun `default in dark`() {
        render(homeLogbook(), HomeDueState(due = listOf(homeDueItem())), darkTheme = true)
        capture("home_default_dark.png")
    }

    @Test
    fun `nothing due`() {
        render(homeLogbook(), HomeDueState())
        capture("home_nothing_due.png")
    }

    @Test
    fun `overdue cylinder test`() {
        val overdue = homeDueItem(
            itemName = "Cylinder",
            scheduleName = "test",
            category = "cylinder",
            state = "overdue",
            reason = "due 2026-11",
            months = EquipmentDueDueMonths("2026-11-15", -10, "overdue"),
            dives = null,
        )
        render(homeLogbook(), HomeDueState(due = listOf(overdue)))
        capture("home_overdue.png")
    }

    @Test
    fun `more due`() {
        render(
            homeLogbook(),
            HomeDueState(due = listOf(homeDueItem(), homeDueItem(itemName = "BCD"), homeDueItem(itemName = "Wing"))),
        )
        capture("home_more_due.png")
    }

    @Test
    fun `next error`() {
        render(homeLogbook(), HomeDueState(error = true))
        capture("home_next_error.png")
    }

    @Test
    fun `loading`() {
        render(homeLogbook(loading = true, hasData = false), HomeDueState())
        compose.mainClock.advanceTimeBy(250)
        capture("home_loading.png")
    }

    @Test
    fun `syncing`() {
        render(
            homeLogbook(loading = true, hasData = false).copy(
                syncProgress = SyncProgress.EMPTY.copy(syncing = true, storedDives = 142, detailedDives = 40),
            ),
            HomeDueState(),
        )
        compose.mainClock.advanceTimeBy(250)
        capture("home_syncing.png")
    }

    @Test
    fun `empty`() {
        render(homeLogbook(dives = emptyList(), total = 0), HomeDueState())
        capture("home_empty.png")
    }

    @Test
    fun `little data`() {
        val state = homeLogbook(dives = listOf(homeRecent[0]), total = 1)
        val data = state.data!!.copy(
            totals = DiveListViewTotals(
                dives = 1,
                durationSeconds = 3_120.0,
                deepestM = 38.2,
                lastDiveAt = "2026-12-12T09:41:00Z",
            ),
        )
        render(state.copy(data = data), HomeDueState(due = listOf(homeDueItem())))
        capture("home_little_data.png")
    }

    @Test
    fun `offline cached`() {
        render(homeLogbook(offline = true), HomeDueState())
        capture("home_offline_cached.png")
    }

    @Test
    fun `offline empty`() {
        render(homeLogbook(loading = false, offline = true, hasData = false), HomeDueState())
        capture("home_offline_empty.png")
    }

    @Test
    fun `error`() {
        render(homeLogbook(loading = false, error = ErrorCodes.SERVER_ERROR, hasData = false), HomeDueState())
        capture("home_error.png")
    }

    @Test
    fun `refresh error`() {
        render(homeLogbook().copy(error = ErrorCodes.SERVER_ERROR), HomeDueState(due = listOf(homeDueItem())))
        capture("home_refresh_error.png")
    }

    @Test
    fun `long text`() {
        val long = homeDueItem(
            itemName = "Rental BCD \u201CAtlantis Pro 2\u201D, second-stage regulator and octopus",
            scheduleName = "service",
        )
        val longDive = homeDive(
            id = "dive-long",
            number = 47,
            site = "Sha\u2019ab Abu Nuhas, wreck of the Carnatic, north wall",
            startsAt = "2026-12-13T13:40:00Z",
            maxDepthM = 34.8,
            durationSeconds = 4_320.0,
        )
        render(homeLogbook(dives = listOf(longDive) + homeRecent.drop(1)), HomeDueState(due = listOf(long)))
        capture("home_long.png")
    }

    @Test
    fun `pressed row`() {
        render(homeLogbook(), HomeDueState(due = listOf(homeDueItem())))
        compose.onNodeWithText("Blue Hole").performTouchInput {
            down(Offset(center.x, center.y))
        }
        compose.mainClock.advanceTimeByFrame()
        capture("home_pressed.png")
        compose.onNodeWithText("Blue Hole").performTouchInput { up() }
    }

    @Test
    @Config(qualifiers = "de-rDE-w320dp-h891dp-xxhdpi")
    fun `German at 320 dp and 200 percent`() {
        render(homeLogbook(), HomeDueState(due = listOf(homeDueItem())), fontScale = 2f)
        capture("home_de_narrow_2x.png")
    }

    private fun render(
        logbook: dev.divehub.android.ui.logbook.LogbookUiState,
        due: HomeDueState,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
    ) {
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
                    HomeScreen(
                        logbook = logbook,
                        due = due,
                        units = "metric",
                        onRefresh = {},
                        onRetryDue = {},
                        onShowAll = {},
                        onOpenDive = {},
                    )
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/$name")
    }
}
