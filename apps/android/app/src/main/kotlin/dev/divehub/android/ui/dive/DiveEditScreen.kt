package dev.divehub.android.ui.dive

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.TopBarActionButton
import dev.divehub.android.ui.components.Avatar
import dev.divehub.android.ui.components.Badge
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.FieldBorderWidth
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.LocalQuietActionAlignment
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.NumberField
import dev.divehub.android.ui.components.PickerField
import dev.divehub.android.ui.components.QuietActionTarget
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.TextField
import dev.divehub.android.ui.components.Tile
import dev.divehub.shared.dive.DiveEditDraft
import dev.divehub.shared.dive.DiveEditLead
import dev.divehub.shared.dive.DiveEditParticipant
import dev.divehub.shared.dive.DiveEditStart
import dev.divehub.shared.dive.DiveEditSuit
import dev.divehub.shared.dive.DiveEditWeighting
import dev.divehub.shared.dive.DiveValue
import dev.divehub.shared.dive.RecordedValue
import dev.divehub.shared.dive.timeZoneNote
import dev.divehub.shared.dive.utcOffsetText
import dev.divehub.shared.logbook.initials
import dev.divehub.shared.tools.depthFromDisplay
import dev.divehub.shared.tools.depthIn
import dev.divehub.shared.tools.massFromDisplay
import dev.divehub.shared.tools.massIn
import dev.divehub.shared.tools.temperatureFromDisplay
import dev.divehub.shared.tools.temperatureIn
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val OFFSET_STEP = 900
private const val MIN_OFFSET_SECONDS = -12 * 3600
private const val MAX_OFFSET_SECONDS = 14 * 3600
private const val SHEET_MAX_HEIGHT_DP = 520

/** The check in a role chip; a fixed icon size, not a spacing step. */
private val RoleChoiceIcon = 18.dp

/** The F4 group pacing: 14 dp between groups, 16 dp between fields inside a tile. */
private val GroupGap = EditGutter
private val DiveNumberLabelStyle: TextStyle = DiveHubText.label.copy(
    fontWeight = FontWeight.Normal,
    lineHeight = 19.sp,
)
private val GroupHeadingStyle: TextStyle = DiveHubText.meta.copy(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)
private val MoreNoteStyle: TextStyle = DiveHubText.meta.copy(fontSize = 13.sp, lineHeight = 18.sp)

@Composable
fun DiveEditScreenRoute(
    viewModel: DiveEditViewModel,
    units: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }
    DiveEditScreen(
        state = state,
        units = units,
        onBack = onBack,
        onEdit = viewModel::edit,
        onSave = viewModel::save,
        onRetry = viewModel::retry,
        onSearchParticipants = viewModel::searchParticipants,
        onResetParticipantSearch = viewModel::resetParticipantSearch,
    )
}


/**
 * The Dive's editor rebuilt from the kit (FAH-781, frame A-14): the number as read-only data, kit picker, number and
 * text fields, sentence-case group headings above tiles, chips for the choices, divided gear entries, and the pinned
 * Save bar with the quiet Cancel and the one ink Save. Its sheets and dialogs follow in S4b. Every change stays on the
 * device through the offline queue; the number is shown, never editable (ADR 0048), and the destructive verbs say why
 * they are not available here.
 */
@Composable
fun DiveEditScreen(
    state: DiveEditUiState,
    units: String?,
    onBack: () -> Unit,
    onEdit: ((DiveEditDraft) -> DiveEditDraft) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    onSearchParticipants: (String) -> Unit,
    onResetParticipantSearch: () -> Unit,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    val draft = state.draft
    var confirmLeave by remember { mutableStateOf(false) }
    // A reset replaces a field's text, so the number fields are keyed by it and re-read the draft afterwards.
    var resetToken by remember { mutableIntStateOf(0) }
    val requestBack: () -> Unit = {
        if (draft?.dirty == true) confirmLeave = true else onBack()
    }
    BackHandler(onBack = requestBack)

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.dive_edit_title),
                onBack = requestBack,
                stackedTitle = true,
                titleModifier = Modifier.semantics { heading() },
            )
        },
        bottomBar = {
            if (!state.loading && !state.missing && draft != null) {
                SaveBar(
                    draft = draft,
                    state = state,
                    onSave = onSave,
                    onCancel = requestBack,
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            Skeleton(
                loading = state.loading,
                modifier = Modifier.fillMaxSize(),
                skeleton = { EditorSkeleton(imperial = imperial) },
            ) {
                if (state.missing || draft == null) {
                    MissingState(onRetry)
                } else {
                    EditForm(
                        draft = draft,
                        sites = state.sites,
                        divers = state.divers,
                        ownerDiverId = state.ownerDiverId,
                        seriesOptions = state.seriesOptions,
                        originalSiteName = state.originalSiteName,
                        imperial = imperial,
                        locale = locale,
                        resetToken = resetToken,
                        online = state.online,
                        participantSearch = state.participantSearch,
                        onEdit = onEdit,
                        onReset = { field ->
                            resetToken += 1
                            onEdit { it.resetToRecording(field) }
                        },
                        onSearchParticipants = onSearchParticipants,
                        onResetParticipantSearch = onResetParticipantSearch,
                    )
                }
            }
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            shape = RoundedCornerShape(Radius.sheet),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.dive_edit_leave_title)) },
            text = { Text(stringResource(R.string.dive_edit_leave_body)) },
            confirmButton = {
                Button(
                    stringResource(R.string.dive_edit_discard),
                    onClick = {
                        confirmLeave = false
                        onBack()
                    },
                    variant = ButtonVariant.Danger,
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) {
                    Text(stringResource(R.string.dive_edit_keep_editing))
                }
            },
        )
    }
}

