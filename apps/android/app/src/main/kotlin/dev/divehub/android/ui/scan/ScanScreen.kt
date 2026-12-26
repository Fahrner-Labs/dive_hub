package dev.divehub.android.ui.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.KitSpinner
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.LocalQuietActionAlignment
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.PressFocusStyle
import dev.divehub.android.ui.components.QuietActionTarget
import dev.divehub.android.ui.components.TextField
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.TileSurface
import dev.divehub.android.ui.components.rememberPressFocus
import dev.divehub.android.ui.findActivity
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.store.ScanResult
import dev.divehub.shared.store.ScanStatus
import dev.divehub.shared.write.ReadChange
import dev.divehub.shared.write.ReadCode
import dev.divehub.shared.write.ReadCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The frame's page gutter and top gap, 14 dp on a phone (F7 scan). */
private val ScanGutter = Spacing.s4 - Spacing.s1 / 2

/** The frame's 20 dp gap above a group heading. */
private val ScanHeadingTop = Spacing.s4 + Spacing.s1

/** The results tile's compact top and bottom inset; each result block carries its own 14 dp padding. */
private val ScanResultsInset = Spacing.s1 / 2

/** One result block's vertical padding, and the gap between its children. */
private val ScanResultVerticalPadding = Spacing.s4 - Spacing.s1 / 2
private val ScanResultGap = Spacing.s3 / 2

/** One hairline between two result blocks and between two changes. */
private val ScanHairlineHeight = Spacing.s1 / 4

/** A scanned change: its arrow and the gap around it. */
private val ScanChangeIcon = Spacing.s4
private val ScanChangeGap = Spacing.s2
private val ScanChangeVerticalGap = Spacing.s1 / 2
private val ScanChangeVerticalPadding = Spacing.s3 / 2

/** An outcome line's level shape and its gap to the text. */
private val ScanOutcomeIcon = Spacing.s4 + Spacing.s1
private val ScanOutcomeGap = Spacing.s3 - Spacing.s1 / 2

/** The candidate radio's ring, dot and target from the kit sheet. */
private val ScanRadioSize = Spacing.s5 - Spacing.s1 / 2
private val ScanRadioDot = Spacing.s3 - Spacing.s1 / 2
private val ScanRadioStroke = Spacing.s1 / 2
private val ScanRadioTarget = QuietActionTarget

/** The paste field's frame height. */
private val ScanPasteMinHeight = Spacing.s7 * 2

private val ScanOfflineErrorCodes = setOf(ErrorCodes.NO_ANSWER, ErrorCodes.SERVER_ERROR)
private val ScanWarningErrorCodes = setOf(
    ScanErrors.CAMERA_MISSING,
    ScanErrors.CAMERA_DENIED,
    ScanErrors.CAMERA_BLOCKED,
    ScanErrors.CAMERA_BUSY,
    ScanErrors.NO_CODE_IN_PICTURE,
)

private val ScanGroupHeadingStyle: TextStyle = DiveHubText.meta.copy(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

private val ScanIntroStyle: TextStyle = DiveHubText.meta.copy(fontSize = 13.sp, lineHeight = 18.sp)

private val ScanResultNameStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 17.sp, lineHeight = 22.sp)

private val ScanResultTextStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 20.sp)

private val ScanEmptyStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 21.sp)

private val ScanChangeStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 18.sp)

private val ScanChangeStrongStyle: TextStyle = ScanChangeStyle.copy(fontWeight = FontWeight.Medium)

private val ScanRadioLabelStyle: TextStyle = DiveHubText.body.copy(fontSize = 15.sp, lineHeight = 20.sp)

/**
 * The scanner (T11): a code in front of the camera, a picture of one, or its text pasted. A code is never parsed here:
 * it is queued as the server's to read, so a scan with no signal waits and resolves when the server answers. Taking a
 * person's code and creating a Dive centre from its code are writes, so they ride the same queue (ADR 0084).
 *
 * The screen is rebuilt from the kit in S7a (F7 frames, A-26): the read area and Scans are kit tiles, camera failures
 * are kit notices, outcomes are quiet status lines with a level shape, and candidates are 48 dp radio rows.
 */
