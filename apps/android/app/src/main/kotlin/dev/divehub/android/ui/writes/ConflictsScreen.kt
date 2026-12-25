package dev.divehub.android.ui.writes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.LocalQuietActionAlignment
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.PressFocusStyle
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.rememberPressFocus
import dev.divehub.shared.write.ConflictFieldView
import dev.divehub.shared.write.ConflictSide
import dev.divehub.shared.write.QueuedWriteView
import dev.divehub.shared.write.WriteDropReason
import dev.divehub.shared.write.WriteNotice
import dev.divehub.shared.write.WriteConflictView
import java.util.Locale

private val ConflictGutter = 14.dp
private val ConflictGap = 14.dp
private val TileHeaderHeight = 48.dp
private val RadioSize = 22.dp
private val RadioStroke = 2.dp
private val RadioDot = 10.dp
private val QueuedFailureIcon = 16.dp
private val QueuedHairlineHeight = 1.dp

private val ConflictTitleStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp)
private val ConflictFieldLabelStyle: TextStyle = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 17.sp)
private val ConflictChoiceNameStyle: TextStyle = DiveHubText.label.copy(fontSize = 14.sp, lineHeight = 18.sp)
private val ConflictChoiceValueStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 18.sp)

/** Which action of the screen is in flight, so only the pressed button shows the pending spinner. */
private sealed interface PendingConflictAction {
    data class Keep(val entryId: Long, val serverVersion: Long) : PendingConflictAction
    data class UseServer(val entryId: Long, val serverVersion: Long) : PendingConflictAction
    data object Retry : PendingConflictAction
}

/** The queue screen's route: reread the queue on entry, then draw exactly what the shared core holds. */
@Composable
fun ConflictsRoute(
    viewModel: WritesViewModel,
    units: String?,
    onBack: () -> Unit,
    onOpenDive: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    ConflictsScreen(
        state = state,
        units = units,
        onBack = onBack,
        onResolve = viewModel::resolve,
        onRetry = viewModel::retryFailed,
        onDismissNotices = viewModel::dismissNotices,
        onOpenDive = onOpenDive,
    )
}

/**
 * The queue's one screen (ADR 0084 D3, D4; client contract "Offline writes"), rebuilt from the F6 frame: parked
 * conflicts come first as tiles, a field at a time, worded "this phone" vs "the server" with the User's own fresh
 * edit preselected. Under them the waiting entries are one tile, and dropped changes a warning notice. The first
 * conflict's *Keep selected* is the screen's one loud button; later conflicts and the negative path are secondary.
 *
 * Everything is drawn from [state], so the light/dark and EN/DE shapes have screenshot tests.
 */
@Composable
fun ConflictsScreen(
    state: WritesUiState,
    units: String?,
    onBack: () -> Unit,
    onResolve: (Long, Map<String, ConflictSide>) -> Unit,
    onRetry: () -> Unit,
    onDismissNotices: () -> Unit,
    onOpenDive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.conflicts_title),
                onBack = onBack,
                stackedTitle = true,
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier.padding(padding).fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (state.conflicts.isEmpty() && state.queued.isEmpty() && state.notices.isEmpty()) {
                ConflictsEmpty(onBack)
            } else {
                ChangesList(state, units, onResolve, onRetry, onDismissNotices, onOpenDive)
            }
        }
    }
}

@Composable
private fun ConflictsEmpty(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = ConflictGutter, end = ConflictGutter, top = Spacing.s1, bottom = Spacing.s5),
    ) {
        Tile {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Text(
                    stringResource(R.string.conflicts_empty_title),
                    modifier = Modifier.semantics { heading() },
                    style = DiveHubText.bodyStrong,
                )
                Text(
                    stringResource(R.string.conflicts_empty_body),
                    style = DiveHubText.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CompositionLocalProvider(
                    LocalButtonStartEdge provides true,
                    LocalQuietActionAlignment provides Alignment.CenterStart,
                ) {
                    Button(stringResource(R.string.back), onClick = onBack, variant = ButtonVariant.Quiet)
                }
            }
        }
    }
}