/** The not-found state: a tile with the kit title, reason and primary Try again (frame A-14 `missing`). */
@Composable
private fun MissingState(onRetry: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(start = EditGutter, end = EditGutter, top = Spacing.s1, bottom = EditGutter),
    ) {
        Tile {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Text(
                    stringResource(R.string.dive_not_found_title),
                    modifier = Modifier.semantics { heading() },
                    style = DiveHubText.bodyStrong,
                )
                Text(
                    stringResource(R.string.dive_error_not_found),
                    style = DiveHubText.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CompositionLocalProvider(
                    LocalButtonStartEdge provides true,
                    LocalQuietActionAlignment provides Alignment.CenterStart,
                ) {
                    Button(stringResource(R.string.dive_retry), onRetry)
                }
            }
        }
    }
}

/** The loading frame: real group headings and labels with grey value blocks, no Save bar (components.md row 16). */
@Composable
private fun EditorSkeleton(imperial: Boolean) {
    val depthUnit = stringResource(
        if (imperial) R.string.dive_edit_unit_feet else R.string.dive_edit_unit_metres,
    )
    val temperatureUnit = stringResource(
        if (imperial) R.string.dive_edit_unit_fahrenheit else R.string.dive_edit_unit_celsius,
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = EditGutter, end = EditGutter, top = Spacing.s1, bottom = EditGutter),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        FormGroup(stringResource(R.string.dive_edit_values)) {
            Column(Modifier.fillMaxWidth().padding(top = TightGap)) {
                Text(
                    stringResource(R.string.dive_number),
                    style = DiveNumberLabelStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SkeletonBar(Modifier.width(Spacing.s6), height = SkeletonBlockHeight)
                Text(
                    stringResource(R.string.dive_edit_number_note),
                    modifier = Modifier.padding(top = TightGap),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StackGap)) {
                Column(Modifier.fillMaxWidth()) {
                    FormFieldLabel(stringResource(R.string.dive_start))
                    Spacer(Modifier.height(FormLabelGap))
                    FieldPair(
                        first = {
                            SkeletonPicker(
                                description = stringResource(R.string.dive_edit_date),
                                icon = R.drawable.ic_calendar,
                                skeletonWidth = Spacing.s4 * 5,
                            )
                        },
                        second = {
                            SkeletonPicker(
                                description = stringResource(R.string.dive_edit_time),
                                icon = R.drawable.ic_clock,
                                skeletonWidth = QuietActionTarget,
                            )
                        },
                    )
                }
                Column(Modifier.fillMaxWidth()) {
                    FormFieldLabel(stringResource(R.string.dive_edit_utc_offset))
                    Spacer(Modifier.height(FormLabelGap))
                    SkeletonStepper()
                }
            }
            SkeletonNumberField(
                label = stringResource(R.string.dive_duration),
                unit = stringResource(R.string.dive_edit_unit_minutes),
            )
            SkeletonNumberField(label = stringResource(R.string.dive_max_depth), unit = depthUnit)
            SkeletonNumberField(label = stringResource(R.string.dive_avg_depth), unit = depthUnit)
            SkeletonNumberField(
                label = stringResource(R.string.dive_water_temperature),
                unit = temperatureUnit,
            )
        }
        FormGroup(stringResource(R.string.dive_edit_site)) {
            SkeletonPicker(
                description = stringResource(R.string.dive_edit_current_site),
                icon = R.drawable.ic_map_pin,
                label = stringResource(R.string.dive_edit_current_site),
                skeletonWidth = Spacing.s4 * 7,
            )
        }
        FormGroup(stringResource(R.string.dive_participants)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                SkeletonBar(Modifier.fillMaxWidth(0.6f), height = SkeletonBlockHeight)
                SkeletonBar(Modifier.fillMaxWidth(0.45f), height = SkeletonBlockHeight)
            }
            SkeletonActionButton(
                text = stringResource(R.string.dive_edit_add_participant),
                icon = R.drawable.ic_user_plus,
            )
        }
        FormGroup(stringResource(R.string.dive_notes)) {
            TextField(
                value = "",
                onValueChange = {},
                label = stringResource(R.string.dive_notes),
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.dive_edit_notes_hint),
                showLabel = false,
                singleLine = false,
                minHeight = NotesMinHeight,
                loading = true,
            )
        }
        FormGroup(stringResource(R.string.dive_cylinders)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                SkeletonBar(Modifier.fillMaxWidth(0.55f), height = SkeletonBlockHeight)
                SkeletonBar(Modifier.fillMaxWidth(0.8f), height = SkeletonBlockHeight)
            }
            SkeletonActionButton(
                text = stringResource(R.string.dive_edit_add_cylinder),
                icon = R.drawable.ic_plus,
            )
        }
        FormGroup(stringResource(R.string.dive_weighting)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                SkeletonBar(Modifier.fillMaxWidth(0.5f), height = SkeletonBlockHeight)
                SkeletonBar(Modifier.fillMaxWidth(0.7f), height = SkeletonBlockHeight)
            }
        }
        FormGroup(stringResource(R.string.dive_edit_more)) {
            MoreActionsNote()
        }
    }
}

@Composable
private fun SkeletonNumberField(label: String, unit: String) {
    NumberField(
        value = "",
        onValueChange = {},
        label = label,
        unit = unit,
        modifier = Modifier.fillMaxWidth(),
        loading = true,
    )
}

@Composable
private fun SkeletonPicker(
    description: String,
    @DrawableRes icon: Int,
    skeletonWidth: Dp,
    label: String? = null,
) {
    PickerField(
        value = "",
        onClick = {},
        contentDescription = description,
        trailingIcon = icon,
        modifier = Modifier.fillMaxWidth(),
        label = label,
        loading = true,
        skeletonWidth = skeletonWidth,
    )
}

