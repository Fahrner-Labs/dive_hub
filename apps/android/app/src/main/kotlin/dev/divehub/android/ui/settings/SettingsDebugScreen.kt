package dev.divehub.android.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.ButtonVerticalPadding
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.KitSpinner
import dev.divehub.android.ui.components.KitSpinnerSize
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.SettingsRow
import dev.divehub.android.ui.components.SettingsTile
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.android.ui.successColor
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.diagnostics.DiagnosticEntry
import dev.divehub.shared.diagnostics.ReportProblemResult
import dev.divehub.shared.push.PushDiagnostics
import dev.divehub.shared.push.PushState
import dev.divehub.shared.push.PushStatus
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DebugGutter = 14.dp
private val TileVerticalInset = 2.dp
private val GroupFirstTop = Spacing.s3
private val GroupTop = Spacing.s4 + Spacing.s1
private val StatusIcon = 16.dp
private val StatusGap = 6.dp
private val StatusTopGap = 2.dp
private val EntriesTopPadding = 10.dp
private val EntriesBottomPadding = 12.dp
private val EntriesGap = 2.dp
private val EntryHeaderGap = 2.dp
private val NoticeGap = 14.dp
private val PushActionInset = 34.dp
private val AllowActionLift = ButtonRingSpace + ButtonVerticalPadding
private val StatusSkeletonFraction = 0.9f
private val StatusSkeletonWidthFraction = 0.7f
private val Hairline = Spacing.s1 / 4

private val GroupHeadingStyle: TextStyle = DiveHubText.meta.copy(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

private val EntryHeaderStyle: TextStyle = DiveHubText.meta.copy(fontWeight = FontWeight.Medium)

/**
 * The Debug subscreen (FAH-343, folded out of the settings list): diagnostics status, *Report a problem*, *Share
 * local logs* and the permanent *Sync queue* row (FAH-500). It re-reads the diagnostics capability on each entry,
 * as the settings route used to.
 */
@Composable
fun SettingsDebugRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onAllowNotifications: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.refreshDiagnostics() }
    SettingsDebugScreen(
        diagnostics = state.diagnostics,
        push = state.push,
        queue = state.queue,
        onBack = onBack,
        onReportProblem = viewModel::reportProblem,
        onOpenQueue = onOpenQueue,
        onShareLogs = {
            viewModel.shareLogs { ndjson ->
                // The export can hold 200 entries: write the file off the main thread, then only the chooser runs here.
                scope.launch {
                    val chooser = withContext(Dispatchers.IO) { logShareChooser(context, ndjson) }
                    context.startActivity(chooser)
                }
            }
        },
        onAllowNotifications = onAllowNotifications,
    )
}

/**
 * The diagnostics detail screen (FAH-318, ADR 0080 D1), rebuilt from the F7 frame (FAH-770): three grouped tiles of
 * kit `SettingsRow`s under sentence-case headings (Diagnostics, Sync and push, Report and share), a Lucide level shape
 * on every status line, the latest captured entries under the diagnostics row, the report result as a kit `Notice`,
 * and the quiet *Allow notifications* action under the push row while the permission is missing. It only draws
 * [diagnostics], [push] and [queue]; the capture layer and the upload live in `:shared` (FAH-321).
 */
@Composable
fun SettingsDebugScreen(
    diagnostics: SettingsDiagnosticsState,
    queue: SettingsQueueState,
    onBack: () -> Unit,
    onReportProblem: () -> Unit,
    onOpenQueue: () -> Unit,
    onShareLogs: () -> Unit,
    onAllowNotifications: () -> Unit,
    push: PushStatus = PushStatus(),
    modifier: Modifier = Modifier,
) {
    val hasResult = diagnostics.reportResult != null
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.settings_section_debug),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("settings_debug_scroll")
                .padding(
                    start = DebugGutter,
                    end = DebugGutter,
                    top = Spacing.s2,
                    // The tile's 2 dp bottom inset plus this keeps the last row 24 dp above the edge (FAH-424).
                    bottom = if (hasResult) Spacing.s5 else Spacing.s5 - TileVerticalInset,
                ),
        ) {
            DebugGroup(stringResource(R.string.settings_debug_diagnostics), first = true) {
                DiagnosticsContent(diagnostics)
            }
            DebugGroup(stringResource(R.string.settings_debug_group_sync_push)) {
                SyncQueueRow(queue, onOpenQueue)
                PushSection(push, onAllowNotifications)
            }
            DebugGroup(stringResource(R.string.settings_debug_group_report_share)) {
                ReportRow(diagnostics, onReportProblem)
                ShareRow(diagnostics, onShareLogs)
            }
            diagnostics.reportResult?.let { ReportResultNotice(it) }
        }
    }
}

