package dev.divehub.android.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import dev.divehub.android.AppContainer
import dev.divehub.android.BuildConfig
import dev.divehub.android.R
import dev.divehub.android.notifications.notificationsAllowed
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.KitSpinner
import dev.divehub.android.ui.components.KitSpinnerSize
import dev.divehub.android.ui.components.LocalButtonEndEdge
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.PasswordField
import dev.divehub.android.ui.components.SettingsRow
import dev.divehub.android.ui.components.SettingsTile
import dev.divehub.android.ui.components.TextField
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.dive.DiveDetailRoute
import dev.divehub.android.ui.dive.DiveDetailViewModel
import dev.divehub.android.ui.dive.DiveEditScreenRoute
import dev.divehub.android.ui.dive.DiveEditViewModel
import dev.divehub.android.ui.gear.GearRoute
import dev.divehub.android.ui.gear.GearViewModel
import dev.divehub.android.ui.home.HomeRoute
import dev.divehub.android.ui.home.HomeViewModel
import dev.divehub.android.ui.logbook.LogbookRoute
import dev.divehub.android.ui.logbook.LogbookViewModel
import dev.divehub.android.ui.navigation.AppNavHost
import dev.divehub.android.ui.navigation.ConflictsRoute
import dev.divehub.android.ui.navigation.DiveRoute
import dev.divehub.android.ui.navigation.GearDueCountViewModel
import dev.divehub.android.ui.navigation.SettingsRoute as SettingsDestination
import dev.divehub.android.ui.navigation.AppScreens
import dev.divehub.android.ui.navigation.clearSavedTabStates
import dev.divehub.shared.diagnostics.DiagnosticCapture
import dev.divehub.shared.diagnostics.DiagnosticLevel
import dev.divehub.android.ui.navigation.sessionDestination
import dev.divehub.android.ui.places.PlacesRoute
import dev.divehub.android.ui.places.PlacesViewModel
import dev.divehub.android.ui.scan.ScanRoute as ScanCodeRoute
import dev.divehub.android.ui.scan.ScanViewModel
import dev.divehub.android.ui.settings.SettingsDebugRoute
import dev.divehub.android.ui.settings.SettingsRoute
import dev.divehub.android.ui.settings.SettingsViewModel
import dev.divehub.android.ui.tools.GasPlanViewModel
import dev.divehub.android.ui.tools.LeadEstimateViewModel
import dev.divehub.android.ui.tools.LoadingsViewModel
import dev.divehub.android.ui.tools.ToolPage
import dev.divehub.android.ui.tools.ToolsRoute
import dev.divehub.android.ui.tools.ToolsViewModel
import dev.divehub.android.ui.writes.ConflictsRoute as ConflictsScreenRoute
import dev.divehub.android.ui.writes.LocalWrites
import dev.divehub.android.ui.writes.LocalWritesActions
import dev.divehub.android.ui.writes.WritesActions
import dev.divehub.android.ui.writes.WritesViewModel
import dev.divehub.shared.InstanceUrl
import dev.divehub.shared.ErrorCodes