@Composable
private fun SkeletonStepper() {
    val shape = RoundedCornerShape(Radius.control)
    Row(
        Modifier.border(FieldBorderWidth, MaterialTheme.colorScheme.outline, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(QuietActionTarget), contentAlignment = Alignment.Center) {
            DiveHubIcon(
                icon = R.drawable.ic_minus,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(Modifier.widthIn(min = StepperValueMinWidth), contentAlignment = Alignment.Center) {
            SkeletonBar(Modifier.width(Spacing.s4 * 5), height = SkeletonBlockHeight)
        }
        Box(Modifier.size(QuietActionTarget), contentAlignment = Alignment.Center) {
            DiveHubIcon(
                icon = R.drawable.ic_plus,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SkeletonActionButton(text: String, @DrawableRes icon: Int) {
    Box(Modifier.clearAndSetSemantics {}) {
        Button(
            text = text,
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Secondary,
            icon = icon,
        )
    }
}

@Composable
private fun SaveBar(
    draft: DiveEditDraft,
    state: DiveEditUiState,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val largeText = LocalDensity.current.fontScale >= LargeTextFontScale
    val saveText = if (state.saving) {
        stringResource(R.string.dive_edit_saving)
    } else {
        stringResource(R.string.dive_edit_save)
    }
    val saveEnabled = draft.dirty && draft.cylindersFit
    val saveReason = if (!draft.dirty && draft.cylindersFit) {
        stringResource(R.string.dive_edit_save_no_changes)
    } else {
        null
    }
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            FormDivider()
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = EditGutter,
                        end = EditGutter,
                        top = Spacing.s3,
                        bottom = Spacing.s4,
                    ),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                if (state.failed) {
                    Notice(
                        text = stringResource(R.string.dive_edit_failed),
                        level = NoticeLevel.Danger,
                        announce = true,
                    )
                }
                if (draft.dirty && !draft.cylindersFit) {
                    Notice(
                        text = stringResource(R.string.dive_edit_cylinders_fix_save),
                        level = NoticeLevel.Danger,
                        announce = true,
                    )
                }
                if (largeText) {
                    // At large text the two actions share no line: the enabled primary action is the bottom-most target.
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                        Button(
                            stringResource(R.string.dive_edit_cancel),
                            onCancel,
                            Modifier.fillMaxWidth(),
                            variant = ButtonVariant.Quiet,
                        )
                        Button(
                            saveText,
                            onSave,
                            Modifier.fillMaxWidth(),
                            enabled = saveEnabled,
                            pending = state.saving,
                        )
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Button(stringResource(R.string.dive_edit_cancel), onCancel, variant = ButtonVariant.Quiet)
                        Spacer(Modifier.weight(1f))
                        Button(
                            saveText,
                            onSave,
                            enabled = saveEnabled,
                            pending = state.saving,
                        )
                    }
                }
                saveReason?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth(),
                        style = DiveHubText.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (largeText) TextAlign.Start else TextAlign.End,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.s1, end = Spacing.s1, top = Spacing.s1, bottom = Spacing.s2)
                .semantics { heading() },
            style = GroupHeadingStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Tile {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(StackGap),
                content = content,
            )
        }
    }
}

@Composable
private fun EditForm(
    draft: DiveEditDraft,
    sites: List<dev.divehub.shared.store.DiveSite>,
    divers: List<dev.divehub.shared.store.Diver>,
    ownerDiverId: String?,
    seriesOptions: List<dev.divehub.shared.dive.DiveEditSeriesOption>,
    originalSiteName: String?,
    imperial: Boolean,
    locale: Locale,
    resetToken: Int,
    online: Boolean,
    participantSearch: DiverSearchState,
    onEdit: ((DiveEditDraft) -> DiveEditDraft) -> Unit,
    onReset: (DiveValue) -> Unit,
    onSearchParticipants: (String) -> Unit,
    onResetParticipantSearch: () -> Unit,
) {
    var pickingSite by remember { mutableStateOf(false) }
    var addingParticipant by remember { mutableStateOf(false) }
    var changingRole by remember { mutableStateOf<DiveEditParticipant?>(null) }
    LazyColumn(
        Modifier
            .fillMaxSize()
            .testTag("dive_edit_scroll"),
        contentPadding = PaddingValues(
            start = EditGutter,
            end = EditGutter,
            top = Spacing.s1,
            bottom = EditGutter,
        ),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        item {
            FormGroup(stringResource(R.string.dive_edit_values)) {
                DiveNumberBlock(
                    value = draft.number?.let { Formats.number(locale, it) } ?: "–",
                    note = stringResource(R.string.dive_edit_number_note),
                )
                StartField(
                    start = draft.start,
                    timeZoneSource = draft.utcOffsetSource,
                    locale = locale,
                    edited = draft.isEdited(DiveValue.STARTS_AT),
                    recorded = draft.recordedValue(DiveValue.STARTS_AT),
                    imperial = imperial,
                    onChange = { value -> onEdit { it.setStart(value) } },
                    onReset = { onReset(DiveValue.STARTS_AT) },
                )
                NumberValueField(
                    label = stringResource(R.string.dive_duration),
                    unit = stringResource(R.string.dive_edit_unit_minutes),
                    initial = draft.durationMinutes.toString(),
                    resetToken = resetToken,
                    onChange = { text -> onEdit { it.setDurationMinutes(parseEditInt(text)) } },
                )
                EditedHint(draft, DiveValue.DURATION_SECONDS, locale, imperial, onReset)
                NumberValueField(
                    label = stringResource(R.string.dive_max_depth),
                    unit = if (imperial) {
                        stringResource(R.string.dive_edit_unit_feet)
                    } else {
                        stringResource(R.string.dive_edit_unit_metres)
                    },
                    initial = draft.maxDepthM?.let { editNumber(depthIn(it, imperial), locale) }.orEmpty(),
                    resetToken = resetToken,
                    onChange = { text ->
                        onEdit { d ->
                            d.setMaxDepthM(parseEditDouble(text)?.let { depthFromDisplay(it, imperial) })
                        }
                    },
                )
                EditedHint(draft, DiveValue.MAX_DEPTH_M, locale, imperial, onReset)
                NumberValueField(
                    label = stringResource(R.string.dive_avg_depth),
                    unit = if (imperial) {
                        stringResource(R.string.dive_edit_unit_feet)
                    } else {
                        stringResource(R.string.dive_edit_unit_metres)
                    },
                    initial = draft.avgDepthM?.let { editNumber(depthIn(it, imperial), locale) }.orEmpty(),
                    resetToken = resetToken,
                    onChange = { text ->
                        onEdit { d ->
                            d.setAvgDepthM(parseEditDouble(text)?.let { depthFromDisplay(it, imperial) })
                        }
                    },
                )
                EditedHint(draft, DiveValue.AVG_DEPTH_M, locale, imperial, onReset)
                NumberValueField(
                    label = stringResource(R.string.dive_water_temperature),
                    unit = if (imperial) {
                        stringResource(R.string.dive_edit_unit_fahrenheit)
                    } else {
                        stringResource(R.string.dive_edit_unit_celsius)
                    },
                    initial = draft.waterTemperatureC
                        ?.let { editNumber(temperatureIn(it, imperial), locale) }
                        .orEmpty(),
                    resetToken = resetToken,
                    onChange = { text ->
                        onEdit { d ->
                            d.setWaterTemperatureC(
                                parseEditDouble(text)?.let { temperatureFromDisplay(it, imperial) },
                            )
                        }
                    },
                )
                EditedHint(draft, DiveValue.WATER_TEMPERATURE_C, locale, imperial, onReset)
            }
        }
        item {
            FormGroup(stringResource(R.string.dive_edit_site)) {
                val siteName = draft.siteId?.let { id ->
                    sites.firstOrNull { it.id == id }?.name ?: originalSiteName
                }.orEmpty()
                PickerField(
                    value = siteName,
                    onClick = { pickingSite = true },
                    contentDescription = stringResource(R.string.dive_edit_current_site),
                    trailingIcon = R.drawable.ic_map_pin,
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.dive_edit_current_site),
                    placeholder = stringResource(R.string.dive_edit_no_site),
                    onClickLabel = stringResource(R.string.dive_edit_choose_site),
                )
            }
        }
        item {
            FormGroup(stringResource(R.string.dive_participants)) {
                ParticipantsFields(
                    draft = draft,
                    onAdd = { addingParticipant = true },
                    onChangeRole = { changingRole = it },
                    onEdit = onEdit,
                )
            }
        }
        item {
            FormGroup(stringResource(R.string.dive_notes)) {
                TextField(
                    value = draft.notes,
                    onValueChange = { value -> onEdit { it.setNotes(value) } },
                    label = stringResource(R.string.dive_notes),
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.dive_edit_notes_hint),
                    showLabel = false,
                    singleLine = false,
                    minHeight = NotesMinHeight,
                )
            }
        }
        item {
            FormGroup(stringResource(R.string.dive_cylinders)) {
                CylindersFields(
                    cylinders = draft.cylinders,
                    seriesOptions = seriesOptions,
                    imperial = imperial,
                    locale = locale,
                    onEdit = onEdit,
                )
            }
        }
        item {
            FormGroup(stringResource(R.string.dive_weighting)) {
                WeightingFields(draft, imperial, locale, resetToken, onEdit)
            }
        }
        item {
            FormGroup(stringResource(R.string.dive_edit_more)) {
                MoreActionsNote()
            }
        }
    }

    if (pickingSite) {
        SitePickerSheet(
            sites = sites,
            selected = draft.siteId,
            onDismiss = { pickingSite = false },
            onPick = { id ->
                onEdit { it.setSite(id) }
                pickingSite = false
            },
        )
    }

    if (addingParticipant) {
        AddParticipantSheet(
            divers = divers,
            search = participantSearch,
            online = online,
            excluded = setOfNotNull(ownerDiverId) + draft.participants.map { it.diverId },
            onSearch = onSearchParticipants,
            onResetSearch = onResetParticipantSearch,
            onDismiss = { addingParticipant = false },
            onPick = { diver, role ->
                onEdit { it.addParticipant(diver.id, diver.name, role) }
                addingParticipant = false
            },
        )
    }

    changingRole?.let { person ->
        RoleSheet(
            person = person,
            onDismiss = { changingRole = null },
            onPick = { role ->
                onEdit { it.setParticipantRole(person.diverId, role) }
                changingRole = null
            },
        )
    }
}

