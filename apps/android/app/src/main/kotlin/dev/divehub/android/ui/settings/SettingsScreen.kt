package dev.divehub.android.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.Dialog
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.KitSpinner
import dev.divehub.android.ui.components.ListRowFrame
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.android.ui.successColor
import java.util.Locale

private val SettingsGutter = 14.dp
private val TileListVerticalInset = 2.dp
private val RowIcon = 22.dp
private val RowChevron = 18.dp
private val StatusIcon = 16.dp
private val StatusGap = 6.dp
private val RadioSize = 22.dp
private val RadioDot = 10.dp

private val GroupHeadingStyle: TextStyle = DiveHubText.meta.copy(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

/**
 * The settings route: the account name and e-mail and the app version come from the session and the build, the rest
 * from the view model. [onChangeInstance] must sign out and wipe before the destination asks for a new instance. The
 * Debug details live one tap away in [SettingsDebugRoute] (FAH-343).
 */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    email: String?,
    versionName: String,
    versionCode: Int,
    onChangeInstance: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDebug: () -> Unit,
    onBack: (() -> Unit)? = null,
    name: String? = null,
    showScan: Boolean = false,
    onOpenScan: () -> Unit = {},
    onSetPollingInterval: (Int) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        email = email,
        name = name,
        versionName = versionName,
        versionCode = versionCode,
        onBack = onBack,
        onChangeInstance = onChangeInstance,
        onSyncNow = viewModel::syncNow,
        onSignOut = onSignOut,
        onOpenDebug = onOpenDebug,
        showScan = showScan,
        onOpenScan = onOpenScan,
        onSetPollingInterval = onSetPollingInterval,
    )
}