@Composable
private fun ChangesList(
    state: WritesUiState,
    units: String?,
    onResolve: (Long, Map<String, ConflictSide>) -> Unit,
    onRetry: () -> Unit,
    onDismissNotices: () -> Unit,
    onOpenDive: (String) -> Unit,
) {
    // A field with no choice keeps the preselected "this phone" side; the map only holds explicit moves to the server.
    val selections = remember { mutableStateMapOf<String, ConflictSide>() }
    var pending: PendingConflictAction? by remember { mutableStateOf(null) }
    LaunchedEffect(state.busy) { if (!state.busy) pending = null }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ConflictGutter,
            end = ConflictGutter,
            top = Spacing.s1,
            bottom = Spacing.s5,
        ),
        verticalArrangement = Arrangement.spacedBy(ConflictGap),
    ) {
        if (state.actionFailed) {
            item(key = "failed") {
                Notice(
                    text = stringResource(R.string.conflict_resolve_failed),
                    level = NoticeLevel.Danger,
                    announce = true,
                )
            }
        }
        if (state.notices.isNotEmpty()) {
            item(key = "notices") {
                NoticeSection(
                    notices = state.notices,
                    onDismiss = onDismissNotices,
                    onOpenDive = onOpenDive,
                )
            }
        }
        itemsIndexed(state.conflicts, key = { _, conflict -> "conflict-${conflict.entryId}" }) { index, conflict ->
            val pendingKeep = state.busy && when (val action = pending) {
                is PendingConflictAction.Keep ->
                    action.entryId == conflict.entryId && action.serverVersion == conflict.serverVersion
                null -> index == 0
                else -> false
            }
            val pendingUseServer = state.busy && (pending as? PendingConflictAction.UseServer)?.let {
                it.entryId == conflict.entryId && it.serverVersion == conflict.serverVersion
            } == true
            ConflictTile(
                conflict = conflict,
                units = units,
                primary = index == 0,
                busy = state.busy,
                pendingKeep = pendingKeep,
                pendingUseServer = pendingUseServer,
                selection = {
                    selections[selectionKey(conflict.entryId, conflict.serverVersion, it.field)]
                        ?: ConflictSide.ThisPhone
                },
                onSelect = { field, side ->
                    selections[selectionKey(conflict.entryId, conflict.serverVersion, field)] = side
                },
                onKeep = { choices ->
                    pending = PendingConflictAction.Keep(conflict.entryId, conflict.serverVersion)
                    onResolve(conflict.entryId, choices)
                },
                onUseServer = {
                    pending = PendingConflictAction.UseServer(conflict.entryId, conflict.serverVersion)
                    onResolve(conflict.entryId, conflict.fields.associate { it.field to ConflictSide.Server })
                },
            )
        }
        if (state.queued.isNotEmpty()) {
            val pendingRetry = state.busy && (pending == PendingConflictAction.Retry ||
                (pending == null && state.conflicts.isEmpty()))
            item(key = "queued") {
                QueuedTile(
                    entries = state.queued,
                    busy = state.busy,
                    pendingRetry = pendingRetry,
                    onRetry = {
                        pending = PendingConflictAction.Retry
                        onRetry()
                    },
                )
            }
        }
    }
}