@Composable
private fun DiveNumberBlock(value: String, note: String) {
    Column(Modifier.fillMaxWidth().padding(top = TightGap)) {
        Text(
            stringResource(R.string.dive_number),
            style = DiveNumberLabelStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(value, style = DiveHubText.label, color = MaterialTheme.colorScheme.onSurface)
        Text(
            note,
            modifier = Modifier.padding(top = TightGap),
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ParticipantsFields(
    draft: DiveEditDraft,
    onAdd: () -> Unit,
    onChangeRole: (DiveEditParticipant) -> Unit,
    onEdit: ((DiveEditDraft) -> DiveEditDraft) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StackGap)) {
        if (draft.participants.isEmpty()) {
            Text(
                stringResource(R.string.dive_edit_no_participants),
                style = SectionNoteStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(Modifier.fillMaxWidth()) {
                draft.participants.forEachIndexed { index, person ->
                    if (index > 0) FormDivider()
                    ParticipantRow(
                        person = person,
                        onChangeRole = { onChangeRole(person) },
                        onRemove = { onEdit { it.removeParticipant(person.diverId) } },
                    )
                }
            }
        }
        Button(
            text = stringResource(R.string.dive_edit_add_participant),
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Secondary,
            icon = R.drawable.ic_user_plus,
        )
        if (draft.participants.isNotEmpty()) {
            // ADR 0082: the union runs on the server and arrives through the feed; a removal stays on this Dive.
            Text(
                stringResource(R.string.dive_edit_participants_joint),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ParticipantRow(
    person: DiveEditParticipant,
    onChangeRole: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = ParticipantRowMinHeight).padding(vertical = Spacing.s1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        Avatar(initials = initials(person.name))
        Column(Modifier.weight(1f)) {
            Text(person.name, style = DiveHubText.label, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(TightGap))
            Badge(roleLabel(person.role))
        }
        FormIconAction(
            icon = R.drawable.ic_pencil,
            label = stringResource(R.string.dive_edit_change_role, person.name),
            onClick = onChangeRole,
        )
        FormIconAction(
            icon = R.drawable.ic_x,
            label = stringResource(R.string.dive_edit_remove_person, person.name),
            onClick = onRemove,
        )
    }
}


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddParticipantSheet(
    divers: List<dev.divehub.shared.store.Diver>,
    search: DiverSearchState,
    online: Boolean,
    excluded: Set<String>,
    onSearch: (String) -> Unit,
    onResetSearch: () -> Unit,
    onDismiss: () -> Unit,
    onPick: (DiverChoice, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("buddy") }
    // A re-open starts from the cached Divers; an answer for an earlier sheet must never look like this sheet's.
    LaunchedEffect(Unit) { onResetSearch() }
    val close = {
        onResetSearch()
        onDismiss()
    }
    // Everything GET /api/divers brings is managed by the User (their own or a Diver they keep), so offline all are
    // "yours"; the live search is what can name another User's or an external Diver.
    val cached = remember(divers, excluded) {
        divers.filterNot { it.id in excluded }
            .sortedBy { it.name.lowercase() }
            .map { DiverChoice(it.id, it.name, managed = true, external = it.external) }
    }
    val typed = query.trim()
    val localMatches = remember(typed, cached) {
        if (typed.isEmpty()) cached else cached.filter { it.name.contains(typed, ignoreCase = true) }
    }
    val answer = (search as? DiverSearchState.Found)?.takeIf { it.query == typed }
    val searching = search is DiverSearchState.Searching && search.query == typed
    val failed = search is DiverSearchState.Failed && search.query == typed
    // A typed name asks every Diver while online; the cached matches stand in until the answer, so the list never
    // jumps from empty to full. With nothing typed, the cached managed Divers are the list.
    val results = when {
        !online -> localMatches
        typed.isEmpty() -> cached
        answer != null -> answer.divers.filterNot { it.id in excluded }
        else -> localMatches
    }
    val showSearch = online || cached.isNotEmpty()
    val largeText = LocalDensity.current.fontScale >= LargeTextFontScale
    val asLabel = stringResource(R.string.dive_edit_as_role)
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        // One scroll: the role, the field and the list move together, so the sheet never runs past a 200 % viewport.
        LazyColumn(
            Modifier.fillMaxWidth().testTag("dive_edit_participant_add_scroll"),
            contentPadding = PaddingValues(Spacing.s5),
        ) {
            item {
                Text(
                    stringResource(R.string.dive_edit_add_participant),
                    modifier = Modifier.semantics { heading() },
                    style = DiveHubText.section,
                )
            }
            if (!showSearch) {
                item {
                    Spacer(Modifier.height(Spacing.s2))
                    Text(
                        stringResource(R.string.dive_edit_no_other_divers),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = DiveHubText.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    Spacer(Modifier.height(Spacing.s3))
                    Text(
                        asLabel,
                        style = DiveHubText.label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.s1))
                    FlowRow(
                        Modifier.selectableGroup().semantics { contentDescription = asLabel },
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                    ) {
                        PARTICIPANT_ROLES.forEach { choice ->
                            RoleChoiceChip(
                                label = roleLabel(choice),
                                selected = role == choice,
                                onClick = { role = choice },
                            )
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(Spacing.s4))
                    if (largeText) {
                        Text(
                            stringResource(R.string.dive_edit_find_diver),
                            style = DiveHubText.label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(Spacing.s1))
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { value ->
                            query = value
                            onSearch(value)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("dive_edit_participant_search"),
                        label = if (largeText) {
                            null
                        } else {
                            { Text(stringResource(R.string.dive_edit_find_diver)) }
                        },
                        shape = RoundedCornerShape(Radius.control),
                        singleLine = true,
                        trailingIcon = if (query.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = {
                                        query = ""
                                        onSearch("")
                                    },
                                ) {
                                    DiveHubIcon(
                                        R.drawable.ic_x,
                                        contentDescription = stringResource(R.string.dive_edit_clear_search),
                                    )
                                }
                            }
                        } else {
                            null
                        },
                    )
                    Spacer(Modifier.height(Spacing.s1))
                    Text(
                        stringResource(R.string.dive_edit_divers_shared),
                        style = DiveHubText.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (online && typed.isEmpty() && cached.isEmpty()) {
                    item {
                        AddSheetNote(stringResource(R.string.dive_edit_search_hint))
                    }
                }
                if (!online) {
                    item {
                        AddSheetNote(stringResource(R.string.dive_edit_search_offline))
                    }
                }
                if (searching) {
                    item {
                        AddSheetNote(stringResource(R.string.dive_edit_searching))
                    }
                }
                if (failed) {
                    item {
                        AddSheetNote(stringResource(R.string.dive_edit_search_failed))
                    }
                }
                // A failed search falls back to the cached matches, so it must not also claim that none matched.
                if (failed && typed.isNotEmpty() && results.isEmpty()) {
                    item {
                        AddSheetNote(stringResource(R.string.dive_edit_add_new_web))
                    }
                }
                if (typed.isNotEmpty() && !searching && !failed && results.isEmpty()) {
                    item {
                        AddSheetNote(stringResource(R.string.dive_edit_no_diver_match))
                    }
                    if (online) {
                        item {
                            AddSheetNote(stringResource(R.string.dive_edit_add_new_web))
                        }
                    }
                }
                itemsIndexed(results, key = { _, diver -> diver.id }) { index, diver ->
                    DiverRow(
                        name = diver.name,
                        detail = diverDetail(diver),
                        query = typed,
                        showDivider = index < results.lastIndex,
                        onClick = {
                            onResetSearch()
                            onPick(diver, role)
                        },
                    )
                }
            }
        }
    }
}

/** A short line under the search field; live so TalkBack hears "searching" and its outcome when they arrive. */
@Composable
private fun AddSheetNote(text: String) {
    Spacer(Modifier.height(Spacing.s2))
    Text(
        text,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = DiveHubText.meta,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The role chip: one choice of a radio group, pressed with a check mark and `selected`, never colour alone. */
@Composable
private fun RoleChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radius.control)
    val fill = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    Box(Modifier.heightIn(min = QuietActionTarget), contentAlignment = Alignment.CenterStart) {
        Row(
            Modifier
                .clip(shape)
                .background(fill)
                .border(1.dp, if (selected) fill else MaterialTheme.colorScheme.outline, shape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = Spacing.s3, vertical = Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                DiveHubIcon(
                    R.drawable.ic_check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(RoleChoiceIcon),
                )
                Spacer(Modifier.width(Spacing.s1))
            }
            Text(label, style = DiveHubText.label)
        }
    }
}

/** What the roster says about a Diver beside the name: whose logbook it is in, as the web's add list does. */
@Composable
private fun diverDetail(diver: DiverChoice): String? = when {
    diver.managed -> stringResource(R.string.dive_edit_diver_yours)
    diver.external -> stringResource(R.string.dive_edit_diver_external)
    else -> stringResource(R.string.dive_edit_diver_other_user)
}

@Composable
private fun DiverRow(
    name: String,
    detail: String?,
    query: String,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.control))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .padding(vertical = Spacing.s3)
                .heightIn(min = QuietActionTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(markedName(name, query), style = DiveHubText.body)
                detail?.let {
                    Text(it, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = DiveHubColors.border)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoleSheet(
    person: DiveEditParticipant,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.s5),
        ) {
            Text(
                stringResource(R.string.dive_edit_role_title, person.name),
                modifier = Modifier.semantics { heading() },
                style = DiveHubText.section,
            )
            Spacer(Modifier.height(Spacing.s2))
            HorizontalDivider(color = DiveHubColors.border)
            Column(Modifier.selectableGroup()) {
                PARTICIPANT_ROLES.forEach { role ->
                    RoleRow(
                        label = roleLabel(role),
                        selected = person.role == role,
                        onClick = { onPick(role) },
                    )
                }
            }
        }
    }
}

/** One role in the picker: the whole 48 dp row is the target, the fill and the check mark the current role. */
@Composable
private fun RoleRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.control))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Spacing.s3)
            .heightIn(min = QuietActionTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                DiveHubIcon(R.drawable.ic_check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.width(Spacing.s2))
        Text(label, style = DiveHubText.body)
    }
}

/** The three roles ADR 0028 defines; the order the web's picker uses. */
private val PARTICIPANT_ROLES = listOf("buddy", "guide", "instructor")

@Composable
private fun roleLabel(role: String): String = Formats.role(LocalContext.current, role)


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StartField(
    start: DiveEditStart,
    timeZoneSource: String,
    locale: Locale,
    edited: Boolean,
    recorded: RecordedValue?,
    imperial: Boolean,
    onChange: (DiveEditStart) -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    val local = start.local
    val date = dateText(local, context)
    val time = timeText(local, context)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StackGap)) {
        Column(Modifier.fillMaxWidth()) {
            FormFieldLabel(stringResource(R.string.dive_start))
            Spacer(Modifier.height(FormLabelGap))
            FieldPair(
                first = {
                    PickerField(
                        value = date,
                        onClick = { showDate = true },
                        contentDescription = stringResource(R.string.dive_edit_date),
                        trailingIcon = R.drawable.ic_calendar,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                second = {
                    PickerField(
                        value = time,
                        onClick = { showTime = true },
                        contentDescription = stringResource(R.string.dive_edit_time),
                        trailingIcon = R.drawable.ic_clock,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
            EditedHint(
                edited = edited,
                field = DiveValue.STARTS_AT,
                recorded = recorded,
                locale = locale,
                imperial = imperial,
                onReset = onReset,
            )
        }
        Column(Modifier.fillMaxWidth()) {
            FormFieldLabel(stringResource(R.string.dive_edit_utc_offset))
            Spacer(Modifier.height(FormLabelGap))
            UtcOffsetStepper(start = start, onChange = onChange)
            timeZoneNote(timeZoneSource, edited)?.let { origin ->
                Text(
                    timeZoneText(context, origin),
                    modifier = Modifier.padding(top = Spacing.s1),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = local.toInstant(TimeZone.UTC).toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            shape = RoundedCornerShape(Radius.sheet),
            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { millis ->
                        val date = kotlin.time.Instant.fromEpochMilliseconds(millis)
                            .toLocalDateTime(TimeZone.UTC)
                        onChange(
                            start.copy(
                                local = LocalDateTime(
                                    date.year,
                                    date.monthNumber,
                                    date.dayOfMonth,
                                    local.hour,
                                    local.minute,
                                ),
                            ),
                        )
                    }
                    showDate = false
                }) { Text(stringResource(R.string.dive_edit_set)) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) {
                    Text(stringResource(R.string.dive_edit_cancel))
                }
            },
        ) {
            DatePicker(
                state = picker,
                colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            )
        }
    }
    if (showTime) {
        val picker = rememberTimePickerState(
            initialHour = local.hour,
            initialMinute = local.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            shape = RoundedCornerShape(Radius.sheet),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.dive_edit_time)) },
            text = {
                TimePicker(
                    state = picker,
                    colors = TimePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(
                        start.copy(
                            local = LocalDateTime(
                                local.year,
                                local.monthNumber,
                                local.dayOfMonth,
                                picker.hour,
                                picker.minute,
                            ),
                        ),
                    )
                    showTime = false
                }) { Text(stringResource(R.string.dive_edit_set)) }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) {
                    Text(stringResource(R.string.dive_edit_cancel))
                }
            },
        )
    }
}