@Composable
fun ScanRoute(viewModel: ScanViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var live by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.start() }

    fun readPicture(uri: Uri) {
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use(QrImageDecoder::decode) }.getOrNull()
            }
            if (text.isNullOrBlank()) viewModel.pictureWithoutCode() else viewModel.scan(text)
        }
    }

    val pictures = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) readPicture(uri)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val canAskAgain = context.findActivity()?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
        } == true
        when (cameraPermission(granted, canAskAgain)) {
            CameraPermission.Granted -> live = true
            CameraPermission.Denied -> viewModel.cameraDenied()
            CameraPermission.Blocked -> viewModel.cameraBlocked()
        }
    }

    fun openLiveScanner() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            live = true
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }

    if (live) {
        // The camera owns the screen until it closes: the scanner is not composed behind it, so TalkBack has one
        // screen. Back leaves the preview, not the scanner.
        BackHandler { live = false }
        CameraScanner(
            onCode = { text ->
                live = false
                viewModel.scan(text)
            },
            onFailure = { failure ->
                live = false
                when (failure) {
                    CameraFailure.Blocked -> viewModel.cameraBlocked()
                    CameraFailure.Busy -> viewModel.cameraBusy()
                    CameraFailure.Missing -> viewModel.noCameraAvailable()
                }
            },
            onClose = { live = false },
        )
        return
    }

    ScanScreen(
        state = state,
        onBack = onBack,
        onLiveScan = ::openLiveScanner,
        onImage = { pictures.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onScan = viewModel::scan,
        onTake = viewModel::take,
        onCreateCentre = viewModel::createCentre,
        onSync = viewModel::syncNow,
        onDismiss = viewModel::dismiss,
        onClearError = viewModel::clearError,
        onOpenSettings = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        },
    )
}

@Composable
fun ScanScreen(
    state: ScanUiState,
    onBack: () -> Unit,
    onLiveScan: () -> Unit,
    onImage: () -> Unit,
    onScan: (String) -> Unit,
    onTake: (ScanResult, String?, Boolean) -> Unit,
    onCreateCentre: (ScanResult, ReadCode) -> Unit,
    onSync: () -> Unit,
    onDismiss: (ScanResult) -> Unit,
    onClearError: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pasted by rememberSaveable { mutableStateOf("") }
    var pasteOpen by rememberSaveable { mutableStateOf(false) }
    fun readPasted() {
        if (pasted.isNotBlank()) {
            onScan(pasted)
            pasted = ""
            pasteOpen = false
        }
    }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.scan_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(start = ScanGutter, end = ScanGutter, top = ScanGutter, bottom = Spacing.s5)
                .testTag("scan_scroll"),
        ) {
            if (state.error != null) {
                ScanErrorNotice(
                    code = state.error,
                    onClose = onClearError,
                    onOpenSettings = onOpenSettings,
                )
            } else {
                Text(
                    stringResource(R.string.scan_intro),
                    style = ScanIntroStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(ScanHeadingTop))
            ScanSectionHeading(stringResource(R.string.scan_section_read))
            Spacer(Modifier.height(Spacing.s2))
            ReadTile(
                error = state.error,
                pendingDecision = scanHasPendingDecision(state.results),
                pasteOpen = pasteOpen,
                pasted = pasted,
                onPastedChange = { pasted = it },
                onTogglePaste = { pasteOpen = !pasteOpen },
                onReadPasted = ::readPasted,
                onLiveScan = onLiveScan,
                onImage = onImage,
            )

            Spacer(Modifier.height(ScanHeadingTop))
            ScanSectionHeading(stringResource(R.string.scan_section_results))
            Spacer(Modifier.height(Spacing.s2))
            ScansTile(
                state = state,
                onTake = onTake,
                onCreateCentre = onCreateCentre,
                onDismiss = onDismiss,
                onSync = onSync,
            )
        }
    }
}