@Composable
private fun DebugGroup(
    title: String,
    first: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Text(
        title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Spacing.s1,
                end = Spacing.s1,
                top = if (first) GroupFirstTop else GroupTop,
                bottom = Spacing.s2,
            )
            .semantics { heading() },
        style = GroupHeadingStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SettingsTile(content = content)
}

@Composable
private fun DiagnosticsContent(diagnostics: SettingsDiagnosticsState) {
    SettingsRow(
        title = stringResource(R.string.settings_debug_diagnostics),
        icon = R.drawable.ic_bug,
        showChevron = false,
        content = {
            DiagnosticsStatus(diagnostics.enabled)
            RowMeta(stringResource(R.string.settings_debug_capture, diagnostics.count))
        },
    )
    if (diagnostics.enabled != null && diagnostics.preview.isNotEmpty()) {
        DiagnosticEntries(diagnostics.preview)
    }
}

@Composable
private fun DiagnosticsStatus(enabled: Boolean?) {
    val barHeight = with(LocalDensity.current) {
        (DiveHubText.meta.fontSize.toPx() * StatusSkeletonFraction).toDp()
    }
    Skeleton(
        loading = enabled == null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = StatusTopGap),
        skeleton = {
            SkeletonBar(
                modifier = Modifier.fillMaxWidth(StatusSkeletonWidthFraction),
                height = barHeight,
            )
        },
        content = {
            when (enabled) {
                true -> StatusLine(
                    level = NoticeLevel.Good,
                    icon = R.drawable.ic_circle_check,
                    text = stringResource(R.string.settings_debug_on),
                )
                false -> StatusLine(
                    level = NoticeLevel.Info,
                    icon = R.drawable.ic_info,
                    text = stringResource(R.string.settings_debug_off),
                )
                null -> Unit
            }
        },
    )
}

@Composable
private fun DiagnosticEntries(entries: List<DiagnosticEntry>) {
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(Hairline)
                .background(DiveHubColors.border),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = EntriesTopPadding, bottom = EntriesBottomPadding),
            verticalArrangement = Arrangement.spacedBy(EntriesGap),
        ) {
            Text(
                stringResource(R.string.settings_debug_latest_entries),
                modifier = Modifier.padding(bottom = EntryHeaderGap),
                style = EntryHeaderStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            entries.forEach { entry ->
                Text(
                    entry.label(),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SyncQueueRow(queue: SettingsQueueState, onOpenQueue: () -> Unit) {
    val attention = queue.failed > 0 || queue.conflicted > 0
    val counts = stringResource(
        R.string.settings_debug_queue_counts,
        queue.pending,
        queue.failed,
        queue.conflicted,
    )
    SettingsRow(
        title = stringResource(R.string.settings_debug_sync_queue),
        icon = R.drawable.ic_list_checks,
        onClick = onOpenQueue,
        showChevron = true,
        modifier = Modifier.testTag("settings_sync_queue_row"),
        content = {
            if (attention) {
                StatusLine(
                    level = NoticeLevel.Warning,
                    icon = R.drawable.ic_triangle_alert,
                    text = counts,
                    modifier = Modifier.padding(top = StatusTopGap),
                )
            } else {
                RowMeta(counts)
            }
        },
    )
}

@Composable
private fun PushSection(push: PushStatus, onAllowNotifications: () -> Unit) {
    if (push.state != PushState.PermissionMissing) {
        PushRow(push, showTopDivider = true)
        return
    }
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            PushRow(push, showTopDivider = true)
            CompositionLocalProvider(LocalButtonStartEdge provides true) {
                Button(
                    text = stringResource(R.string.settings_debug_allow_notifications),
                    onClick = onAllowNotifications,
                    variant = ButtonVariant.Quiet,
                )
            }
        },
    ) { measurables, constraints ->
        val row = measurables[0].measure(constraints)
        val startInset = PushActionInset.roundToPx()
        val maxButtonWidth = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - startInset).coerceAtLeast(0)
        } else {
            constraints.maxWidth
        }
        val action = measurables[1].measure(
            constraints.copy(minWidth = 0, maxWidth = maxButtonWidth),
        )
        // Shift the quiet action up by its own top inset so its label starts at the row's bottom edge: the 12 dp
        // row padding is the whole gap above it, while the 48 dp target still reaches into the row's bottom padding.
        val actionTop = row.height - AllowActionLift.roundToPx()
        val bottom = Spacing.s2.roundToPx()
        layout(row.width, maxOf(row.height, actionTop + action.height + bottom)) {
            row.placeRelative(0, 0)
            action.placeRelative(startInset, actionTop)
        }
    }
}