@Composable
fun DiveHubApp(
    container: AppContainer,
    viewModel: MainViewModel,
    logbook: LogbookViewModel,
    home: HomeViewModel,
    dive: DiveDetailViewModel,
    tools: ToolsViewModel,
    places: PlacesViewModel,
    gear: GearViewModel,
    gearDue: GearDueCountViewModel,
    gasPlan: GasPlanViewModel,
    lead: LeadEstimateViewModel,
    loadings: LoadingsViewModel,
    writes: WritesViewModel,
    scan: ScanViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val writesState by writes.state.collectAsStateWithLifecycle()
    val gearDueCount by gearDue.dueCount.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    // Opens the diagnostics store on the first bar tap, not at startup (FAH-989).
    val diagnosticsCapture = remember(container) {
        object : DiagnosticCapture {
            override fun record(
                level: DiagnosticLevel,
                code: String?,
                message: String?,
                context: Map<String, String>,
            ) = container.diagnostics.record(level, code, message, context)

            override fun recordTrail(
                code: String,
                message: String,
                context: Map<String, String>,
                oncePerProcess: Boolean,
            ) = container.diagnostics.recordTrail(code, message, context, oncePerProcess)
        }
    }
    val context = LocalContext.current

    // Push is optional (ADR 0085): fetch the instance's public config once its URL is known, ask for the Android 13
    // notification permission after the first sync, and route a notification tap to its Dive once signed in.
    LaunchedEffect(state.instanceUrl) { state.instanceUrl?.let(container::onInstanceKnown) }
    LaunchedEffect(state.user?.id) { state.user?.id?.let(gearDue::start) }
    val permissionRequest by container.notificationPermissionRequest.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        container.onNotificationPermissionResult(granted)
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        container.onNotificationPermissionResult(notificationsAllowed(context))
    }
    LaunchedEffect(permissionRequest) {
        if (permissionRequest && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val pendingDive by container.pendingDive.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDive, state.user?.id) {
        val id = pendingDive ?: return@LaunchedEffect
        if (state.user == null) return@LaunchedEffect
        navController.navigate(DiveRoute(id)) { launchSingleTop = true }
        container.consumePendingDive(id)
    }
    val allowNotifications: () -> Unit = remember(permissionLauncher, notificationSettingsLauncher, context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                notificationSettingsLauncher.launch(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
    }
    val screens = remember(
        container,
        viewModel,
        logbook,
        home,
        dive,
        tools,
        places,
        gear,
        gasPlan,
        lead,
        loadings,
        writes,
        scan,
        allowNotifications,
    ) {
        DiveHubScreens(
            container,
            viewModel,
            logbook,
            home,
            dive,
            tools,
            places,
            gear,
            gasPlan,
            lead,
            loadings,
            writes,
            scan,
            allowNotifications,
        )
    }
    val writeActions = remember(navController, writes) {
        WritesActions(
            onReview = { navController.navigate(ConflictsRoute) { launchSingleTop = true } },
        )
    }
    // A sign-out (or another User) drops the saved screens with the session (client contract §1 Security). Once the
    // restore has resolved (not while loading), it also drops Navigation's saved tab stacks.
    LaunchedEffect(state.user?.id, state.loading) {
        if (state.user == null) {
            logbook.forget()
            home.forget()
            dive.forget()
            tools.forget()
            places.forget()
            gear.forget()
            gearDue.forget()
            gasPlan.forget()
            lead.forget()
            loadings.forget()
            writes.forget()
            scan.forget()
            if (!state.loading) navController.clearSavedTabStates()
        }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalWrites provides writesState,
                LocalWritesActions provides writeActions,
                LocalAccountMenu provides AccountMenuModel(
                    name = state.user?.name,
                    email = state.user?.email,
                    instanceUrl = state.instanceUrl,
                    pendingChanges = writesState.total,
                    onOpenSettings = {
                        navController.navigate(SettingsDestination) { launchSingleTop = true }
                    },
                    onSignOut = viewModel::signOut,
                ),
            ) {
                AppNavHost(
                    navController = navController,
                    screens = screens,
                    destination = sessionDestination(state),
                    // The id and position go together: `diveId` moves to the requested Dive before its page and list
                    // position arrive, and the logbook focus needs the row that is actually on screen (FAH-421 review).
                    diveId = { dive.state.value.dive?.id },
                    divePosition = { dive.state.value.neighbours?.position },
                    gearDueCount = gearDueCount,
                    diagnostics = diagnosticsCapture,
                )
            }
            state.pendingWarning?.let { warning ->
                PendingWarningDialog(
                    warning = warning,
                    onSyncNow = viewModel::syncPendingWarning,
                    onDiscard = {
                        if (warning is PendingChangeWarning.SignIn) {
                            viewModel.discardPendingAndSignIn()
                        } else {
                            viewModel.discardPendingAndLeave()
                        }
                    },
                    onCancel = viewModel::cancelPendingWarning,
                )
            }
            when {
                state.loading -> Gate { LoadingScreen() }
                state.updateRequired -> Gate { UpdateRequiredScreen() }
            }
        }
    }
}