/**
 * The settings page rebuilt from the kit (FAH-776, F2 frames A-22 to A-22e): a pushed page with the kit top bar,
 * grouped tiles of settings rows (icon, title, subtitle, chevron) and the two-line connection state. Its dialogs are
 * the kit [Dialog]: polling cadences, change instance, sign out and the scrolling open-source licences list.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    email: String?,
    versionName: String,
    versionCode: Int,
    onChangeInstance: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDebug: () -> Unit,
    name: String? = null,
    showScan: Boolean = false,
    onOpenScan: () -> Unit = {},
    onSetPollingInterval: (Int) -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var confirmingChangeInstance by rememberSaveable { mutableStateOf(false) }
    var confirmingSignOut by rememberSaveable { mutableStateOf(false) }
    var showingLicenses by rememberSaveable { mutableStateOf(false) }
    var choosingPollingInterval by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val license = remember {
        // Every bundled library that asks to be named, with its own heading; the font first, as before (FAH-359).
        listOf(
            R.string.settings_licenses_poppins to "licenses/Poppins-OFL.txt",
            R.string.settings_licenses_lucide to "licenses/Lucide-ISC.txt",
            R.string.settings_licenses_ibm_plex_sans to "licenses/IBM-Plex-Sans-OFL.txt",
            R.string.settings_licenses_zxing to "licenses/ZXing-Apache-2.0.txt",
        ).joinToString("\n\n") { (title, path) ->
            context.getString(title) + "\n\n" + runCatching {
                context.assets.open(path).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
    }
    val account = listOfNotNull(name?.takeIf { it.isNotBlank() }, email).joinToString(" · ")
    val offlineOrNever = !state.connected && (state.offline || state.syncedAt == null)

    Scaffold(
        modifier = modifier,
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("settings_scroll")
                .padding(
                    start = SettingsGutter,
                    end = SettingsGutter,
                    top = Spacing.s2,
                    bottom = Spacing.s5 - TileListVerticalInset,
                ),
        ) {
            SettingsGroup(R.string.settings_section_connection) {
                SettingsTileRow(
                    icon = R.drawable.ic_globe,
                    title = stringResource(R.string.settings_instance),
                    subtitle = state.instanceUrl,
                    onClick = { confirmingChangeInstance = true },
                    showChevron = true,
                ) {
                    ConnectionStatus(connected = state.connected, offline = state.offline, syncedAt = state.syncedAt)
                }
                SettingsTileRow(
                    icon = R.drawable.ic_refresh_cw,
                    title = stringResource(R.string.settings_sync_now),
                    onClick = onSyncNow,
                    enabled = !state.syncing && !offlineOrNever,
                    dimmed = offlineOrNever,
                    disabledReason = if (offlineOrNever) stringResource(R.string.settings_sync_needs) else null,
                    showTopDivider = true,
                ) {
                    if (state.syncing) {
                        val syncing = stringResource(R.string.settings_syncing)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StatusGap),
                        ) {
                            KitSpinner(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = syncing,
                            )
                            Text(
                                syncing,
                                style = DiveHubText.meta,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                SettingsTileRow(
                    icon = R.drawable.ic_clock,
                    title = stringResource(R.string.settings_polling_interval),
                    subtitle = stringResource(R.string.settings_polling_interval_value, state.pollingIntervalMinutes),
                    onClick = { choosingPollingInterval = true },
                    showChevron = true,
                    showTopDivider = true,
                    modifier = Modifier.testTag("settings_polling_interval_row"),
                )
            }

            if (showScan) {
                Spacer(Modifier.height(Spacing.s4))
                SettingsGroup(R.string.settings_section_logbook) {
                    SettingsTileRow(
                        icon = R.drawable.ic_qr_code,
                        title = stringResource(R.string.settings_scan),
                        subtitle = stringResource(R.string.settings_scan_summary),
                        onClick = onOpenScan,
                        showChevron = true,
                        modifier = Modifier.testTag("settings_scan_row"),
                    )
                }
            }

            Spacer(Modifier.height(Spacing.s4))
            SettingsGroup(R.string.settings_section_account) {
                SettingsTileRow(
                    icon = R.drawable.ic_user,
                    title = stringResource(R.string.settings_signed_in_as),
                    subtitle = account.takeIf { it.isNotEmpty() },
                )
                SettingsTileRow(
                    icon = R.drawable.ic_log_out,
                    title = stringResource(R.string.sign_out),
                    onClick = { confirmingSignOut = true },
                    showTopDivider = true,
                )
            }

            Spacer(Modifier.height(Spacing.s4))
            SettingsGroup(R.string.settings_section_about) {
                SettingsTileRow(
                    icon = R.drawable.ic_info,
                    title = stringResource(R.string.settings_version),
                    subtitle = stringResource(R.string.settings_version_value, versionName, versionCode),
                )
                SettingsTileRow(
                    icon = R.drawable.ic_file_text,
                    title = stringResource(R.string.settings_licenses),
                    subtitle = stringResource(R.string.settings_licenses_summary),
                    onClick = { showingLicenses = true },
                    showChevron = true,
                    showTopDivider = true,
                )
                SettingsTileRow(
                    icon = R.drawable.ic_bug,
                    title = stringResource(R.string.settings_section_debug),
                    subtitle = stringResource(R.string.settings_debug_summary),
                    onClick = onOpenDebug,
                    showChevron = true,
                    showTopDivider = true,
                    modifier = Modifier.testTag("settings_debug_row"),
                )
            }
        }
    }

    if (confirmingChangeInstance) {
        Dialog(
            title = stringResource(R.string.settings_change_instance_title),
            body = stringResource(R.string.settings_change_instance_body),
            onDismissRequest = { confirmingChangeInstance = false },
            dismissText = stringResource(R.string.settings_cancel),
            confirmText = stringResource(R.string.instance_change),
            onConfirm = {
                confirmingChangeInstance = false
                onChangeInstance()
            },
            confirmVariant = ButtonVariant.Danger,
        )
    }

    if (confirmingSignOut) {
        Dialog(
            title = stringResource(R.string.settings_sign_out_title),
            body = stringResource(R.string.settings_sign_out_body),
            onDismissRequest = { confirmingSignOut = false },
            dismissText = stringResource(R.string.settings_cancel),
            confirmText = stringResource(R.string.sign_out),
            onConfirm = {
                confirmingSignOut = false
                onSignOut()
            },
            confirmVariant = ButtonVariant.Danger,
        )
    }

    if (showingLicenses) {
        Dialog(
            title = stringResource(R.string.settings_licenses_title),
            body = license,
            onDismissRequest = { showingLicenses = false },
            confirmText = stringResource(R.string.settings_close),
            onConfirm = { showingLicenses = false },
            confirmVariant = ButtonVariant.Quiet,
        )
    }

    if (choosingPollingInterval) {
        Dialog(
            title = stringResource(R.string.settings_polling_interval_title),
            body = stringResource(R.string.settings_polling_interval_body),
            onDismissRequest = { choosingPollingInterval = false },
            confirmText = stringResource(R.string.settings_close),
            onConfirm = { choosingPollingInterval = false },
            confirmVariant = ButtonVariant.Quiet,
        ) {
            Column(Modifier.selectableGroup()) {
                POLLING_INTERVALS.forEach { minutes ->
                    RadioOption(
                        label = stringResource(R.string.settings_polling_interval_option, minutes),
                        selected = state.pollingIntervalMinutes == minutes,
                        onClick = {
                            choosingPollingInterval = false
                            onSetPollingInterval(minutes)
                        },
                        modifier = Modifier.testTag("settings_polling_option_$minutes"),
                    )
                }
            }
        }
    }
}

/** The cadences offered in the dialog; 15 is WorkManager's floor, 60 the low-battery option on FCM-less instances. */
private val POLLING_INTERVALS = listOf(15, 30, 60)

