package dev.divehub.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import dev.divehub.shared.diagnostics.DiagnosticCapture
import dev.divehub.shared.diagnostics.DiagnosticLevel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/**
 * FAH-989: the owner saw a bar tap on Home open the Logbook. These walks run many actions in one session and check,
 * after every bar tap, that the tapped tab is the one the bar highlights and that Home lands on Home's root.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppNavHostBarTapTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var controller: NavHostController
    private val screens = AppNavHostTest.FakeScreens()
    private val destination = mutableStateOf<Any?>(null)
    private val log = mutableListOf<String>()

    private val tabLabels = listOf("Home", "Logbook", "Plan", "Places", "Gear")

    @Test
    fun `Home after Show all lands on Home`() {
        boot()
        invoke("show all") { screens.homeShowAll!!.invoke() }
        tapBar("Home")
        compose.runOnIdle { assertEquals(listOf("MainRoute", "HomeRoute"), stack().take(2)) }
    }

    @Test
    fun `Home after Show all and a first bar round trip lands on Home`() {
        boot()
        tapBar("Plan")
        tapBar("Home")
        invoke("show all") { screens.homeShowAll!!.invoke() }
        tapBar("Home")
    }

    @Test
    fun `a bar tap writes the tab and the back stack by route name into the trail, not the shared log`() {
        boot()
        invoke("show all") { screens.homeShowAll!!.invoke() }
        tapBar("Home")
        compose.runOnIdle {
            val tap = trail.single { it.code == BAR_TAP_CODE }
            assertEquals("Bar tap Home: Home > Logbook -> Home", tap.message)
            assertEquals(mapOf("tab" to "Home", "before" to "Home>Logbook", "after" to "Home"), tap.context)
            assertTrue(captured.isEmpty())
        }
    }

    @Test
    fun `a bar tap never writes a dive id into the diagnostics log`() {
        boot()
        invoke("open dive") { screens.homeOpenDive!!.invoke("dive-secret") }
        tapBar("Logbook")
        compose.runOnIdle {
            val all = trail + captured
            assertTrue(all.none { "secret" in (it.message ?: "") || it.context.values.any { v -> "secret" in v } })
            assertEquals("Home>Dive", trail.single { it.code == BAR_TAP_CODE }.context["before"])
        }
    }

    @Test
    fun `app start writes the restored back stack once, by route name`() {
        boot()
        compose.runOnIdle {
            val start = trail.single { it.code == START_STACK_CODE }
            assertTrue(start.message!!.startsWith("Start stack: "))
            assertTrue(start.oncePerProcess)
        }
    }

    @Test
    fun `a deliberately wrong landing also writes one entry to the shared log`() {
        capture.recordBarTap(AppTab.Logbook, listOf("Home"), listOf("Home", "Dive"), landedOn = null)
        assertEquals(listOf(SUSPICIOUS_LANDING_CODE), captured.map { it.code })
        assertEquals(listOf(BAR_TAP_CODE), trail.map { it.code })
    }

    @Test
    fun `a Home tap that leaves more than Home on the stack is suspicious`() {
        capture.recordBarTap(AppTab.Home, listOf("Home", "Logbook"), listOf("Home", "Logbook"), landedOn = AppTab.Home)
        assertEquals(listOf(SUSPICIOUS_LANDING_CODE), captured.map { it.code })
    }

    @Test
    fun `a tap that restores the tab's own stack with a Dive on top is not suspicious`() {
        boot()
        tapBar("Logbook")
        invoke("open dive") { screens.logbookOpenDive!!.invoke("dive-1") }
        tapBar("Home")
        trail.clear()
        captured.clear()
        tapBar("Logbook")
        compose.runOnIdle {
            assertEquals("Home>Logbook>Dive", trail.single { it.code == BAR_TAP_CODE }.context["after"])
            assertTrue(captured.isEmpty())
        }
    }

    @Test
    fun `a landing owned by another tab or by no tab is suspicious`() {
        capture.recordBarTap(AppTab.Logbook, listOf("Home"), listOf("Home", "Dive"), landedOn = null)
        capture.recordBarTap(AppTab.Logbook, listOf("Home"), listOf("Home", "Gear"), landedOn = AppTab.Gear)
        assertEquals(listOf(SUSPICIOUS_LANDING_CODE, SUSPICIOUS_LANDING_CODE), captured.map { it.code })
    }

    @Test
    fun `a correct landing writes nothing to the shared log`() {
        capture.recordBarTap(AppTab.Gear, listOf("Home"), listOf("Home", "Gear"), landedOn = AppTab.Gear)
        assertTrue(captured.isEmpty())
    }

    private class Captured(
        val code: String?,
        val message: String?,
        val context: Map<String, String>,
        val oncePerProcess: Boolean = false,
    )

    private val captured = mutableListOf<Captured>()
    private val trail = mutableListOf<Captured>()
    private val capture = object : DiagnosticCapture {
        override fun record(level: DiagnosticLevel, code: String?, message: String?, context: Map<String, String>) {
            captured += Captured(code, message, context)
        }

        override fun recordTrail(code: String, message: String, context: Map<String, String>, oncePerProcess: Boolean) {
            trail += Captured(code, message, context, oncePerProcess)
        }
    }

    private fun boot(): StateRestorationTester {
        destination.value = null
        val restoration = StateRestorationTester(compose)
        restoration.setContent { start() }
        compose.runOnIdle { destination.value = MainRoute }
        compose.waitForIdle()
        return restoration
    }

    @Test
    fun `random walks never let a bar tap on Home land anywhere but Home`() {
        walk(seed = 7, steps = 300)
    }

    private fun walk(seed: Int, steps: Int) {
        log.clear()
        val restoration = boot()
        val random = Random(seed)
        repeat(steps) {
            val action = random.nextInt(14)
            when (action) {
                in 0..4 -> tapBar(tabLabels[action])
                5, 6 -> tapBar("Home")
                7 -> invoke("show all") { if (isOn<HomeRoute>()) screens.homeShowAll?.invoke() }
                8 -> invoke("open dive") { openDive("dive-${random.nextInt(2)}") }
                9 -> invoke("back") { back() }
                10 -> invoke("back") { back() }
                11 -> { log += "process death"; restoration.emulateSavedInstanceStateRestore() }
                12 -> invoke("settings") { if (isMain()) controller.navigate(SettingsRoute) { launchSingleTop = true } }
                13 -> signOutAndIn()
            }
            compose.waitForIdle()
        }
    }

    private fun isMain() = controller.currentDestination?.hierarchy()?.any { it.hasRoute(MainRoute::class) } == true

    private fun androidx.navigation.NavDestination.hierarchy() =
        generateSequence(this) { it.parent }

    private inline fun <reified T : Any> isOn() = controller.currentDestination?.hasRoute(T::class) == true

    private fun openDive(id: String) {
        when {
            isOn<HomeRoute>() -> screens.homeOpenDive?.invoke(id)
            isOn<LogbookRoute>() -> screens.logbookOpenDive?.invoke(id)
            isOn<ToolsRoute>() -> screens.toolsOpenDive?.invoke(id)
        }
    }

    private fun back() {
        when {
            isOn<DiveRoute>() -> screens.diveBack?.invoke()
            controller.previousBackStackEntry?.destination?.hasRoute(MainRoute::class) == true -> Unit
            controller.previousBackStackEntry?.destination?.route == null -> Unit
            else -> controller.popBackStack()
        }
    }

    private fun signOutAndIn() {
        log += "sign out, sign in"
        compose.runOnIdle { destination.value = SignInRoute }
        compose.waitForIdle()
        compose.runOnIdle { controller.clearSavedTabStates() }
        compose.runOnIdle { destination.value = MainRoute }
        compose.waitForIdle()
    }

    private fun invoke(name: String, block: () -> Unit) {
        log += name
        compose.runOnIdle(block)
    }

    private fun stack() = controller.currentBackStack.value.mapNotNull { it.destination.route?.substringAfterLast('.') }

    private fun tapBar(label: String) {
        compose.waitForIdle()
        val barShown = compose.onAllNodes(androidx.compose.ui.test.hasText(label)).fetchSemanticsNodes().isNotEmpty() &&
            isMain() && !isOn<SettingsRoute>() && !isOn<SettingsDebugRoute>() && !isOn<ScanRoute>()
        if (!barShown) return
        log += "tap $label"
        compose.onNodeWithText(label).performClick()
        compose.waitForIdle()
        compose.runOnIdle {
            val top = controller.currentDestination
            val ok = when (label) {
                "Home" -> top?.hasRoute(HomeRoute::class) == true
                "Logbook" -> top?.hasRoute(LogbookRoute::class) == true || top?.hasRoute(DiveRoute::class) == true
                "Plan" -> top?.hasRoute(ToolsRoute::class) == true || top?.hasRoute(DiveRoute::class) == true
                "Places" -> top?.hasRoute(PlacesRoute::class) == true
                else -> top?.hasRoute(GearRoute::class) == true
            }
            if (!ok) fail("tap $label landed on ${stack()} after: ${log.joinToString(" > ")}")
        }
    }

    @Composable
    private fun start() {
        controller = rememberNavController()
        AppNavHost(
            navController = controller,
            screens = screens,
            destination = destination.value,
            diveId = { null },
            divePosition = { null },
            diagnostics = capture,
        )
    }
}