/** The screens bound to the shell; the navigation decisions live in [AppNavHost]. */
private class DiveHubScreens(
    private val container: AppContainer,
    private val viewModel: MainViewModel,
    private val logbook: LogbookViewModel,
    private val home: HomeViewModel,
    private val dive: DiveDetailViewModel,
    private val tools: ToolsViewModel,
    private val places: PlacesViewModel,
    private val gear: GearViewModel,
    private val gasPlan: GasPlanViewModel,
    private val lead: LeadEstimateViewModel,
    private val loadings: LoadingsViewModel,
    private val writes: WritesViewModel,
    private val scan: ScanViewModel,
    private val allowNotifications: () -> Unit,
) : AppScreens {
    @Composable
    override fun instance() {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val error = (state.reachability as? Reachability.Unreachable)?.code
        InstanceForm(
            checking = state.reachability is Reachability.Checking,
            error = error,
            onContinue = viewModel::useInstance,
            // A known default keeps a way back to the cloud sign-in from the self-hosted address form (ADR 0090).
            onUseDefault = if (state.instanceUrl != null) viewModel::cancelInstanceForm else null,
        )
    }

    @Composable
    override fun signIn() {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val instanceUrl = state.instanceUrl ?: return
        val cloudDefault = remember { InstanceUrl.normalize(BuildConfig.DEFAULT_INSTANCE_URL) }
        // The instance line is re-checked whenever this screen is shown, not only when the address was first entered.
        LaunchedEffect(instanceUrl) { viewModel.checkInstance() }
        SignInForm(
            instanceUrl = instanceUrl,
            isDefaultInstance = instanceUrl == cloudDefault,
            busy = state.busy,
            reachability = state.reachability,
            error = state.error,
            onChangeInstance = viewModel::connectToSelfHosted,
            onCheckInstance = viewModel::checkInstance,
            onSignIn = viewModel::signIn,
        )
    }

    @Composable
    override fun home(onOpenDive: (String) -> Unit, onShowAll: () -> Unit) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        HomeRoute(
            viewModel = home,
            logbook = logbook,
            userId = state.user?.id,
            units = state.units,
            onOpenDive = { id ->
                dive.open(id)
                onOpenDive(id)
            },
            onShowAll = onShowAll,
        )
    }

    @Composable
    override fun logbook(
        focusDiveId: String?,
        focusPosition: Int?,
        onFocusHandled: () -> Unit,
        onOpenDive: (String) -> Unit,
    ) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        // One read per User once the session is ready; the list restores its own scroll position.
        LaunchedEffect(state.user?.id) {
            val userId = state.user?.id ?: return@LaunchedEffect
            logbook.start(userId)
        }
        LogbookRoute(
            viewModel = logbook,
            units = state.units,
            onOpenDive = { id, filters ->
                dive.open(id, filters)
                onOpenDive(id)
            },
            focusDiveId = focusDiveId,
            focusPosition = focusPosition,
            onFocusHandled = onFocusHandled,
        )
    }

    @Composable
    override fun places() {
        val state by viewModel.state.collectAsStateWithLifecycle()
        PlacesRoute(viewModel = places, userId = state.user?.id)
    }

    @Composable
    override fun gear() {
        val state by viewModel.state.collectAsStateWithLifecycle()
        GearRoute(viewModel = gear, userId = state.user?.id)
    }

    @Composable
    override fun settings(onBack: () -> Unit, onOpenDebug: () -> Unit, onOpenScan: () -> Unit) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val writeable by container.writeable.collectAsStateWithLifecycle()
        val settings: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
        SettingsRoute(
            viewModel = settings,
            email = state.user?.email,
            name = state.user?.name,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            onChangeInstance = viewModel::signOutAndChangeInstance,
            onSignOut = viewModel::signOut,
            onOpenDebug = onOpenDebug,
            onBack = onBack,
            // An old server has no writes: the scanner can queue them, so its entry appears only when both allow it.
            showScan = BuildConfig.SCANNER_ENABLED && writeable == true,
            onOpenScan = onOpenScan,
            onSetPollingInterval = settings::setPollingInterval,
        )
    }

    @Composable
    override fun scan(onBack: () -> Unit) {
        ScanCodeRoute(viewModel = scan, onBack = onBack)
    }

    @Composable
    override fun settingsDebug(owner: ViewModelStoreOwner, onBack: () -> Unit, onOpenQueue: () -> Unit) {
        val settings: SettingsViewModel = viewModel(
            viewModelStoreOwner = owner,
            factory = SettingsViewModel.factory(container),
        )
        SettingsDebugRoute(
            viewModel = settings,
            onBack = onBack,
            onOpenQueue = onOpenQueue,
            onAllowNotifications = allowNotifications,
        )
    }

    @Composable
    override fun conflicts(onBack: () -> Unit, onOpenDive: (String) -> Unit) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        ConflictsScreenRoute(viewModel = writes, units = state.units, onBack = onBack, onOpenDive = onOpenDive)
    }

    @Composable
    override fun dive(id: String, onBack: () -> Unit, onOpenDive: (String) -> Unit, onEdit: (String) -> Unit) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val diveState by dive.state.collectAsStateWithLifecycle()
        val writeable by container.writeable.collectAsStateWithLifecycle()
        // After process death the id is back from the route but the page was never read in this process. Wait for the
        // session: `open` reaches the API for the Provider names, and the instance URL is only set once restore is done.
        LaunchedEffect(id, state.user?.id) {
            if (state.user != null && dive.state.value.diveId != id) dive.open(id)
        }
        var pendingDive by remember { mutableStateOf<String?>(null) }
        val shownDiveId = diveState.dive?.id
        // A fresh Dive destination composes the pager on its middle page, so moving the route before the page is read
        // would flash the Dive the step left. Move once the page is the target (or its read failed) (FAH-421).
        LaunchedEffect(pendingDive, shownDiveId, diveState.loading) {
            val target = pendingDive ?: return@LaunchedEffect
            if (shownDiveId == target || (shownDiveId == null && !diveState.loading)) {
                pendingDive = null
                onOpenDive(target)
            }
        }
        DiveDetailRoute(
            viewModel = dive,
            units = state.units,
            onBack = onBack,
            onOpenDive = { next ->
                dive.openNeighbour(next)
                pendingDive = next
            },
            // An old server has no writes: the action appears only when both allow it. `null` while the capability
            // probe is still answering, so the top bar reserves the Edit slot and the arrows never move on a switch.
            // The page hides the action while no Dive is shown, and only edits the Dive that was read (FAH-840).
            showEdit = if (BuildConfig.EDIT_DIVE_SCALARS) writeable else false,
            onEdit = { shownDiveId?.let(onEdit) },
        )
    }

    @Composable
    override fun diveEdit(id: String, onBack: () -> Unit, onSaved: () -> Unit) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val edit: DiveEditViewModel = viewModel(
            key = "dive-edit-$id",
            factory = DiveEditViewModel.factory(container),
        )
        LaunchedEffect(id, state.user?.id) {
            if (state.user != null) edit.open(id)
        }
        DiveEditScreenRoute(
            viewModel = edit,
            units = state.units,
            onBack = onBack,
            onSaved = onSaved,
        )
    }

    @Composable
    override fun tools(page: ToolPage, onPage: (ToolPage) -> Unit, onOpenDive: (String) -> Unit) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        ToolsRoute(
            viewModel = tools,
            planViewModel = gasPlan,
            leadViewModel = lead,
            loadingsViewModel = loadings,
            units = state.units,
            page = page,
            onPage = onPage,
            onOpenDive = { id ->
                dive.open(id)
                onOpenDive(id)
            },
        )
    }
}

