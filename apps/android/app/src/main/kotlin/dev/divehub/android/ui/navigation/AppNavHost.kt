package dev.divehub.android.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelStoreOwner
import androidx.navigation.NavController
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.createGraph
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import dev.divehub.android.ui.UiState
import dev.divehub.android.ui.tools.ToolPage
import dev.divehub.shared.diagnostics.DiagnosticCapture
import dev.divehub.shared.diagnostics.DiagnosticLevel

/** The Dive the logbook should scroll to when the User leaves it; ADR 0042 keeps the list where the Dive was. */
internal const val LOGBOOK_DIVE_KEY = "logbook_dive"

/** The Dive's 1-based position in the list; the paged fallback turns it back into a page (ADR 0042). */
internal const val LOGBOOK_POSITION_KEY = "logbook_position"

/**
 * The screens the shell draws for each destination (ADR 0079). `DiveHubApp` binds them to the real screens; tests bind
 * stubs so the graph and its back stack can be exercised without a session or a store.
 */
internal interface AppScreens {
    @Composable
    fun instance()

    @Composable
    fun signIn()

    @Composable
    fun home(onOpenDive: (String) -> Unit, onShowAll: () -> Unit)

    @Composable
    fun logbook(
        focusDiveId: String?,
        focusPosition: Int?,
        onFocusHandled: () -> Unit,
        onOpenDive: (String) -> Unit,
    )

    @Composable
    fun dive(id: String, onBack: () -> Unit, onOpenDive: (String) -> Unit, onEdit: (String) -> Unit)

    @Composable
    fun diveEdit(id: String, onBack: () -> Unit, onSaved: () -> Unit)

    @Composable
    fun tools(page: ToolPage, onPage: (ToolPage) -> Unit, onOpenDive: (String) -> Unit)

    @Composable
    fun places()

    @Composable
    fun gear()

    @Composable
    fun settings(onBack: () -> Unit, onOpenDebug: () -> Unit, onOpenScan: () -> Unit)

    @Composable
    fun settingsDebug(owner: ViewModelStoreOwner, onBack: () -> Unit, onOpenQueue: () -> Unit)

    @Composable
    fun conflicts(onBack: () -> Unit, onOpenDive: (String) -> Unit)

    @Composable
    fun scan(onBack: () -> Unit)
}

/**
 * The signed-in/out graph (ADR 0079): `instance` and `signin` at the root, the `main` nested graph with `home` as
 * its start destination, `home`, `logbook`, `tools`, `places` and `gear` as the five shipped bar places on the
 * five-capable bar (Q10), `dive/{id}` above any of them and `settings` pushed from the account menu,
 * with `settings/debug` above settings. Every shipped tab is reachable directly from Home; a Dive is pushed above its
 * origin, not into the bar, and Settings hides the bar.
 */