@Composable
private fun ScanSectionHeading(title: String) {
    Text(
        title,
        modifier = Modifier
            .padding(horizontal = Spacing.s1)
            .semantics { heading() },
        style = ScanGroupHeadingStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Camera failures and failed reads as a kit notice with a quiet Close and, for a blocked permission, the Android
 * settings shortcut. A missing/blocked camera and a picture with no code are warnings, an offline wait is info with
 * the cloud-off shape, and any other failure is danger.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanErrorNotice(code: String, onClose: () -> Unit, onOpenSettings: () -> Unit) {
    val offline = code in ScanOfflineErrorCodes
    val level = when {
        offline -> NoticeLevel.Info
        code in ScanWarningErrorCodes -> NoticeLevel.Warning
        else -> NoticeLevel.Danger
    }
    Notice(
        text = scanErrorText(code).replaceFirstChar { it.titlecase() },
        level = level,
        icon = if (offline) R.drawable.ic_cloud_off else null,
        announce = true,
        footer = {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s1),
            ) {
                CompositionLocalProvider(
                    LocalButtonStartEdge provides true,
                    LocalQuietActionAlignment provides Alignment.CenterStart,
                ) {
                    Button(stringResource(R.string.scan_error_dismiss), onClick = onClose, variant = ButtonVariant.Quiet)
                    if (code == ScanErrors.CAMERA_BLOCKED) {
                        Button(
                            stringResource(R.string.scan_open_settings),
                            onClick = onOpenSettings,
                            variant = ButtonVariant.Quiet,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun ReadTile(
    error: String?,
    pendingDecision: Boolean,
    pasteOpen: Boolean,
    pasted: String,
    onPastedChange: (String) -> Unit,
    onTogglePaste: () -> Unit,
    onReadPasted: () -> Unit,
    onLiveScan: () -> Unit,
    onImage: () -> Unit,
) {
    val pictureOnly = scanReadChoice(error) == ScanReadChoice.PictureOnly
    // One loud button per screen: while a result waits for a decision, its action leads and the camera drops back.
    val picturePrimary = pictureOnly && !pendingDecision
    Tile {
        if (!pictureOnly) {
            Button(
                text = stringResource(R.string.scan_live),
                onClick = onLiveScan,
                modifier = Modifier.fillMaxWidth(),
                variant = if (pendingDecision) ButtonVariant.Secondary else ButtonVariant.Primary,
                icon = R.drawable.ic_camera,
            )
        }
        Button(
            text = stringResource(R.string.scan_image),
            onClick = onImage,
            modifier = Modifier.fillMaxWidth(),
            variant = if (picturePrimary) ButtonVariant.Primary else ButtonVariant.Secondary,
            icon = R.drawable.ic_image,
        )
        Button(
            text = stringResource(R.string.scan_paste_show),
            onClick = onTogglePaste,
            variant = ButtonVariant.Quiet,
            expanded = pasteOpen,
        )
        if (pasteOpen) {
            TextField(
                value = pasted,
                onValueChange = onPastedChange,
                label = stringResource(R.string.scan_paste_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minHeight = ScanPasteMinHeight,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onReadPasted() }),
            )
            Button(
                text = stringResource(R.string.scan_read),
                onClick = onReadPasted,
                variant = ButtonVariant.Quiet,
                enabled = pasted.isNotBlank(),
                disabledReason = if (pasted.isBlank()) stringResource(R.string.scan_paste_reason) else null,
            )
        }
    }
}

@Composable
private fun ScansTile(
    state: ScanUiState,
    onTake: (ScanResult, String?, Boolean) -> Unit,
    onCreateCentre: (ScanResult, ReadCode) -> Unit,
    onDismiss: (ScanResult) -> Unit,
    onSync: () -> Unit,
) {
    if (state.results.isEmpty()) {
        Tile {
            when {
                state.busy || state.pending > 0 -> ScanWaitBlock(
                    pending = state.pending,
                    busy = state.busy,
                    onSync = onSync,
                )
                else -> Text(
                    stringResource(R.string.scan_empty),
                    style = ScanEmptyStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }
    TileSurface(
        contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = ScanResultsInset),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        val hasStatus = state.busy || state.pending > 0
        if (hasStatus) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = ScanResultVerticalPadding),
            ) {
                ScanWaitBlock(pending = state.pending, busy = state.busy, onSync = onSync)
            }
        }
        val loudId = scanLoudResultId(state.results)
        state.results.forEachIndexed { index, result ->
            ScanResultBlock(
                result = result,
                showTopDivider = index > 0 || hasStatus,
                loudAction = result.id == loudId,
                onTake = onTake,
                onCreateCentre = onCreateCentre,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun ScanWaitBlock(pending: Int, busy: Boolean, onSync: () -> Unit) {
    val label = if (pending > 0) {
        pluralStringResource(R.plurals.scan_waiting, pending, pending)
    } else {
        stringResource(R.string.scan_syncing)
    }
    if (busy) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KitSpinner(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = label,
            )
            Text(
                label,
                modifier = Modifier.weight(1f, fill = false),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(ScanOutcomeGap),
            verticalAlignment = Alignment.Top,
        ) {
            DiveHubIcon(
                icon = R.drawable.ic_cloud_off,
                contentDescription = null,
                modifier = Modifier.size(ScanOutcomeIcon),
                tint = DiveHubColors.info,
            )
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = ScanResultTextStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        CompositionLocalProvider(
            LocalButtonStartEdge provides true,
            LocalQuietActionAlignment provides Alignment.CenterStart,
        ) {
            Button(stringResource(R.string.scan_sync_now), onClick = onSync, variant = ButtonVariant.Quiet)
        }
    }
}

@Composable
private fun ScanResultBlock(
    result: ScanResult,
    showTopDivider: Boolean,
    loudAction: Boolean,
    onTake: (ScanResult, String?, Boolean) -> Unit,
    onCreateCentre: (ScanResult, ReadCode) -> Unit,
    onDismiss: (ScanResult) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        if (showTopDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(ScanHairlineHeight)
                    .background(DiveHubColors.border),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = ScanResultVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(ScanResultGap),
        ) {
            val read = ReadCodes.parse(result)
            when (result.status) {
                ScanStatus.Read -> if (read != null) {
                    ReadResult(
                        result,
                        read,
                        loudAction = loudAction,
                        onTake = onTake,
                        onCreateCentre = onCreateCentre,
                        onDismiss = onDismiss,
                    )
                } else {
                    OutcomeLine(NoticeLevel.Danger, R.drawable.ic_octagon_alert, stringResource(R.string.scan_error_generic).replaceFirstChar { it.titlecase() })
                    Dismiss(result, onDismiss)
                }
                ScanStatus.Created -> {
                    OutcomeLine(
                        NoticeLevel.Good,
                        R.drawable.ic_circle_check,
                        stringResource(
                            if (result.kind == "centre") R.string.scan_result_created_centre else R.string.scan_result_created_diver,
                            result.name ?: "",
                        ),
                    )
                    Dismiss(result, onDismiss)
                }
                ScanStatus.Existing -> {
                    OutcomeLine(
                        NoticeLevel.Info,
                        R.drawable.ic_info,
                        stringResource(
                            if (result.kind == "centre") R.string.scan_result_existing_centre else R.string.scan_result_existing_diver,
                            result.name ?: "",
                        ),
                    )
                    Dismiss(result, onDismiss)
                }
                ScanStatus.Failed -> {
                    OutcomeLine(
                        NoticeLevel.Warning,
                        R.drawable.ic_triangle_alert,
                        stringResource(R.string.scan_result_failed, scanErrorText(result.errorCode)),
                    )
                    Dismiss(result, onDismiss)
                }
            }
        }
    }
}

@Composable
private fun ReadResult(
    result: ScanResult,
    read: ReadCode,
    loudAction: Boolean,
    onTake: (ScanResult, String?, Boolean) -> Unit,
    onCreateCentre: (ScanResult, ReadCode) -> Unit,
    onDismiss: (ScanResult) -> Unit,
) {
    val actionVariant = if (loudAction) ButtonVariant.Primary else ButtonVariant.Secondary
    if (read.isCentre) {
        ResultLabel(stringResource(R.string.scan_centre_result))
        ResultName(read.name.orEmpty())
        read.centreNumber?.let { ResultMeta(stringResource(R.string.scan_centre_number, it)) }
        val existing = read.existing
        if (existing != null) {
            ResultText(stringResource(R.string.scan_centre_here, existing.name))
        } else {
            Button(
                text = stringResource(R.string.scan_add_centre),
                onClick = { onCreateCentre(result, read) },
                variant = actionVariant,
            )
        }
        Dismiss(result, onDismiss)
        return
    }

    ResultLabel(stringResource(if (read.kind == "professional") R.string.scan_professional_result else R.string.scan_buddy_result))
    ResultName(read.personName.ifEmpty { read.name.orEmpty() })
    val existing = read.existing
    if (existing != null) {
        if (existing.changes.isEmpty()) {
            ResultText(stringResource(R.string.scan_nothing_to_change, existing.name))
        } else {
            ResultText(stringResource(R.string.scan_changes))
            Column(Modifier.fillMaxWidth()) {
                existing.changes.forEachIndexed { index, change ->
                    ChangeBlock(change, showTopDivider = index > 0)
                }
            }
            if (existing.canEdit) {
                Button(
                    text = stringResource(R.string.scan_update_diver, existing.name),
                    onClick = { onTake(result, existing.id, false) },
                    variant = actionVariant,
                )
            } else {
                ResultMeta(stringResource(R.string.scan_not_yours, existing.name))
            }
        }
        Dismiss(result, onDismiss)
        return
    }

    ResultText(stringResource(if (read.candidates.isEmpty()) R.string.scan_who else R.string.scan_who_candidates))
    // No candidate is preselected: a code that belongs to someone here must not be taken with one tap by accident.
    // The new-Diver option starts selected, so the fallback is the explicit choice about this person.
    var choice by remember(result.id) { mutableStateOf<String?>(null) }
    if (read.candidates.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().selectableGroup()) {
            read.candidates.forEach { candidate ->
                ScanRadioRow(
                    label = stringResource(R.string.scan_give_to, candidate.name),
                    selected = choice == candidate.id,
                    onSelect = { choice = candidate.id },
                )
            }
            ScanRadioRow(
                label = stringResource(R.string.scan_new_diver, read.personName),
                selected = choice == null,
                onSelect = { choice = null },
            )
        }
    }
    Button(
        text = if (choice == null) stringResource(R.string.scan_add_diver) else stringResource(R.string.scan_add),
        onClick = { onTake(result, choice, choice == null) },
        variant = actionVariant,
    )
    Dismiss(result, onDismiss)
}

@Composable
private fun ResultLabel(text: String) {
    Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ResultName(text: String) {
    Text(
        text,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = ScanResultNameStyle,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ResultText(text: String) {
    Text(text, style = ScanResultTextStyle, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun ResultMeta(text: String) {
    Text(text, style = ScanResultTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun OutcomeLine(level: NoticeLevel, @DrawableRes icon: Int, text: String) {
    val tint = when (level) {
        NoticeLevel.Info -> DiveHubColors.info
        NoticeLevel.Good -> DiveHubColors.good
        NoticeLevel.Warning -> DiveHubColors.warn
        NoticeLevel.Danger -> DiveHubColors.danger
    }
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(ScanOutcomeGap),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = icon,
            contentDescription = null,
            modifier = Modifier.size(ScanOutcomeIcon),
            tint = tint,
        )
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = ScanResultTextStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun Dismiss(result: ScanResult, onDismiss: (ScanResult) -> Unit) {
    Button(
        text = stringResource(R.string.scan_dismiss),
        onClick = { onDismiss(result) },
        variant = ButtonVariant.Quiet,
        small = true,
    )
}

/**
 * One candidate answer: a 48 dp row with the kit's 22 dp ring and 10 dp accent dot, the whole row the target, with
 * press and focus. A code with no candidates drops the radio group entirely (F7).
 */
@Composable
private fun ScanRadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val pressFocus = rememberPressFocus(interactions, style = PressFocusStyle.Row)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ScanRadioTarget)
            .then(pressFocus.focus)
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .semantics(mergeDescendants = true) {}
            .then(pressFocus.draw),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScanRadioMark(selected = selected)
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = ScanRadioLabelStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ScanRadioMark(selected: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    val ring = if (selected) accent else MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .size(ScanRadioSize)
            .border(ScanRadioStroke, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.size(ScanRadioDot).background(accent, CircleShape))
        }
    }
}

/**
 * One change: the field label above the old value, a decorative Lucide arrow, then the new value in medium weight.
 * The arrow replaces the text arrow so it scales with the font and stays out of TalkBack (icons.md).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChangeBlock(change: ReadChange, showTopDivider: Boolean) {
    val from = change.from ?: stringResource(R.string.scan_not_set)
    Column(Modifier.fillMaxWidth()) {
        if (showTopDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(ScanHairlineHeight)
                    .background(DiveHubColors.border),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = ScanChangeVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(ScanChangeVerticalGap),
        ) {
            Text(
                changeField(change.field),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ScanChangeGap),
                verticalArrangement = Arrangement.spacedBy(ScanChangeVerticalGap),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(from, style = ScanChangeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DiveHubIcon(
                    icon = R.drawable.ic_arrow_right,
                    contentDescription = null,
                    modifier = Modifier.size(ScanChangeIcon),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(change.to, style = ScanChangeStrongStyle, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun changeField(field: String): String = when (field) {
    "firstName" -> stringResource(R.string.scan_field_first_name)
    "lastName" -> stringResource(R.string.scan_field_last_name)
    "email" -> stringResource(R.string.scan_field_email)
    "leaderNumber" -> stringResource(R.string.scan_field_leader_number)
    else -> field
}

/** Whether a stored read still waits for the User to choose an action. */
internal fun scanNeedsDecision(result: ScanResult): Boolean {
    val read = ReadCodes.parse(result) ?: return false
    if (read.isCentre) return read.existing == null
    val existing = read.existing ?: return true
    return existing.canEdit && existing.changes.isNotEmpty()
}

/**
 * The one result whose action is the screen's loud button: the first result still waiting for a decision (one loud
 * button per screen). Later pending results keep their action but quieter.
 */
internal fun scanLoudResultId(results: List<ScanResult>): Long? = results.firstOrNull(::scanNeedsDecision)?.id

internal fun scanHasPendingDecision(results: List<ScanResult>): Boolean = results.any(::scanNeedsDecision)

/** Which read action leads for a given failure; only what can work stays loud. */
internal enum class ScanReadChoice { CameraPrimary, PictureOnly }

internal fun scanReadChoice(error: String?): ScanReadChoice = when (error) {
    // The live scanner cannot work with no camera or a blocked permission; the picture is the only way on.
    ScanErrors.CAMERA_MISSING, ScanErrors.CAMERA_BLOCKED -> ScanReadChoice.PictureOnly
    // The soft denial can ask again, so the live retry stays first beside the picture.
    else -> ScanReadChoice.CameraPrimary
}

/** How a camera permission request ended; only an answer Android will not ask again is a block. */
internal enum class CameraPermission { Granted, Denied, Blocked }

internal fun cameraPermission(granted: Boolean, canAskAgain: Boolean): CameraPermission = when {
    granted -> CameraPermission.Granted
    // Android still asks again after a soft denial; only a permanent one needs the system settings.
    canAskAgain -> CameraPermission.Denied
    else -> CameraPermission.Blocked
}

@Composable
private fun scanErrorText(code: String?): String = when (code) {
    "code_not_recognised" -> stringResource(R.string.scan_error_not_recognised)
    "centre_external_id_taken" -> stringResource(R.string.scan_error_centre_taken)
    "diver_choice_needed" -> stringResource(R.string.scan_error_choice)
    "diver_has_other_account" -> stringResource(R.string.scan_error_other_account)
    "diver_external_id_taken" -> stringResource(R.string.scan_error_taken_by)
    "code_not_a_person" -> stringResource(R.string.scan_error_not_person)
    ErrorCodes.NO_ANSWER, ErrorCodes.SERVER_ERROR -> stringResource(R.string.scan_error_offline)
    ScanErrors.NO_CODE_IN_PICTURE -> stringResource(R.string.scan_error_no_code)
    ScanErrors.CAMERA_MISSING -> stringResource(R.string.scan_error_camera_missing)
    ScanErrors.CAMERA_DENIED -> stringResource(R.string.scan_error_camera_denied)
    ScanErrors.CAMERA_BLOCKED -> stringResource(R.string.scan_error_camera_blocked)
    ScanErrors.CAMERA_BUSY -> stringResource(R.string.scan_error_camera_busy)
    else -> stringResource(R.string.scan_error_generic)
}