@Composable
private fun PushRow(push: PushStatus, showTopDivider: Boolean) {
    val (level, statusIcon) = when (push.state) {
        PushState.Registered -> NoticeLevel.Good to R.drawable.ic_circle_check
        PushState.Off -> NoticeLevel.Info to R.drawable.ic_bell_off
        PushState.Unknown -> NoticeLevel.Info to R.drawable.ic_clock
        PushState.NotSignedIn -> NoticeLevel.Info to R.drawable.ic_info
        PushState.PermissionMissing,
        PushState.Unsupported,
        PushState.ConfigFailed,
        PushState.ServiceFailed,
        PushState.TokenFailed,
        PushState.RegisterFailed,
        -> NoticeLevel.Warning to R.drawable.ic_triangle_alert
    }
    SettingsRow(
        title = stringResource(R.string.settings_debug_push),
        icon = if (push.state == PushState.Off) R.drawable.ic_bell_off else R.drawable.ic_bell,
        showChevron = false,
        showTopDivider = showTopDivider,
        modifier = Modifier.testTag("settings_push_row"),
        content = {
            StatusLine(
                level = level,
                icon = statusIcon,
                text = pushText(push),
                modifier = Modifier.padding(top = StatusTopGap),
            )
        },
    )
}

@Composable
private fun ReportRow(diagnostics: SettingsDiagnosticsState, onReportProblem: () -> Unit) {
    val canReport = diagnostics.enabled == true && diagnostics.count > 0 && !diagnostics.reporting
    SettingsRow(
        title = stringResource(R.string.settings_debug_report),
        icon = R.drawable.ic_flag,
        onClick = onReportProblem,
        enabled = canReport,
        showChevron = false,
        content = {
            when {
                diagnostics.reporting -> ReportingStatusLine()
                diagnostics.enabled == false -> RowMeta(stringResource(R.string.settings_debug_report_off))
                diagnostics.count == 0 -> RowMeta(stringResource(R.string.settings_debug_report_nothing))
                else -> RowMeta(stringResource(R.string.settings_debug_report_body))
            }
        },
    )
}