@Composable
internal fun AppNavHost(
    navController: NavHostController,
    screens: AppScreens,
    destination: Any?,
    diveId: () -> String?,
    divePosition: () -> Int?,
    gearDueCount: Int? = null,
    diagnostics: DiagnosticCapture? = null,
    modifier: Modifier = Modifier,
) {
    // NavHost remembers its graph: rebuild it only when the controller changes, never for a recomposition. The latest
    // screens and callbacks are read through State so a state change updates the content without resetting the stack.
    val currentScreens = rememberUpdatedState(screens)
    val currentDiveId = rememberUpdatedState(diveId)
    val currentDivePosition = rememberUpdatedState(divePosition)
    val currentGearDueCount = rememberUpdatedState(gearDueCount)
    // The onboarding routes first boot the graph while the session is still loading (destination null) and stay the
    // current route for one composition after the session resolves; only compose each when the session asks for it.
    val requestedDestination = rememberUpdatedState(destination)
    val graph = remember(navController) {
        navController.createGraph(startDestination = InstanceRoute) {
            composable<InstanceRoute> {
                if (requestedDestination.value == InstanceRoute) currentScreens.value.instance()
            }
            composable<SignInRoute> {
                if (requestedDestination.value == SignInRoute) currentScreens.value.signIn()
            }
            navigation<MainRoute>(startDestination = HomeRoute) {
                composable<HomeRoute> {
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        currentScreens.value.home(
                            onOpenDive = { id -> navController.navigate(DiveRoute(id)) { launchSingleTop = true } },
                            onShowAll = { navController.navigate(LogbookRoute) { launchSingleTop = true } },
                        )
                    }
                }
                composable<LogbookRoute> { entry ->
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        val focusDive by entry.savedStateHandle
                            .getStateFlow<String?>(LOGBOOK_DIVE_KEY, null)
                            .collectAsState()
                        val focusPosition by entry.savedStateHandle
                            .getStateFlow<Int?>(LOGBOOK_POSITION_KEY, null)
                            .collectAsState()
                        currentScreens.value.logbook(
                            focusDiveId = focusDive,
                            focusPosition = focusPosition,
                            onFocusHandled = {
                                entry.savedStateHandle[LOGBOOK_DIVE_KEY] = null
                                entry.savedStateHandle[LOGBOOK_POSITION_KEY] = null
                            },
                            onOpenDive = { id -> navController.navigate(DiveRoute(id)) { launchSingleTop = true } },
                        )
                    }
                }
                // A Dive to Dive step is one screen changing content, not a destination change: the default fade
                // would show the app's near-black surface between the two dives (FAH-421).
                composable<DiveRoute>(
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None },
                ) { entry ->
                    MainShell(
                        navController,
                        gearDueCount = currentGearDueCount.value,
                        // Leaving the Dive for the Logbook tab focuses its row too, as back does.
                        onLeaveDive = {
                            navController.leaveDiveForLogbook(currentDiveId.value(), currentDivePosition.value())
                        },
                    ) {
                        val route = entry.toRoute<DiveRoute>()
                        // ADR 0042: stepping to a neighbour moves the Dive; back still returns to that Dive's row.
                        val onBack: () -> Unit = {
                            navController.leaveDiveForLogbook(currentDiveId.value(), currentDivePosition.value())
                            navController.popBackStack()
                        }
                        BackHandler(onBack = onBack)
                        currentScreens.value.dive(
                            id = route.id,
                            onBack = onBack,
                            onOpenDive = { id ->
                                if (id != route.id) {
                                    navController.navigate(DiveRoute(id)) {
                                        popUpTo<DiveRoute> { inclusive = true }
                                    }
                                }
                            },
                            onEdit = { id -> navController.navigate(DiveEditRoute(id)) { launchSingleTop = true } },
                        )
                    }
                }
                composable<DiveEditRoute> { entry ->
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        val route = entry.toRoute<DiveEditRoute>()
                        currentScreens.value.diveEdit(
                            id = route.id,
                            onBack = { navController.popBackStack() },
                            onSaved = { navController.popBackStack() },
                        )
                    }
                }
                composable<ToolsRoute> { entry ->
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        val route = entry.toRoute<ToolsRoute>()
                        currentScreens.value.tools(
                            page = route.page,
                            onPage = { page ->
                                when {
                                    page == route.page -> Unit
                                    page == ToolPage.Index -> {
                                        navController.popBackStack(ToolsRoute(), inclusive = false)
                                    }
                                    else -> navController.navigate(ToolsRoute(page))
                                }
                            },
                            onOpenDive = { id -> navController.navigate(DiveRoute(id)) { launchSingleTop = true } },
                        )
                    }
                }
                composable<PlacesRoute> {
                    MainShell(navController, gearDueCount = currentGearDueCount.value) { currentScreens.value.places() }
                }
                composable<GearRoute> {
                    MainShell(navController, gearDueCount = currentGearDueCount.value) { currentScreens.value.gear() }
                }
                composable<SettingsRoute> {
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        currentScreens.value.settings(
                            onBack = { navController.popBackStack() },
                            onOpenDebug = {
                                navController.navigate(SettingsDebugRoute) { launchSingleTop = true }
                            },
                            onOpenScan = {
                                navController.navigate(ScanRoute) { launchSingleTop = true }
                            },
                        )
                    }
                }
                composable<ScanRoute> {
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        currentScreens.value.scan(onBack = { navController.popBackStack() })
                    }
                }
                composable<SettingsDebugRoute> {
                    // The Debug screen shares the settings entry's view model: it only ever sits above that entry,
                    // which owns the state both screens read (FAH-343).
                    val owner = remember { navController.getBackStackEntry<SettingsRoute>() }
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        currentScreens.value.settingsDebug(
                            owner = owner,
                            onBack = { navController.popBackStack() },
                            onOpenQueue = { navController.navigate(ConflictsRoute) { launchSingleTop = true } },
                        )
                    }
                }
                // The queue screen sits above whatever showed the pending line (logbook or a Dive); the bar keeps the
                // tab that opened it selected because the tab is read from the whole back stack.
                composable<ConflictsRoute> {
                    MainShell(navController, gearDueCount = currentGearDueCount.value) {
                        currentScreens.value.conflicts(
                            onBack = { navController.popBackStack() },
                            onOpenDive = { id ->
                                navController.navigate(DiveRoute(id)) { launchSingleTop = true }
                            },
                        )
                    }
                }
            }
        }
    }
    // The stack restored before any tap, so a wrong one is visible in the export (FAH-1012).
    LaunchedEffect(Unit) { diagnostics?.recordStartStack(navController.backStackNames()) }
    // The session state decides the top-level destination; Navigation only renders it (ADR 0079). A null destination
    // (loading, or the update gate) leaves the restored back stack alone.
    LaunchedEffect(destination) {
        if (destination != null && !navController.isShowing(destination)) {
            navController.navigate(destination) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    CompositionLocalProvider(LocalBarTapLog provides diagnostics) {
        NavHost(navController = navController, graph = graph, modifier = modifier)
    }
}

/** Where a bar tap and its resulting back stack are written (FAH-989); null in tests that do not read the log. */
private val LocalBarTapLog = staticCompositionLocalOf<DiagnosticCapture?> { null }

/** Diagnostics code of a bar tap entry in the Settings > Debug export. */
internal const val BAR_TAP_CODE = "nav.bar_tap"

/**
 * The signed-in shell around a `main` destination (ADR 0079 D2). The bottom bar keeps the tab that opened the current
 * screen selected, so it stays on a Dive; instance and sign-in never enter this shell.
 */
@Composable
private fun MainShell(
    navController: NavHostController,
    gearDueCount: Int? = null,
    onLeaveDive: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val backStack by navController.currentBackStack.collectAsState()
    val activeTabIndex = backStack.indexOfLast { tabOf(it.destination) != null }
    val settingsIndex = backStack.indexOfFirst { it.destination.hasRoute(SettingsRoute::class) }
    val settingsPushed = settingsIndex >= 0 && settingsIndex > activeTabIndex
    val selectedTab = backStack.owningTab()
    val barTapLog = LocalBarTapLog.current
    Scaffold(
        // The screens draw their own insets; the scaffold only makes room for the bar it draws.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!settingsPushed && selectedTab != null) {
                DiveHubBottomBar(
                    selected = selectedTab,
                    onSelect = { tab ->
                        val before = navController.backStackNames()
                        navController.navigateToTab(tab, onLeaveDive)
                        barTapLog?.recordBarTap(
                            tab,
                            before,
                            navController.backStackNames(),
                            landedOn = navController.currentBackStack.value.owningTab(),
                        )
                    },
                    gearDueCount = gearDueCount,
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) { content() }
    }
}

/** The tab that owns this stack: the nearest tab destination at or below the top. */
private fun List<NavBackStackEntry>.owningTab(): AppTab? = asReversed().firstNotNullOfOrNull { tabOf(it.destination) }

/** Route names of the back stack, oldest first: the route pattern's class name, never an id or other argument. */
private fun NavController.backStackNames(): List<String> = currentBackStack.value.mapNotNull { entry ->
    entry.destination.route?.substringBefore('/')?.substringBefore('?')?.substringAfterLast('.')
        ?.takeIf { it.endsWith("Route") && it != "MainRoute" }?.removeSuffix("Route")
}

/** Diagnostics code of the entry holding the back stack restored at app start (FAH-1012). */
internal const val START_STACK_CODE = "nav.start_stack"

/** Diagnostics code of a bar tap that landed somewhere unexpected, also written to the shared log (FAH-1012). */
internal const val SUSPICIOUS_LANDING_CODE = "nav.suspicious_landing"

internal fun DiagnosticCapture.recordStartStack(stack: List<String>) {
    recordTrail(
        code = START_STACK_CODE,
        message = "Start stack: ${stack.joinToString(" > ")}",
        context = mapOf("stack" to stack.joinToString(">")),
        oncePerProcess = true,
    )
}

/**
 * A bar tap goes to the navigation trail's own ring with the stack before and after (FAH-989, FAH-1012), so a routine
 * tap never evicts an error entry. A tap whose restored stack belongs to another tab or to none also goes to the
 * shared log once, as does a Home tap that leaves more than Home on the stack. [landedOn] is the tab owning the
 * stack (the nearest tab destination at or below the top), so `Home > Logbook > Dive` belongs to Logbook.
 */
internal fun DiagnosticCapture.recordBarTap(tab: AppTab, before: List<String>, after: List<String>, landedOn: AppTab?) {
    val message = "Bar tap ${tab.name}: ${before.joinToString(" > ")} -> ${after.joinToString(" > ")}"
    val context = mapOf("tab" to tab.name, "before" to before.joinToString(">"), "after" to after.joinToString(">"))
    recordTrail(code = BAR_TAP_CODE, message = message, context = context)
    if (landedOn != tab || (tab == AppTab.Home && after != listOf("Home"))) {
        record(DiagnosticLevel.WARN, SUSPICIOUS_LANDING_CODE, message, context)
    }
}

/** The bottom bar's place for [destination], or null outside the top-level signed-in screens. */
private fun tabOf(destination: NavDestination): AppTab? = when {
    destination.hasRoute(HomeRoute::class) -> AppTab.Home
    destination.hasRoute(LogbookRoute::class) -> AppTab.Logbook
    destination.hasRoute(ToolsRoute::class) -> AppTab.Plan
    destination.hasRoute(PlacesRoute::class) -> AppTab.Places
    destination.hasRoute(GearRoute::class) -> AppTab.Gear
    else -> null
}

/**
 * Put the Dive's id and position into the logbook entry below it before leaving, so the list scrolls back to its row
 * (or, with a server-answered filter, pages to it) (ADR 0042). Only a Dive opened from the logbook has such an entry;
 * one opened from a tool keeps its tool page.
 */
private fun NavController.leaveDiveForLogbook(diveId: String?, position: Int?) {
    val previous = previousBackStackEntry
    if (previous?.destination?.hasRoute(LogbookRoute::class) == true) {
        diveId?.let { previous.savedStateHandle[LOGBOOK_DIVE_KEY] = it }
        position?.let { previous.savedStateHandle[LOGBOOK_POSITION_KEY] = it }
    }
}

/**
 * A bottom-bar switch saves the tab being left and returns to the tab's root, so a return restores its scroll
 * position and every tab sits above Home (the start destination; ADR 0079 amendment 2026-12-23): back from a tab
 * returns to Home and back from Home leaves the app instead of showing sign-in.
 */
private fun NavHostController.navigateToTab(tab: AppTab, onLeaveDive: () -> Unit = {}) {
    val active = currentBackStack.value.asReversed().firstNotNullOfOrNull { tabOf(it.destination) }
    if (tab == active) {
        // Reselecting a place returns to its root: pop what sits above it (a Dive, a tool subpage or the Debug
        // subscreen), never the root itself, so the screen keeps its entry and does not replay its enter transition.
        when (tab) {
            AppTab.Home -> popBackStack(HomeRoute, inclusive = false)
            AppTab.Logbook -> {
                // A Dive's row must reach the list, as it does on the Dive's own back path (ADR 0042).
                if (currentDestination?.hasRoute(DiveRoute::class) == true) onLeaveDive()
                popBackStack(LogbookRoute, inclusive = false)
            }
            AppTab.Plan -> popBackStack(ToolsRoute(), inclusive = false)
            AppTab.Places -> popBackStack(PlacesRoute, inclusive = false)
            AppTab.Gear -> popBackStack(GearRoute, inclusive = false)
        }
        return
    }
    if (tab == AppTab.Home) {
        // Home is the root every tab sits above, so leaving for it is a pop, never a navigate. `navigate(HomeRoute)`
        // with `popUpTo<HomeRoute>` and `restoreState` left a Logbook pushed by "Show all" on screen (FAH-989). The
        // popped tab stack is saved so a return to that tab restores its scroll position.
        if (!popBackStack(HomeRoute, inclusive = false, saveState = true)) {
            navigate(HomeRoute) { popUpTo(graph.id) { inclusive = true } }
        }
        return
    }
    val options: androidx.navigation.NavOptionsBuilder.() -> Unit = {
        popUpTo<HomeRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    when (tab) {
        AppTab.Home -> Unit // popped to above, never navigated to
        AppTab.Logbook -> navigate(LogbookRoute, options)
        AppTab.Plan -> navigate(ToolsRoute(), options)
        AppTab.Places -> navigate(PlacesRoute, options)
        AppTab.Gear -> navigate(GearRoute, options)
    }
}

/**
 * Drop the saved tab stacks when the User changes, so the next person never restores the previous one's screens.
 *
 * This runs after the session is gone, when the current destination is [InstanceRoute] or [SignInRoute] — outside the
 * `main` graph. The filled-route overloads (`clearBackStack(LogbookRoute)`) look the destination up from the current
 * graph and throw `IllegalStateException` there; the [KClass] overloads clear by destination id and work from any
 * destination (FAH-327).
 */
internal fun NavHostController.clearSavedTabStates() {
    clearBackStack(LogbookRoute::class)
    clearBackStack(ToolsRoute::class)
    clearBackStack(PlacesRoute::class)
    clearBackStack(GearRoute::class)
    clearBackStack(SettingsRoute::class)
    clearBackStack(SettingsDebugRoute::class)
}

/**
 * Which top-level destination the session state asks for; null while loading and while the update gate is up, so the
 * graph keeps its restored back stack (ADR 0079). Navigation renders this state; it never owns it.
 */
internal fun sessionDestination(state: UiState): Any? = when {
    state.loading || state.updateRequired -> null
    state.user != null -> MainRoute
    // A build default makes sign-in the first screen (ADR 0090); the address form is the explicit self-hosted path.
    state.showInstanceForm || state.instanceUrl == null -> InstanceRoute
    else -> SignInRoute
}

/** True when the controller already shows [route], including inside the `main` nested graph. */
internal fun NavController.isShowing(route: Any): Boolean =
    currentDestination?.hierarchy?.any { it.hasRoute(route::class) } == true