/** A full-screen gate above the graph: the app is loading, or the server refuses this release. */
@Composable
private fun Gate(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        content()
    }
}

private val LoadingWordmarkStyle: TextStyle = DiveHubText.hero.copy(
    fontSize = 30.sp,
    lineHeight = 34.5.sp,
    letterSpacing = 0.sp,
)
private val LoadingSloganStyle: TextStyle = DiveHubText.bodyStrong.copy(lineHeight = 22.sp)
private val UpdateRequiredTitleStyle: TextStyle = DiveHubText.title.copy(
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = 0.sp,
    fontWeight = FontWeight.Medium,
)

/**
 * The branded loading screen while session restore runs (FAH-315, F6): the Waypoint mark, the wordmark and the
 * slogan on the background, red mark in light and reversed in dark. The wordmark's scale is capped at 1.3×, and
 * the screen carries one hidden busy label for TalkBack instead of putting a description on the mark.
 */
@Composable
internal fun LoadingScreen(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val label = stringResource(R.string.loading)
    val markColor = if (scheme.background.luminance() < 0.5f) scheme.onBackground else scheme.tertiary
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(1.3f))
    Column(
        modifier
            .fillMaxSize()
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
            .padding(Spacing.s6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_splash_mark,
            contentDescription = null,
            tint = markColor,
            modifier = Modifier.size(96.dp),
        )
        Spacer(Modifier.height(Spacing.s5))
        CompositionLocalProvider(LocalDensity provides capped) {
            Text(
                stringResource(R.string.splash_wordmark),
                style = LoadingWordmarkStyle,
                color = scheme.onBackground,
            )
        }
        Spacer(Modifier.height(Spacing.s3))
        Text(
            stringResource(R.string.loading_slogan),
            style = LoadingSloganStyle,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The refresh gate (F6): the brand lockup, what changed and why the app cannot continue, left-aligned and centred. */
@Composable
fun UpdateRequiredScreen(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(Spacing.s5),
        verticalArrangement = Arrangement.Center,
    ) {
        BrandLockup()
        Spacer(Modifier.height(Spacing.s5))
        Text(
            stringResource(R.string.update_required_title),
            modifier = Modifier.semantics { heading() },
            style = UpdateRequiredTitleStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Spacing.s3))
        Text(
            stringResource(R.string.update_required_body),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = DiveHubText.body,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private val OnboardingGutter = 14.dp
private val OnboardingGap = 14.dp
private val FieldGap = 14.dp
private val StatusGap = 6.dp
private val LockupGap = 10.dp
private val LockupIconSize = 26.dp
private val StatusIconSize = 16.dp
private val BackOffset = 8.dp

private val OnboardingTitleStyle: TextStyle = DiveHubText.title.copy(
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = 0.sp,
)
private val OnboardingLeadStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 21.sp)
private val OnboardingNoteStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 18.sp)
private val BrandWordmarkStyle: TextStyle = DiveHubText.bodyStrong.copy(
    fontSize = 15.sp,
    lineHeight = 15.sp,
    fontWeight = FontWeight.SemiBold,
)

@Composable
internal fun InstanceForm(
    checking: Boolean,
    error: String?,
    onContinue: (String) -> Unit,
    onUseDefault: (() -> Unit)? = null,
) {
    var address by remember { mutableStateOf("") }
    val errorMessage = if (error == null) null else stringResource(errorTextRes(error))
    OnboardingPage(onBack = onUseDefault) {
        Text(
            stringResource(R.string.instance_title),
            modifier = Modifier.semantics { heading() },
            style = OnboardingTitleStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(R.string.instance_about),
            style = OnboardingLeadStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Tile {
            TextField(
                value = address,
                onValueChange = { address = it },
                label = stringResource(R.string.instance_label),
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.instance_hint),
                error = errorMessage,
                enabled = !checking,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalButtonEndEdge provides true,
            ) {
                Button(
                    text = stringResource(R.string.instance_continue),
                    onClick = { onContinue(address) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = address.isNotBlank(),
                    pending = checking,
                    disabledReason = stringResource(R.string.instance_continue_reason),
                )
            }
        }
    }
}

@Composable
internal fun SignInForm(
    instanceUrl: String,
    isDefaultInstance: Boolean,
    busy: Boolean,
    reachability: Reachability,
    error: String?,
    onChangeInstance: () -> Unit,
    onCheckInstance: () -> Unit,
    onSignIn: (String, String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val sessionEnded = error == ErrorCodes.SIGN_IN_REQUIRED
    val fieldError = if (error == null || sessionEnded) null else stringResource(errorTextRes(error))
    OnboardingPage {
        Text(
            stringResource(R.string.sign_in_title),
            modifier = Modifier.semantics { heading() },
            style = OnboardingTitleStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (sessionEnded) {
            Notice(
                text = stringResource(R.string.error_sign_in_required),
                level = NoticeLevel.Info,
            )
        }
        SettingsTile {
            InstanceStatusRow(
                instanceUrl = instanceUrl,
                isDefaultInstance = isDefaultInstance,
                reachability = reachability,
                onCheck = onCheckInstance,
            )
            SettingsRow(
                title = stringResource(R.string.instance_self_hosted),
                onClick = onChangeInstance,
                icon = R.drawable.ic_server,
                showChevron = true,
                showTopDivider = true,
            )
        }
        Tile {
            Text(
                stringResource(R.string.sign_in_about),
                style = OnboardingLeadStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(FieldGap)) {
                TextField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.form_email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentType = ContentType.Username },
                    enabled = !busy,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                PasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.form_password),
                    visible = passwordVisible,
                    onToggleVisibility = { passwordVisible = !passwordVisible },
                    modifier = Modifier.fillMaxWidth(),
                    error = fieldError,
                    enabled = !busy,
                )
            }
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalButtonEndEdge provides true,
            ) {
                Button(
                    text = stringResource(R.string.sign_in_submit),
                    onClick = {
                        passwordVisible = false
                        onSignIn(email, password)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = email.isNotBlank() && password.isNotEmpty(),
                    pending = busy,
                    disabledReason = stringResource(R.string.sign_in_submit_reason),
                )
            }
        }
        Text(
            stringResource(R.string.sign_in_no_account),
            modifier = Modifier.padding(horizontal = Spacing.s1),
            style = OnboardingNoteStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OnboardingPage(
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(top = Spacing.s1, bottom = Spacing.s5),
        verticalArrangement = Arrangement.spacedBy(OnboardingGap),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (onBack != null) OnboardingGutter - BackOffset else OnboardingGutter,
                    end = OnboardingGutter,
                )
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
        ) {
            if (onBack != null) {
                TopBarActionButton(
                    icon = R.drawable.ic_chevron_left,
                    label = stringResource(R.string.instance_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    interactions = remember { MutableInteractionSource() },
                    onClick = onBack,
                )
            }
            BrandLockup()
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = OnboardingGutter),
            verticalArrangement = Arrangement.spacedBy(OnboardingGap),
            content = content,
        )
    }
}

@Composable
private fun BrandLockup(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(1.3f))
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(LockupGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_splash_mark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(LockupIconSize),
        )
        CompositionLocalProvider(LocalDensity provides capped) {
            Text(
                stringResource(R.string.splash_wordmark),
                style = BrandWordmarkStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun InstanceStatusRow(
    instanceUrl: String,
    isDefaultInstance: Boolean,
    reachability: Reachability,
    onCheck: () -> Unit,
) {
    SettingsRow(
        title = if (isDefaultInstance) stringResource(R.string.sign_in_destination) else instanceUrl,
        subtitle = if (isDefaultInstance) instanceUrl else null,
        icon = R.drawable.ic_globe,
        showChevron = false,
        trailing = if (reachability is Reachability.Unreachable) {
            {
                Button(
                    text = stringResource(R.string.instance_check_again),
                    onClick = onCheck,
                    variant = ButtonVariant.Quiet,
                    small = true,
                )
            }
        } else {
            null
        },
    ) {
        InstanceStatus(reachability, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun InstanceStatus(reachability: Reachability, modifier: Modifier = Modifier) {
    val label = when (reachability) {
        Reachability.Unknown, Reachability.Checking -> stringResource(R.string.instance_checking)
        Reachability.Reachable -> stringResource(R.string.instance_reachable)
        is Reachability.Unreachable -> stringResource(R.string.instance_unreachable)
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val unreachable = reachability is Reachability.Unreachable
    Row(
        modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(StatusGap),
        verticalAlignment = Alignment.Top,
    ) {
        when (reachability) {
            Reachability.Reachable -> DiveHubIcon(
                icon = R.drawable.ic_circle_check,
                contentDescription = null,
                tint = successColor(),
                modifier = Modifier.size(StatusIconSize),
            )
            is Reachability.Unreachable -> DiveHubIcon(
                icon = R.drawable.ic_triangle_alert,
                contentDescription = null,
                tint = DiveHubColors.warn,
                modifier = Modifier.size(StatusIconSize),
            )
            Reachability.Unknown, Reachability.Checking -> KitSpinner(
                color = muted,
                contentDescription = label,
                size = KitSpinnerSize.Row,
            )
        }
        Text(
            label,
            style = DiveHubText.meta,
            color = if (unreachable) DiveHubColors.warn else muted,
        )
    }
}

private fun errorTextRes(code: String): Int = when (code) {
    ErrorCodes.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
    ErrorCodes.TOO_MANY_ATTEMPTS -> R.string.error_too_many_attempts
    ErrorCodes.USER_DISABLED -> R.string.error_user_disabled
    ErrorCodes.SIGN_IN_REQUIRED -> R.string.error_sign_in_required
    ErrorCodes.INVALID_INSTANCE_URL -> R.string.error_invalid_instance_url
    ErrorCodes.NOT_DIVEHUB -> R.string.error_not_divehub
    ErrorCodes.MISSING_TOKEN -> R.string.error_missing_token
    ErrorCodes.SERVER_ERROR -> R.string.error_server
    MainViewModel.NO_ANSWER -> R.string.error_no_answer
    else -> R.string.error_unknown
}