@Composable
private fun ReportingStatusLine() {
    val sending = stringResource(R.string.settings_debug_reporting)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = StatusTopGap)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(StatusGap),
        verticalAlignment = Alignment.Top,
    ) {
        KitSpinner(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            contentDescription = sending,
            size = KitSpinnerSize.Row,
        )
        Text(
            sending,
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShareRow(diagnostics: SettingsDiagnosticsState, onShareLogs: () -> Unit) {
    val empty = diagnostics.shareEmpty || diagnostics.count == 0
    SettingsRow(
        title = stringResource(R.string.settings_debug_share),
        icon = R.drawable.ic_share_2,
        onClick = onShareLogs,
        showChevron = false,
        showTopDivider = true,
        modifier = Modifier.testTag("settings_share_row"),
        content = {
            RowMeta(
                stringResource(
                    if (empty) R.string.settings_debug_share_empty else R.string.settings_debug_share_body,
                ),
            )
        },
    )
}

@Composable
private fun ReportResultNotice(result: ReportProblemResult) {
    val level: NoticeLevel
    val icon: Int
    val text: Int
    when (result) {
        ReportProblemResult.Sent -> {
            level = NoticeLevel.Good
            icon = R.drawable.ic_circle_check
            text = R.string.settings_debug_sent
        }
        is ReportProblemResult.Failed -> when (result.code) {
            ErrorCodes.CLIENT_DIAGNOSTICS_DISABLED -> {
                level = NoticeLevel.Danger
                icon = R.drawable.ic_octagon_alert
                text = R.string.settings_debug_report_disabled
            }
            ErrorCodes.CLIENT_DIAGNOSTICS_LIMITED -> {
                level = NoticeLevel.Warning
                icon = R.drawable.ic_triangle_alert
                text = R.string.settings_debug_report_limited
            }
            ErrorCodes.NO_ANSWER -> {
                level = NoticeLevel.Info
                icon = R.drawable.ic_cloud_off
                text = R.string.settings_debug_report_offline
            }
            else -> {
                level = NoticeLevel.Danger
                icon = R.drawable.ic_octagon_alert
                text = R.string.settings_debug_report_failed
            }
        }
    }
    Notice(
        text = stringResource(text),
        level = level,
        modifier = Modifier.padding(top = NoticeGap),
        announce = true,
        icon = icon,
    )
}

@Composable
private fun StatusLine(
    level: NoticeLevel,
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    val tint = when (level) {
        NoticeLevel.Good -> successColor()
        NoticeLevel.Info -> DiveHubColors.info
        NoticeLevel.Warning -> DiveHubColors.warn
        NoticeLevel.Danger -> DiveHubColors.danger
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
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

@Composable
private fun RowMeta(text: String) {
    Text(
        text,
        style = DiveHubText.meta,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The push row's sentence: a registered device, or the step that stopped registration (FAH-557). */
@Composable
private fun pushText(push: PushStatus): String {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.sync_date_pattern)
    return when (push.state) {
        PushState.Registered -> {
            val lastSeen = push.lastSeenAt
            if (lastSeen.isNullOrBlank()) {
                stringResource(R.string.settings_debug_push_registered_no_seen, push.deviceId.orEmpty())
            } else {
                stringResource(
                    R.string.settings_debug_push_registered,
                    push.deviceId.orEmpty(),
                    // The server's ISO instant in the reader's own zone and date format (FAH-558 B1).
                    formatSyncTime(lastSeen, locale, pattern),
                )
            }
        }
        PushState.Off -> notRegistered(stringResource(R.string.settings_debug_push_off))
        PushState.ConfigFailed -> notRegistered(
            stringResource(R.string.settings_debug_push_config_failed, reasonText(push.reason)),
        )
        PushState.Unsupported -> notRegistered(stringResource(R.string.settings_debug_push_no_play_services))
        PushState.ServiceFailed -> notRegistered(
            stringResource(R.string.settings_debug_push_init_failed, reasonText(push.reason)),
        )
        PushState.PermissionMissing -> notRegistered(stringResource(R.string.settings_debug_push_permission))
        PushState.NotSignedIn -> notRegistered(stringResource(R.string.settings_debug_push_not_signed_in))
        PushState.TokenFailed -> notRegistered(
            stringResource(R.string.settings_debug_push_token_failed, reasonText(push.reason)),
        )
        PushState.RegisterFailed -> notRegistered(
            stringResource(R.string.settings_debug_push_register_failed, reasonText(push.reason)),
        )
        PushState.Unknown -> notRegistered(stringResource(R.string.settings_debug_push_unknown))
    }
}

/** How a raw push failure reason is worded on the status row; the raw value stays in the diagnostics log. */
private enum class PushReason {
    Offline,
    ServerError,
    FirebaseUnavailable,
    FirebaseFailed,
    Unknown,
}

private fun pushReasonOf(reason: String?): PushReason = when {
    reason.isNullOrBlank() -> PushReason.Unknown
    reason == ErrorCodes.NO_ANSWER -> PushReason.Offline
    reason == ErrorCodes.SERVER_ERROR || reason.startsWith("http_") -> PushReason.ServerError
    reason == PushDiagnostics.FIREBASE_NOT_READY -> PushReason.FirebaseUnavailable
    reason.startsWith("Firebase") -> PushReason.FirebaseFailed
    else -> PushReason.Unknown
}

/** A failure's plain-language reason; a blank or unknown one still reads as a sentence instead of a dangling colon. */
@Composable
private fun reasonText(reason: String?): String = stringResource(
    when (pushReasonOf(reason)) {
        PushReason.Offline -> R.string.settings_debug_push_reason_offline
        PushReason.ServerError -> R.string.settings_debug_push_reason_server
        PushReason.FirebaseUnavailable -> R.string.settings_debug_push_reason_firebase_unavailable
        PushReason.FirebaseFailed -> R.string.settings_debug_push_reason_firebase_failed
        PushReason.Unknown -> R.string.settings_debug_push_reason_unknown
    },
)

@Composable
private fun notRegistered(reason: String): String = stringResource(R.string.settings_debug_push_not_registered, reason)

/** One preview line: what the person could report, without the timestamps that add nothing at this size. */
private fun DiagnosticEntry.label(): String = message?.takeIf { it.isNotBlank() } ?: code ?: level.wire