@Composable
private fun UtcOffsetStepper(start: DiveEditStart, onChange: (DiveEditStart) -> Unit) {
    val shape = RoundedCornerShape(Radius.control)
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.border(FieldBorderWidth, MaterialTheme.colorScheme.outline, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormIconAction(
            icon = R.drawable.ic_minus,
            label = stringResource(R.string.dive_edit_offset_decrease),
            onClick = { onChange(start.copy(utcOffsetSeconds = start.utcOffsetSeconds - OFFSET_STEP)) },
            tint = ink,
            enabled = start.utcOffsetSeconds > MIN_OFFSET_SECONDS,
        )
        Text(
            utcOffsetText(start.utcOffsetSeconds).orEmpty(),
            modifier = Modifier.widthIn(min = StepperValueMinWidth),
            style = DiveHubText.body,
            color = ink,
            textAlign = TextAlign.Center,
        )
        FormIconAction(
            icon = R.drawable.ic_plus,
            label = stringResource(R.string.dive_edit_offset_increase),
            onClick = { onChange(start.copy(utcOffsetSeconds = start.utcOffsetSeconds + OFFSET_STEP)) },
            tint = ink,
            enabled = start.utcOffsetSeconds < MAX_OFFSET_SECONDS,
        )
    }
}

@Composable
private fun EditedHint(
    draft: DiveEditDraft,
    field: DiveValue,
    locale: Locale,
    imperial: Boolean,
    onReset: (DiveValue) -> Unit,
) {
    EditedHint(
        edited = draft.isEdited(field),
        field = field,
        recorded = draft.recordedValue(field),
        locale = locale,
        imperial = imperial,
        onReset = { onReset(field) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditedHint(
    edited: Boolean,
    field: DiveValue,
    recorded: RecordedValue?,
    locale: Locale,
    imperial: Boolean,
    onReset: () -> Unit,
) {
    if (!edited) return
    val context = LocalContext.current
    val recordedText = recorded?.let { DiveDetailText.recordedText(context, field, it, locale, imperial) }
    val text = recordedText?.let { context.getString(R.string.dive_edited_value, it) }
        ?: stringResource(R.string.dive_edit_edited)
    FlowRow(
        Modifier.fillMaxWidth().padding(top = TightGap),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (recordedText != null) {
            Button(
                stringResource(R.string.dive_edit_use_recording),
                onReset,
                variant = ButtonVariant.Quiet,
                small = true,
            )
        }
    }
}

@Composable
private fun NumberValueField(
    label: String,
    unit: String,
    initial: String,
    resetToken: Int,
    onChange: (String) -> Unit,
) {
    var text by remember(resetToken) { mutableStateOf(initial) }
    NumberField(
        value = text,
        onValueChange = {
            text = it
            onChange(it)
        },
        label = label,
        unit = unit,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun WeightingFields(
    draft: DiveEditDraft,
    imperial: Boolean,
    locale: Locale,
    resetToken: Int,
    onEdit: ((DiveEditDraft) -> DiveEditDraft) -> Unit,
) {
    val suit = draft.suit
    val weighting = draft.weighting
    val hasLeadData = draft.lead.any { it.amountKg != null || it.placement != null }
    var revealLead by remember { mutableStateOf(false) }
    val showDetails = suit != null || weighting != null || hasLeadData || revealLead
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StackGap)) {
        ChoiceChips(label = stringResource(R.string.dive_suit)) {
            EditChip(
                label = stringResource(R.string.dive_edit_not_known),
                selected = suit == null,
                onClick = { onEdit { it.setSuit(null) } },
            )
            SuitType.entries.forEach { type ->
                EditChip(
                    label = stringResource(type.label),
                    selected = suit?.type == type.wire,
                    onClick = {
                        onEdit {
                            it.setSuit(
                                DiveEditSuit(
                                    type = type.wire,
                                    thicknessMm = suit?.thicknessMm.takeIf { type.hasThickness },
                                    hood = suit?.hood.takeIf { type.worn },
                                    undergarment = suit?.undergarment.takeIf { type.wire == "drysuit" },
                                ),
                            )
                        }
                    },
                )
            }
        }
        suit?.let { current ->
            if (current.hasThickness) {
                var text by remember(resetToken, current.type) {
                    mutableStateOf(current.thicknessMm?.let { editNumber(it, locale) }.orEmpty())
                }
                NumberField(
                    value = text,
                    onValueChange = { value ->
                        text = value
                        onEdit { it.setSuit(current.copy(thicknessMm = parseEditDouble(value))) }
                    },
                    label = stringResource(R.string.dive_edit_thickness),
                    unit = stringResource(R.string.dive_edit_unit_mm),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (current.worn) {
                ChoiceChips(label = stringResource(R.string.dive_edit_hood)) {
                    EditChip(
                        label = stringResource(R.string.dive_edit_not_said),
                        selected = current.hood == null,
                        onClick = { onEdit { it.setSuit(current.copy(hood = null)) } },
                    )
                    EditChip(
                        label = stringResource(R.string.dive_edit_hood_yes),
                        selected = current.hood == true,
                        onClick = { onEdit { it.setSuit(current.copy(hood = true)) } },
                    )
                    EditChip(
                        label = stringResource(R.string.dive_edit_hood_no),
                        selected = current.hood == false,
                        onClick = { onEdit { it.setSuit(current.copy(hood = false)) } },
                    )
                }
            }
            if (current.type == "drysuit") {
                ChoiceChips(label = stringResource(R.string.dive_edit_undergarment)) {
                    EditChip(
                        label = stringResource(R.string.dive_edit_not_said),
                        selected = current.undergarment == null,
                        onClick = { onEdit { it.setSuit(current.copy(undergarment = null)) } },
                    )
                    EditChip(
                        label = stringResource(R.string.dive_undergarment_light),
                        selected = current.undergarment == "light",
                        onClick = { onEdit { it.setSuit(current.copy(undergarment = "light")) } },
                    )
                    EditChip(
                        label = stringResource(R.string.dive_undergarment_medium),
                        selected = current.undergarment == "medium",
                        onClick = { onEdit { it.setSuit(current.copy(undergarment = "medium")) } },
                    )
                    EditChip(
                        label = stringResource(R.string.dive_undergarment_heavy),
                        selected = current.undergarment == "heavy",
                        onClick = { onEdit { it.setSuit(current.copy(undergarment = "heavy")) } },
                    )
                }
            }
        }
        LeadFields(
            lead = draft.lead,
            imperial = imperial,
            locale = locale,
            showEntries = showDetails,
            onAdd = {
                if (!showDetails) {
                    if (draft.lead.isEmpty()) onEdit { it.setLead(listOf(DiveEditLead())) }
                    revealLead = true
                } else {
                    onEdit { it.setLead(it.lead + DiveEditLead()) }
                }
            },
            onEdit = onEdit,
        )
        if (showDetails) {
            ChoiceChips(label = stringResource(R.string.dive_feedback)) {
                EditChip(
                    label = stringResource(R.string.dive_edit_not_said),
                    selected = weighting == null,
                    onClick = { onEdit { it.setWeighting(null) } },
                )
                EditChip(
                    label = stringResource(R.string.dive_edit_felt_right),
                    selected = weighting?.felt == "right",
                    onClick = { onEdit { it.setWeighting(DiveEditWeighting(felt = "right")) } },
                )
                EditChip(
                    label = stringResource(R.string.dive_edit_felt_too_heavy),
                    selected = weighting?.felt == "too_heavy",
                    onClick = {
                        onEdit {
                            it.setWeighting(DiveEditWeighting(felt = "too_heavy", amountKg = weighting?.amountKg))
                        }
                    },
                )
                EditChip(
                    label = stringResource(R.string.dive_edit_felt_too_light),
                    selected = weighting?.felt == "too_light",
                    onClick = {
                        onEdit {
                            it.setWeighting(DiveEditWeighting(felt = "too_light", amountKg = weighting?.amountKg))
                        }
                    },
                )
            }
            val felt = weighting?.felt
            if (felt != null && felt != "right") {
                var text by remember(resetToken, felt) {
                    mutableStateOf(weighting.amountKg?.let { editNumber(massIn(it, imperial), locale) }.orEmpty())
                }
                NumberField(
                    value = text,
                    onValueChange = { value ->
                        text = value
                        onEdit {
                            it.setWeighting(
                                DiveEditWeighting(
                                    felt = felt,
                                    amountKg = parseEditDouble(value)?.let { amount ->
                                        massFromDisplay(amount, imperial)
                                    },
                                ),
                            )
                        }
                    },
                    label = stringResource(R.string.dive_edit_felt_amount),
                    unit = if (imperial) {
                        stringResource(R.string.dive_edit_unit_pounds)
                    } else {
                        stringResource(R.string.dive_edit_unit_kilograms)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MoreActionsNote() {
    // The verbs are not implemented yet, so the page says so instead of showing dead buttons.
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Spacing.s4),
        )
        Text(
            stringResource(R.string.dive_edit_more_online),
            style = MoreNoteStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SitePickerSheet(
    sites: List<dev.divehub.shared.store.DiveSite>,
    selected: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val matching = remember(query, sites) {
        if (query.isBlank()) {
            sites
        } else {
            sites.filter { it.name.contains(query.trim(), ignoreCase = true) }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(Spacing.s5)) {
            Text(
                stringResource(R.string.dive_edit_site_title),
                modifier = Modifier.semantics { heading() },
                style = DiveHubText.section,
            )
            Spacer(Modifier.height(Spacing.s3))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.dive_edit_find_site)) },
                shape = RoundedCornerShape(Radius.control),
                singleLine = true,
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            DiveHubIcon(
                                R.drawable.ic_x,
                                contentDescription = stringResource(R.string.dive_edit_clear_search),
                            )
                        }
                    }
                } else {
                    null
                },
            )
            if (query.isNotBlank() && matching.isEmpty()) {
                Spacer(Modifier.height(Spacing.s2))
                Text(
                    stringResource(R.string.dive_edit_no_match),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.s2))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = SHEET_MAX_HEIGHT_DP.dp)) {
                if (query.isBlank()) {
                    item {
                        SiteRow(
                            name = stringResource(R.string.dive_edit_no_site),
                            query = "",
                            selected = selected == null,
                            showDivider = matching.isNotEmpty(),
                            onClick = { onPick(null) },
                        )
                    }
                }
                itemsIndexed(matching, key = { _, site -> site.id }) { index, site ->
                    SiteRow(
                        name = site.name,
                        query = query.trim(),
                        selected = selected == site.id,
                        showDivider = index < matching.lastIndex,
                        onClick = { onPick(site.id) },
                    )
                }
            }
        }
    }
}

/** A site the User can pick: the whole 48 dp row is the target, the check is an icon and `selected` is on the row. */
@Composable
private fun SiteRow(
    name: String,
    query: String,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.control))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                .selectable(selected = selected, role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = Spacing.s2, vertical = Spacing.s3)
                .heightIn(min = QuietActionTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (selected) {
                    DiveHubIcon(
                        R.drawable.ic_check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.s2))
            Text(markedName(name, query), style = DiveHubText.body)
        }
        if (showDivider) {
            HorizontalDivider(color = DiveHubColors.border)
        }
    }
}