@Composable
private fun SettingsGroup(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Text(
        stringResource(title),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.s1, end = Spacing.s1, top = Spacing.s3, bottom = Spacing.s2)
            .semantics { heading() },
        style = GroupHeadingStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SettingsTile(content = content)
}

/** The list tile surface from the kit (row 5) with the F2 frame's compact 2 dp top and bottom inset. */
@Composable
private fun SettingsTile(content: @Composable ColumnScope.() -> Unit) {
    val shadow = DiveHubColors.tileShadow
    val shape = RoundedCornerShape(Radius.tile)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = shadow.elevation,
                shape = shape,
                clip = false,
                ambientColor = shadow.ambient,
                spotColor = shadow.spot,
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface, shape)
            .drawWithContent {
                drawContent()
                if (shadow.insetHighlight != Color.Transparent) {
                    val stroke = 1.dp.toPx()
                    val inset = stroke / 2f
                    drawRoundRect(
                        color = shadow.insetHighlight,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(
                            (Radius.tile.toPx() - inset).coerceAtLeast(0f),
                            (Radius.tile.toPx() - inset).coerceAtLeast(0f),
                        ),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .padding(horizontal = Spacing.s4, vertical = TileListVerticalInset),
        content = content,
    )
}

/**
 * A settings row from F2 (kit row 12): 22 dp leading icon, title and subtitle, optional chevron. A row with
 * [onClick] is one button target; disabled rows keep the `dis-fg` tone and show [disabledReason]. [content] adds a
 * row's status line (the connection state, or the syncing spinner) under the subtitle.
 */
@Composable
private fun SettingsTileRow(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    dimmed: Boolean = !enabled,
    disabledReason: String? = null,
    showChevron: Boolean = false,
    showTopDivider: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val titleColor = if (dimmed) DiveHubColors.disabledFg else MaterialTheme.colorScheme.onSurface
    val iconTint = if (dimmed) DiveHubColors.disabledFg else MaterialTheme.colorScheme.onSurfaceVariant
    ListRowFrame(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        showTopDivider = showTopDivider,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiveHubIcon(
                icon = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(RowIcon),
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = DiveHubText.label, color = titleColor)
                subtitle?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!enabled && disabledReason != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(disabledReason, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                content?.invoke(this)
            }
            if (showChevron) {
                DiveHubIcon(
                    R.drawable.ic_chevron_right,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(RowChevron),
                )
            }
        }
    }
}

/**
 * The instance row's permanent connection state (FAH-342, FAH-420), drawn from the F2 frame: a 16 dp icon whose shape
 * says the level (circle-check for Connected, cloud-off for Offline, clock for Polling) and the text beside it. Only
 * the stream and the sync state count; a reachable network is not evidence.
 */
@Composable
internal fun ConnectionStatus(connected: Boolean, offline: Boolean, syncedAt: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.sync_date_pattern)
    val text = when {
        connected -> stringResource(R.string.settings_connection_connected)
        syncedAt == null -> stringResource(R.string.settings_connection_never)
        offline -> stringResource(
            R.string.settings_connection_offline,
            formatSyncTime(syncedAt, locale, pattern),
        )
        else -> stringResource(
            R.string.settings_connection_polling,
            formatSyncTime(syncedAt, locale, pattern),
        )
    }
    val icon = when {
        connected -> R.drawable.ic_circle_check
        syncedAt == null || offline -> R.drawable.ic_cloud_off
        else -> R.drawable.ic_clock
    }
    val tint = if (connected) successColor() else DiveHubColors.info
    Row(
        modifier = modifier
            .padding(top = 2.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(StatusGap),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(StatusIcon),
        )
        Text(
            text,
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One 48 dp radio row of the polling picker: the frame's 22 dp ring with a 10 dp accent dot when selected. */
@Composable
private fun RadioOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val sourceFocused by interactions.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    val accent = MaterialTheme.colorScheme.primary
    val border = MaterialTheme.colorScheme.outline
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged { nativeFocused = it.isFocused }
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                val radius = Radius.control.toPx()
                if (pressed) {
                    drawRoundRect(
                        color = pressColor,
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
                if (focused) {
                    val stroke = 2.dp.toPx()
                    val center = 2.dp.toPx() + stroke / 2f
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-center, -center),
                        size = Size(size.width + center * 2, size.height + center * 2),
                        cornerRadius = CornerRadius(radius + center, radius + center),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .padding(vertical = Spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(RadioSize)
                .border(2.dp, if (selected) accent else border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(RadioDot)
                        .background(accent, CircleShape),
                )
            }
        }
        Text(
            label,
            style = DiveHubText.body.copy(fontSize = 15.sp, lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