@Composable
private fun ConflictTile(
    conflict: WriteConflictView,
    units: String?,
    primary: Boolean,
    busy: Boolean,
    pendingKeep: Boolean,
    pendingUseServer: Boolean,
    selection: (ConflictFieldView) -> ConflictSide,
    onSelect: (String, ConflictSide) -> Unit,
    onKeep: (Map<String, ConflictSide>) -> Unit,
    onUseServer: () -> Unit,
) {
    val why = stringResource(R.string.conflict_saving)
    Tile {
        Row(
            Modifier.fillMaxWidth().heightIn(min = TileHeaderHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                diveTitle(conflict.diveNumber),
                modifier = Modifier.semantics { heading() },
                style = ConflictTitleStyle,
            )
        }
        conflict.fields.forEach { field ->
            FieldDecision(
                field = field,
                units = units,
                selected = selection(field),
                enabled = !busy,
                onSelect = { side -> onSelect(field.field, side) },
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s3),
            verticalArrangement = Arrangement.spacedBy(Spacing.s1),
        ) {
            Button(
                text = stringResource(R.string.conflict_keep_selected),
                onClick = { onKeep(conflict.fields.associate { it.field to selection(it) }) },
                modifier = Modifier.fillMaxWidth(),
                variant = if (primary) ButtonVariant.Primary else ButtonVariant.Secondary,
                enabled = !busy,
                pending = pendingKeep,
            )
            if (pendingKeep) {
                Text(
                    why,
                    modifier = Modifier.fillMaxWidth(),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(
                    text = stringResource(R.string.conflict_use_server),
                    onClick = onUseServer,
                    variant = ButtonVariant.Quiet,
                    enabled = !busy,
                    pending = pendingUseServer,
                )
            }
            if (pendingUseServer) {
                Text(
                    why,
                    modifier = Modifier.fillMaxWidth(),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * One both-sides-changed field: its name, then two full-row choices so the whole row is the target. The kit radio
 * carries the choice as a shape (ring and inner dot) beside the text, and the row is dimmed while a decision is sent.
 */
@Composable
private fun FieldDecision(
    field: ConflictFieldView,
    units: String?,
    selected: ConflictSide,
    enabled: Boolean,
    onSelect: (ConflictSide) -> Unit,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        Text(
            conflictFieldLabel(field.field),
            modifier = Modifier.padding(top = Spacing.s3),
            style = ConflictFieldLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ConflictChoice(
            name = stringResource(R.string.conflict_this_phone),
            value = conflictValueText(context, field.field, field.local, locale, imperial, field.localAction),
            selected = selected == ConflictSide.ThisPhone,
            enabled = enabled,
            tag = "conflict_${field.field}_this_phone",
            onSelect = { onSelect(ConflictSide.ThisPhone) },
        )
        ConflictChoice(
            name = stringResource(R.string.conflict_server),
            value = conflictValueText(context, field.field, field.server, locale, imperial),
            selected = selected == ConflictSide.Server,
            enabled = enabled,
            tag = "conflict_${field.field}_server",
            onSelect = { onSelect(ConflictSide.Server) },
        )
    }
}

@Composable
private fun ConflictChoice(
    name: String,
    value: String,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onSelect: () -> Unit,
) {
    val nameColor = if (enabled) MaterialTheme.colorScheme.onSurface else DiveHubColors.disabledFg
    val valueColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    val interactions = remember { MutableInteractionSource() }
    val pressFocus = rememberPressFocus(interactions, enabled = enabled, style = PressFocusStyle.Row)
    Row(
        Modifier
            .fillMaxWidth()
            .testTag(tag)
            .heightIn(min = 48.dp)
            .then(pressFocus.focus)
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = ripple(),
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .then(pressFocus.draw)
            .padding(vertical = Spacing.s2),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        ConflictRadio(selected = selected, enabled = enabled, modifier = Modifier.padding(top = 1.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = ConflictChoiceNameStyle, color = nameColor)
            Text(value, style = ConflictChoiceValueStyle, color = valueColor)
        }
    }
}

/** The kit radio: a 22 dp ring with a 10 dp accent dot when selected, muted and filled with `dis-bg` when disabled. */
@Composable
private fun ConflictRadio(selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val ring = when {
        !enabled -> DiveHubColors.disabledFg
        selected -> accent
        else -> MaterialTheme.colorScheme.outline
    }
    val dot = if (enabled) accent else DiveHubColors.disabledFg
    val fill = if (enabled) Color.Transparent else DiveHubColors.disabledBg
    Box(
        modifier
            .size(RadioSize)
            .background(fill, CircleShape)
            .border(RadioStroke, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.size(RadioDot).background(dot, CircleShape))
        }
    }
}

/** Edits a replay had to drop because their thing is gone; named instead of silently vanishing (D3 step 4). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoticeSection(
    notices: List<WriteNotice>,
    onDismiss: () -> Unit,
    onOpenDive: (String) -> Unit,
) {
    val context = LocalContext.current
    val dismiss = stringResource(R.string.notice_dismiss)
    val openDive = stringResource(R.string.notice_open_dive)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.box))
            .background(DiveHubColors.warnBg),
    ) {
        Notice(
            text = notices.joinToString("\n\n") { noticeText(context, it) },
            title = stringResource(R.string.queued_notices_title),
            level = NoticeLevel.Warning,
        )
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(start = Spacing.s6, end = Spacing.s3, bottom = Spacing.s1),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
            verticalArrangement = Arrangement.spacedBy(Spacing.s1),
        ) {
            notices.forEach { notice ->
                notice.mergedInto?.let { id ->
                    Button(
                        text = openDive,
                        onClick = { onOpenDive(id) },
                        variant = ButtonVariant.Quiet,
                        small = true,
                    )
                }
            }
            Button(
                text = dismiss,
                onClick = onDismiss,
                variant = ButtonVariant.Quiet,
                small = true,
            )
        }
    }
}

private fun noticeText(context: android.content.Context, notice: WriteNotice): String = when {
    notice.mergedInto != null && notice.mergedIntoNumber != null ->
        context.getString(R.string.notice_merged_into, notice.mergedIntoNumber)
    notice.mergedInto != null -> context.getString(R.string.notice_merged)
    notice.reason == WriteDropReason.Forbidden -> context.getString(R.string.notice_forbidden)
    notice.reason == WriteDropReason.Gone -> context.getString(R.string.notice_gone)
    notice.reason == WriteDropReason.Refused -> context.getString(R.string.notice_refused)
    else -> context.getString(R.string.notice_deleted)
}

/** What waits for the connection or a retry, with enough to recognise the edit without opening it. */
@Composable
private fun QueuedTile(
    entries: List<QueuedWriteView>,
    busy: Boolean,
    pendingRetry: Boolean,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val retryLabel = stringResource(R.string.pending_changes_retry)
    Tile {
        Row(
            Modifier.fillMaxWidth().heightIn(min = TileHeaderHeight),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.queued_changes_title),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = ConflictTitleStyle,
            )
            if (entries.any { it.failed }) {
                Button(
                    text = retryLabel,
                    onClick = onRetry,
                    variant = ButtonVariant.Quiet,
                    small = true,
                    enabled = !busy,
                    pending = pendingRetry,
                )
            }
        }
        entries.forEach { entry ->
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(QueuedHairlineHeight)
                        .background(DiveHubColors.border),
                )
                Column(Modifier.fillMaxWidth().padding(vertical = Spacing.s2)) {
                    Text(diveTitle(entry.diveNumber), style = ConflictChoiceNameStyle)
                    val fields = entry.fields
                        .map { conflictFieldLabel(context, it) }
                        .distinct()
                        .joinToString(", ")
                    if (fields.isNotEmpty()) {
                        Text(fields, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (entry.failed) {
                        Row(
                            Modifier
                                .padding(top = Spacing.s1)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
                            verticalAlignment = Alignment.Top,
                        ) {
                            DiveHubIcon(
                                icon = R.drawable.ic_circle_alert,
                                contentDescription = null,
                                tint = DiveHubColors.danger,
                                modifier = Modifier.size(QueuedFailureIcon),
                            )
                            Text(
                                stringResource(R.string.queued_change_not_sent),
                                style = DiveHubText.meta,
                                color = DiveHubColors.danger,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun diveTitle(number: Int?): String = number?.let {
    stringResource(R.string.conflict_dive_title, it)
} ?: stringResource(R.string.conflict_dive_unnamed)

/** Keyed by the server version too: a re-parked entry with a new base must not inherit an old choice. */
private fun selectionKey(entryId: Long, serverVersion: Long, field: String): String =
    "$entryId/$serverVersion/$field"