private fun markedName(name: String, query: String): AnnotatedString {
    val start = name.indexOf(query, ignoreCase = true)
    if (query.isEmpty() || start < 0) return AnnotatedString(name)
    return buildAnnotatedString {
        append(name.substring(0, start))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(name.substring(start, start + query.length))
        }
        append(name.substring(start + query.length))
    }
}

private enum class SuitType(
    val wire: String,
    val label: Int,
    val worn: Boolean,
    val hasThickness: Boolean,
) {
    NONE("none", R.string.tools_suit_none, false, false),
    SKIN("skin", R.string.tools_suit_skin, true, false),
    WETSUIT("wetsuit", R.string.tools_suit_wetsuit, true, true),
    SEMIDRY("semidry", R.string.tools_suit_semidry, true, true),
    DRYSUIT("drysuit", R.string.tools_suit_drysuit, true, false),
}

private fun dateText(local: LocalDateTime, context: android.content.Context): String {
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = context.getString(R.string.dive_edit_date_pattern)
    return java.time.LocalDateTime
        .of(local.year, local.monthNumber, local.dayOfMonth, local.hour, local.minute)
        .format(DateTimeFormatter.ofPattern(pattern, locale))
}

private fun timeText(local: LocalDateTime, context: android.content.Context): String {
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = context.getString(R.string.dive_edit_time_pattern)
    return java.time.LocalDateTime
        .of(local.year, local.monthNumber, local.dayOfMonth, local.hour, local.minute)
        .format(DateTimeFormatter.ofPattern(pattern, locale))
}
