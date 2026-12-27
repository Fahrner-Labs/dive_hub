package dev.divehub.android.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.lifecycle.ViewModelStoreOwner
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.divehub.android.ui.tools.ToolPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The app shell's wiring (ADR 0079): the destinations resolve, the back stack keeps ADR 0042's "the logbook returns
 * on the Dive's row" and "a Dive opened from a tool returns to that tool page", and Navigation restores the route
 * arguments after process death.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppNavHostTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var controller: NavHostController
    private val screens = FakeScreens()

    @Test
    fun `the graph starts at home and resolves the logbook, plan and dive destinations`() {
        setContent()
        compose.runOnIdle { controller.navigate(MainRoute) }
        assertRoute<HomeRoute>()
        compose.onNodeWithText("home").assertIsDisplayed()
        assertTrue(screens.homeShown)
        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithText("Logbook").assertIsDisplayed()
        compose.onNodeWithText("Plan").assertIsDisplayed()
        compose.onNodeWithText("Places").assertIsDisplayed()
        compose.onNodeWithText("Gear").assertIsDisplayed()

        compose.runOnIdle { screens.homeShowAll!!.invoke() }
        assertRoute<LogbookRoute>()

        compose.onNodeWithText("Plan").performClick()
        assertRoute<ToolsRoute>()

        compose.runOnIdle { screens.toolsOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()
    }

    @Test
    fun `every bar destination can be reached directly from home`() {
        setContent()
        compose.runOnIdle { controller.navigate(MainRoute) }
        assertRoute<HomeRoute>()
        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithText("Logbook").assertIsDisplayed()
        compose.onNodeWithText("Plan").assertIsDisplayed()
        compose.onNodeWithText("Places").assertIsDisplayed()
        compose.onNodeWithText("Gear").assertIsDisplayed()

        compose.onNodeWithText("Plan").performClick()
        assertRoute<ToolsRoute>()
        compose.onNodeWithText("Plan").assertIsSelected()

        compose.onNodeWithText("Gear").performClick()
        assertRoute<GearRoute>()
        compose.onNodeWithText("Gear").assertIsSelected()
        assertTrue(screens.gearShown)

        compose.onNodeWithText("Home").performClick()
        assertRoute<HomeRoute>()

        compose.onNodeWithText("Logbook").performClick()
        assertRoute<LogbookRoute>()
        compose.onNodeWithText("Logbook").assertIsSelected()

        compose.onNodeWithText("Home").performClick()
        assertRoute<HomeRoute>()

        compose.onNodeWithText("Places").performClick()
        assertRoute<PlacesRoute>()
        assertTrue(screens.placesShown)
        compose.onNodeWithText("Places").assertIsSelected()

        compose.onNodeWithText("Home").performClick()
        assertRoute<HomeRoute>()
    }

    @Test
    fun `the Gear due count updates on the bar without leaving the current screen`() {
        val dueCount = mutableStateOf<Int?>(null)
        compose.setContent { start(destination = null, gearDueCount = dueCount.value) }
        compose.runOnIdle { controller.navigate(MainRoute) }
        assertRoute<HomeRoute>()
        compose.onNodeWithContentDescription("Gear").assertIsDisplayed()

        compose.runOnIdle { dueCount.value = 3 }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Gear, 3 equipment services due").assertIsDisplayed()

        compose.runOnIdle { dueCount.value = 12 }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Gear, 12 equipment services due").assertIsDisplayed()
        assertRoute<HomeRoute>()
    }

    @Test
    fun `tapping the selected Home tab leaves a dive for home`() {
        setContent()
        compose.runOnIdle { controller.navigate(MainRoute) }
        compose.runOnIdle { screens.homeOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()
        compose.onNodeWithText("Home").assertIsSelected()

        compose.onNodeWithText("Home").performClick()

        assertRoute<HomeRoute>()
    }

    @Test
    fun `a dive opened from home returns to home`() {
        setContent()
        compose.runOnIdle { controller.navigate(MainRoute) }
        compose.waitForIdle()
        compose.runOnIdle { screens.homeOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()

        compose.runOnIdle { screens.diveBack!!.invoke() }

        assertRoute<HomeRoute>()
    }

    @Test
    fun `back from a dive focuses its row in the logbook`() {
        setContent(diveId = "dive-2", divePosition = 26)
        openLogbook()
        compose.runOnIdle { controller.navigate(DiveRoute("dive-1")) }
        compose.waitForIdle()
        assertNull(screens.logbookFocus)

        compose.runOnIdle { screens.diveBack!!.invoke() }

        assertRoute<LogbookRoute>()
        compose.waitForIdle()
        assertEquals("dive-2", screens.logbookFocus)
        assertEquals(26, screens.logbookFocusPosition)

        compose.runOnIdle { screens.logbookFocusHandled!!.invoke() }
        compose.waitForIdle()
        assertNull(screens.logbookFocus)
        assertNull(screens.logbookFocusPosition)
    }

    @Test
    fun `a dive opened from a tool returns to that tool page`() {
        setContent()
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(ToolsRoute())
            controller.navigate(ToolsRoute(ToolPage.Lead))
        }
        compose.waitForIdle()

        compose.runOnIdle { screens.toolsOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()
        compose.runOnIdle { screens.diveBack!!.invoke() }

        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Lead, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
    }

    @Test
    fun `a tool page pushes and pops without losing the index underneath`() {
        setContent()
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        compose.runOnIdle { assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
        compose.runOnIdle { screens.toolsOnPage!!.invoke(ToolPage.Gas) }
        compose.runOnIdle { assertEquals(ToolPage.Gas, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }

        compose.runOnIdle { screens.toolsOnPage!!.invoke(ToolPage.Index) }
        compose.runOnIdle { assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }

        compose.runOnIdle { assertTrue(controller.popBackStack()) }
        assertRoute<HomeRoute>()
    }

    @Test
    fun `a delayed stored session keeps onboarding off screen while it loads`() {
        val destination = mutableStateOf<Any?>(null)
        compose.setContent { start(destination = destination.value) }
        compose.waitForIdle()

        assertFalse("the instance form must not compose while the session loads", screens.instanceShown)
        assertFalse("the sign-in form must not compose while the session loads", screens.signInShown)
        compose.onNodeWithText("instance").assertDoesNotExist()
        compose.onNodeWithText("signin").assertDoesNotExist()

        compose.runOnIdle { destination.value = MainRoute }
        compose.waitForIdle()

        compose.onNodeWithText("home").assertIsDisplayed()
        assertFalse("a stored session never composes an onboarding form", screens.instanceShown || screens.signInShown)
    }

    @Test
    fun `a delayed missing session shows the sign-in form only after the read`() {
        val destination = mutableStateOf<Any?>(null)
        compose.setContent { start(destination = destination.value) }
        compose.waitForIdle()

        assertFalse("the instance form must not compose while the session loads", screens.instanceShown)
        assertFalse("the sign-in form must not compose while the session loads", screens.signInShown)

        compose.runOnIdle { destination.value = SignInRoute }
        compose.waitForIdle()

        compose.onNodeWithText("signin").assertIsDisplayed()
        assertFalse("the instance form must not flash before sign-in", screens.instanceShown)
    }

    @Test
    fun `a delayed missing session without an instance shows the instance form only after the read`() {
        val destination = mutableStateOf<Any?>(null)
        compose.setContent { start(destination = destination.value) }
        compose.waitForIdle()

        assertFalse("the instance form must not compose while the session loads", screens.instanceShown)
        assertFalse("the sign-in form must not compose while the session loads", screens.signInShown)

        compose.runOnIdle { destination.value = InstanceRoute }
        compose.waitForIdle()

        compose.onNodeWithText("instance").assertIsDisplayed()
        assertFalse("the sign-in form must not flash before the instance form", screens.signInShown)
    }

    @Test
    fun `the session destination replaces the top level and clears the stack`() {
        val destination = mutableStateOf<Any?>(InstanceRoute)
        compose.setContent { start(destination = destination.value) }

        compose.runOnIdle { destination.value = MainRoute }
        assertRoute<HomeRoute>()

        compose.runOnIdle { controller.navigate(DiveRoute("dive-1")) }
        compose.runOnIdle { destination.value = SignInRoute }
        assertRoute<SignInRoute>()
        compose.runOnIdle { assertFalse(controller.popBackStack()) }
    }

    @Test
    fun `process death restores the dive route and its id`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(DiveRoute("dive-7"))
        }
        compose.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()

        assertRoute<DiveRoute>()
        compose.runOnIdle { assertEquals("dive-7", controller.currentBackStackEntry?.toRoute<DiveRoute>()?.id) }
        compose.waitForIdle()
        assertEquals("dive-7", screens.diveId)
    }

    @Test
    fun `the restored stack survives the session becoming ready`() {
        val restoration = StateRestorationTester(compose)
        val destination = mutableStateOf<Any?>(null)
        restoration.setContent { start(destination = destination.value) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(DiveRoute("dive-9"))
        }
        compose.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { destination.value = MainRoute }

        assertRoute<DiveRoute>()
        compose.runOnIdle { assertEquals("dive-9", controller.currentBackStackEntry?.toRoute<DiveRoute>()?.id) }
        compose.waitForIdle()
        assertEquals("dive-9", screens.diveId)
    }

    @Test
    fun `the dive's edit action opens the editor and its back returns to the dive`() {
        setContent()
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(DiveRoute("dive-1"))
        }
        compose.waitForIdle()

        compose.runOnIdle { screens.diveEdit!!.invoke("dive-1") }

        assertRoute<DiveEditRoute>()
        compose.waitForIdle()
        assertEquals("dive-1", screens.diveEditId)
        compose.runOnIdle { screens.diveEditBack!!.invoke() }
        assertRoute<DiveRoute>()
    }

    @Test
    fun `stepping to a neighbour focuses the current dive on the way back`() {
        setContent(diveId = "dive-2", divePosition = 26)
        openLogbook()
        compose.runOnIdle { controller.navigate(DiveRoute("dive-1")) }
        compose.waitForIdle()

        compose.runOnIdle { screens.diveOpenDive!!.invoke("dive-2") }
        assertRoute<DiveRoute>()
        compose.runOnIdle {
            assertEquals("dive-2", controller.currentBackStackEntry?.toRoute<DiveRoute>()?.id)
            assertEquals(1, controller.currentBackStack.value.count { it.destination.hasRoute(DiveRoute::class) })
        }

        compose.runOnIdle { screens.diveBack!!.invoke() }
        assertRoute<LogbookRoute>()
        compose.waitForIdle()
        assertEquals("dive-2", screens.logbookFocus)
        assertEquals(26, screens.logbookFocusPosition)
    }

    @Test
    fun `a neighbour opened from a tool returns to that tool page`() {
        setContent()
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(ToolsRoute())
            controller.navigate(ToolsRoute(ToolPage.Lead))
        }
        compose.runOnIdle { screens.toolsOpenDive!!.invoke("dive-1") }
        compose.runOnIdle { screens.diveOpenDive!!.invoke("dive-2") }
        compose.runOnIdle { screens.diveBack!!.invoke() }

        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Lead, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
    }

    @Test
    fun `a screens change does not reset the back stack`() {
        val replacement = FakeScreens()
        val active = mutableStateOf<AppScreens>(screens)
        compose.setContent { start(screens = active.value, destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(DiveRoute("dive-1"))
        }
        assertRoute<DiveRoute>()

        compose.runOnIdle { active.value = replacement }

        assertRoute<DiveRoute>()
        compose.waitForIdle()
        assertEquals("dive-1", replacement.diveId)
    }

    @Test
    fun `process death keeps the dive the logbook returns to`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { start(destination = null, diveId = "dive-3", divePosition = 51) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(LogbookRoute)
            controller.navigate(DiveRoute("dive-1"))
        }
        compose.waitForIdle()
        compose.runOnIdle { screens.diveBack!!.invoke() }
        compose.waitForIdle()
        assertEquals("dive-3", screens.logbookFocus)
        assertEquals(51, screens.logbookFocusPosition)

        restoration.emulateSavedInstanceStateRestore()

        assertRoute<LogbookRoute>()
        compose.waitForIdle()
        assertEquals("dive-3", screens.logbookFocus)
        assertEquals(51, screens.logbookFocusPosition)
    }

    @Test
    fun `process death restores the tool page`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(ToolsRoute())
            controller.navigate(ToolsRoute(ToolPage.Loadings))
        }
        compose.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()

        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Loadings, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
        compose.waitForIdle()
        assertEquals(ToolPage.Loadings, screens.toolsPage)
    }

    @Test
    fun `settings pushed above the logbook survives process death`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(SettingsRoute)
        }
        compose.waitForIdle()

        assertRoute<SettingsRoute>()

        restoration.emulateSavedInstanceStateRestore()

        assertRoute<SettingsRoute>()
    }

    @Test
    fun `back from a tab returns to home and leaves no sign-in below it`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        assertRoute<ToolsRoute>()

        compose.runOnIdle { assertTrue(controller.popBackStack()) }

        assertRoute<HomeRoute>()
        compose.runOnIdle {
            assertFalse(controller.currentBackStack.value.any { it.destination.hasRoute(SignInRoute::class) })
        }
    }

    @Test
    fun `the bar stays on a dive with the tab that opened it selected`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        compose.runOnIdle { screens.toolsOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()

        compose.onNodeWithText("Plan").assertIsSelected()
    }

    @Test
    fun `the debug entry pushes the diagnostics screen and back returns to settings`() {
        compose.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(SettingsRoute)
        }
        assertRoute<SettingsRoute>()

        compose.runOnIdle { screens.settingsOpenDebug!!.invoke() }
        assertRoute<SettingsDebugRoute>()

        compose.runOnIdle { screens.settingsDebugBack!!.invoke() }
        assertRoute<SettingsRoute>()
    }

    @Test
    fun `the debug queue opens the change queue and back returns to debug`() {
        compose.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(SettingsRoute)
        }
        compose.runOnIdle { screens.settingsOpenDebug!!.invoke() }
        assertRoute<SettingsDebugRoute>()

        compose.runOnIdle { screens.settingsDebugOpenQueue!!.invoke() }
        assertRoute<ConflictsRoute>()

        compose.runOnIdle { screens.conflictsBack!!.invoke() }
        assertRoute<SettingsDebugRoute>()
    }

    @Test
    fun `the scan entry pushes the scanner and back returns to settings`() {
        compose.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(SettingsRoute)
        }
        assertRoute<SettingsRoute>()

        compose.runOnIdle { screens.settingsOpenScan!!.invoke() }
        assertRoute<ScanRoute>()
        assertTrue(screens.scanShown)
        compose.onNodeWithText("Plan").assertDoesNotExist()

        compose.runOnIdle { screens.scanBack!!.invoke() }
        assertRoute<SettingsRoute>()
    }

    @Test
    fun `settings and debug hide the bottom bar and back returns to the logbook`() {
        compose.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(LogbookRoute)
            controller.navigate(SettingsRoute)
        }
        assertRoute<SettingsRoute>()
        compose.onNodeWithText("Plan").assertDoesNotExist()

        compose.runOnIdle { screens.settingsOpenDebug!!.invoke() }
        assertRoute<SettingsDebugRoute>()
        compose.onNodeWithText("Plan").assertDoesNotExist()

        compose.runOnIdle { screens.settingsDebugBack!!.invoke() }
        assertRoute<SettingsRoute>()
        compose.runOnIdle { screens.settingsBack!!.invoke() }
        assertRoute<LogbookRoute>()
        compose.onNodeWithText("Plan").assertIsDisplayed()
    }

    @Test
    fun `the bar is absent outside the main graph`() {
        val destination = mutableStateOf<Any?>(InstanceRoute)
        compose.setContent { start(destination = destination.value) }
        compose.onNodeWithText("Home").assertDoesNotExist()

        compose.runOnIdle { destination.value = SignInRoute }
        compose.onNodeWithText("Home").assertDoesNotExist()
    }

    @Test
    fun `tapping the selected Plan tab leaves a dive for the index`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        compose.runOnIdle { screens.toolsOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()

        compose.onNodeWithText("Plan").performClick()

        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
    }

    @Test
    fun `tapping the selected Plan tab on its root keeps the same entry`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        assertRoute<ToolsRoute>()
        val root = compose.runOnIdle { controller.currentBackStackEntry }

        compose.onNodeWithText("Plan").performClick()

        assertRoute<ToolsRoute>()
        compose.runOnIdle {
            assertEquals(root?.id, controller.currentBackStackEntry?.id)
            assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page)
        }
    }

    @Test
    fun `tapping the selected Plan tab on a tool page returns to the same root entry`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        compose.runOnIdle { screens.toolsOnPage!!.invoke(ToolPage.Plan) }
        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Plan, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
        val root = compose.runOnIdle { controller.currentBackStack.value.first { it.destination.hasRoute(ToolsRoute::class) } }

        compose.onNodeWithText("Plan").performClick()

        assertRoute<ToolsRoute>()
        compose.runOnIdle {
            assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page)
            assertEquals(root.id, controller.currentBackStackEntry?.id)
            assertEquals(root.id, controller.currentBackStack.value.first { it.destination.hasRoute(ToolsRoute::class) }.id)
        }
    }

    @Test
    fun `tapping the selected Logbook tab leaves a dive for the list`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.runOnIdle { screens.logbookOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()

        compose.onNodeWithText("Logbook").performClick()

        assertRoute<LogbookRoute>()
    }

    @Test
    fun `tapping the selected Logbook tab while on a dive focuses its row`() {
        setContent(diveId = "dive-4", divePosition = 76)
        openLogbook()
        compose.runOnIdle { screens.logbookOpenDive!!.invoke("dive-1") }
        assertRoute<DiveRoute>()

        compose.onNodeWithText("Logbook").performClick()

        assertRoute<LogbookRoute>()
        compose.waitForIdle()
        assertEquals("dive-4", screens.logbookFocus)
        assertEquals(76, screens.logbookFocusPosition)
    }

    @Test
    fun `a fresh start clears saved tab states without touching the graph`() {
        compose.setContent { start(destination = null) }

        compose.runOnIdle { controller.clearSavedTabStates() }

        assertRoute<InstanceRoute>()
    }

    @Test
    fun `clearing saved tab states from outside the main graph drops the previous tool page`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        compose.runOnIdle { screens.toolsOnPage!!.invoke(ToolPage.Plan) }
        compose.onNodeWithText("Logbook").performClick()
        // A sign-out leaves the main graph; the wipe must not need the destination it is clearing to be reachable.
        compose.runOnIdle {
            controller.navigate(InstanceRoute) { popUpTo(controller.graph.id) { inclusive = true } }
        }
        compose.waitForIdle()
        assertRoute<InstanceRoute>()

        compose.runOnIdle { controller.clearSavedTabStates() }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(LogbookRoute)
        }
        compose.onNodeWithText("Plan").performClick()

        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
    }

    @Test
    fun `clearing saved tab states drops the previous tool page`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.onNodeWithText("Plan").performClick()
        compose.runOnIdle { screens.toolsOnPage!!.invoke(ToolPage.Plan) }
        compose.onNodeWithText("Logbook").performClick()

        compose.runOnIdle { controller.clearSavedTabStates() }
        compose.onNodeWithText("Plan").performClick()

        assertRoute<ToolsRoute>()
        compose.runOnIdle { assertEquals(ToolPage.Index, controller.currentBackStackEntry?.toRoute<ToolsRoute>()?.page) }
    }

    @Test
    fun `a merged dive in the conflict screen opens the dive`() {
        compose.setContent { start(destination = null) }
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(ConflictsRoute)
        }
        assertRoute<ConflictsRoute>()

        compose.runOnIdle { screens.conflictsOpenDive!!.invoke("dive-9") }

        assertRoute<DiveRoute>()
        compose.runOnIdle { assertEquals("dive-9", controller.currentBackStackEntry?.toRoute<DiveRoute>()?.id) }
    }

    @Test
    fun `the conflict screen opens above the logbook and back returns to it`() {
        compose.setContent { start(destination = null) }
        openLogbook()
        compose.runOnIdle { controller.navigate(ConflictsRoute) }
        assertRoute<ConflictsRoute>()

        compose.runOnIdle { screens.conflictsBack!!.invoke() }

        assertRoute<LogbookRoute>()
    }

    private fun openLogbook() {
        compose.runOnIdle {
            controller.navigate(MainRoute)
            controller.navigate(LogbookRoute)
        }
    }

    private fun setContent(diveId: String? = null, divePosition: Int? = null) {
        compose.setContent { start(diveId = diveId, divePosition = divePosition) }
    }

    @Composable
    private fun start(
        diveId: String? = null,
        divePosition: Int? = null,
        destination: Any? = InstanceRoute,
        screens: AppScreens = this.screens,
        gearDueCount: Int? = null,
    ) {
        controller = rememberNavController()
        AppNavHost(
            navController = controller,
            screens = screens,
            destination = destination,
            diveId = { diveId },
            divePosition = { divePosition },
            gearDueCount = gearDueCount,
        )
    }

    private inline fun <reified T : Any> assertRoute() {
        compose.waitForIdle()
        compose.runOnIdle {
            assertTrue(
                "current destination is ${controller.currentDestination?.route}, not ${T::class}",
                controller.currentDestination?.hasRoute(T::class) == true,
            )
        }
    }

    /** Stubs that record what the shell asked for; the real screens are bound in `DiveHubApp`. */
    internal class FakeScreens : AppScreens {
        var instanceShown = false
        var signInShown = false
        var homeShown = false
        var homeOpenDive: ((String) -> Unit)? = null
        var homeShowAll: (() -> Unit)? = null
        var logbookFocus: String? = null
        var logbookFocusPosition: Int? = null
        var diveId: String? = null
        var toolsPage: ToolPage? = null
        var logbookFocusHandled: (() -> Unit)? = null
        var logbookOpenDive: ((String) -> Unit)? = null
        var diveBack: (() -> Unit)? = null
        var diveOpenDive: ((String) -> Unit)? = null
        var diveEdit: ((String) -> Unit)? = null
        var diveEditId: String? = null
        var diveEditBack: (() -> Unit)? = null
        var diveEditSaved: (() -> Unit)? = null
        var toolsOnPage: ((ToolPage) -> Unit)? = null
        var toolsOpenDive: ((String) -> Unit)? = null
        var placesShown = false
        var gearShown = false
        var settingsShown = false
        var settingsBack: (() -> Unit)? = null
        var settingsOpenDebug: (() -> Unit)? = null
        var settingsOpenScan: (() -> Unit)? = null
        var settingsDebugShown = false
        var settingsDebugBack: (() -> Unit)? = null
        var settingsDebugOpenQueue: (() -> Unit)? = null
        var conflictsShown = false
        var conflictsBack: (() -> Unit)? = null
        var conflictsOpenDive: ((String) -> Unit)? = null
        var scanShown = false
        var scanBack: (() -> Unit)? = null

        @Composable
        override fun instance() {
            instanceShown = true
            Text("instance")
        }

        @Composable
        override fun signIn() {
            signInShown = true
            Text("signin")
        }

        @Composable
        override fun home(onOpenDive: (String) -> Unit, onShowAll: () -> Unit) {
            homeShown = true
            homeOpenDive = onOpenDive
            homeShowAll = onShowAll
            Text("home")
        }

        @Composable
        override fun logbook(
            focusDiveId: String?,
            focusPosition: Int?,
            onFocusHandled: () -> Unit,
            onOpenDive: (String) -> Unit,
        ) {
            logbookFocus = focusDiveId
            logbookFocusPosition = focusPosition
            logbookFocusHandled = onFocusHandled
            logbookOpenDive = onOpenDive
            Text("logbook")
        }

        @Composable
        override fun dive(id: String, onBack: () -> Unit, onOpenDive: (String) -> Unit, onEdit: (String) -> Unit) {
            diveId = id
            diveBack = onBack
            diveOpenDive = onOpenDive
            diveEdit = onEdit
            Text("dive:$id")
        }

        @Composable
        override fun diveEdit(id: String, onBack: () -> Unit, onSaved: () -> Unit) {
            diveEditId = id
            diveEditBack = onBack
            diveEditSaved = onSaved
            Text("dive edit:$id")
        }

        @Composable
        override fun tools(
            page: ToolPage,
            onPage: (ToolPage) -> Unit,
            onOpenDive: (String) -> Unit,
        ) {
            toolsPage = page
            toolsOnPage = onPage
            toolsOpenDive = onOpenDive
            Text("tools:${page.name}")
        }

        @Composable
        override fun places() {
            placesShown = true
            Text("places")
        }

        @Composable
        override fun gear() {
            gearShown = true
            Text("gear")
        }

        @Composable
        override fun settings(onBack: () -> Unit, onOpenDebug: () -> Unit, onOpenScan: () -> Unit) {
            settingsShown = true
            settingsBack = onBack
            settingsOpenDebug = onOpenDebug
            settingsOpenScan = onOpenScan
            Text("settings")
        }

        @Composable
        override fun scan(onBack: () -> Unit) {
            scanShown = true
            scanBack = onBack
            Text("scan")
        }

        @Composable
        override fun settingsDebug(owner: ViewModelStoreOwner, onBack: () -> Unit, onOpenQueue: () -> Unit) {
            settingsDebugShown = true
            settingsDebugBack = onBack
            settingsDebugOpenQueue = onOpenQueue
            Text("settings debug")
        }

        @Composable
        override fun conflicts(onBack: () -> Unit, onOpenDive: (String) -> Unit) {
            conflictsShown = true
            conflictsBack = onBack
            conflictsOpenDive = onOpenDive
            Text("conflicts")
        }
    }
}
