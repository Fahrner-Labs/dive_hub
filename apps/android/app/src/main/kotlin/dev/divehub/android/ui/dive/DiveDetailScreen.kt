package dev.divehub.android.ui.dive

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.SyncLine
import dev.divehub.android.ui.TopBarActionButton
import dev.divehub.android.ui.writes.WriteQueueLine
import dev.divehub.android.ui.components.Avatar
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ContentRevealMs
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.EmptyState
import dev.divehub.android.ui.components.FactRow
import dev.divehub.android.ui.components.ListRowFrame
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.ProfileChart
import dev.divehub.android.ui.components.ProfileChartHeight
import dev.divehub.android.ui.components.ProfileReference
import dev.divehub.android.ui.components.ProfileTank
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.SummaryCard
import dev.divehub.android.ui.components.SummaryFigure
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.TileTitleStyle
import dev.divehub.android.ui.components.rememberReducedMotion
import dev.divehub.api.models.DiveView
import dev.divehub.api.models.DiveViewCylindersItem
import dev.divehub.api.models.DiveViewRecordingsItem
import dev.divehub.api.models.DiveViewRecordingsItemSummaryGasesItem
import dev.divehub.api.models.DiveViewSuit
import dev.divehub.api.models.DiveViewWeightingFeedback
import dev.divehub.api.models.RecordingSamplesView
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.dive.DiveValue
import dev.divehub.shared.dive.ProfileSummary
import dev.divehub.shared.dive.computerRecordings
import dev.divehub.shared.dive.depthReading
import dev.divehub.shared.dive.depthSeries
import dev.divehub.shared.dive.deviceName
import dev.divehub.shared.dive.markOf
import dev.divehub.shared.dive.partsOf
import dev.divehub.shared.dive.pressureSeries
import dev.divehub.shared.dive.profileRecording
import dev.divehub.shared.dive.startSetByHand
import dev.divehub.shared.dive.summarize
import dev.divehub.shared.dive.surfaceBands
import dev.divehub.shared.dive.surfaceBreakSeconds
import dev.divehub.shared.dive.temperatureSeries
import dev.divehub.shared.dive.TimeZoneOrigin
import dev.divehub.shared.dive.timeZoneNote
import dev.divehub.shared.logbook.ProviderDirectory
import dev.divehub.shared.logbook.durationMinutes
import dev.divehub.shared.logbook.initials
import dev.divehub.shared.logbook.mixName
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import java.util.Locale

/** The pager draws the current Dive in the middle, so either adjacent page is one swipe away. (FAH-344) */
private const val PREVIOUS_DIVE_PAGE = 0
private const val CURRENT_DIVE_PAGE = 1
private const val NEXT_DIVE_PAGE = 2
private const val PAGER_PAGES = 3

/**
 * The approved F1 dive frame's body gap and side inset are 14 dp: components.md row 5 reads "14 dp between tiles,
 * screen padding 12–14 dp", the mockup's `.scr .body` uses 14 px, and the Logbook shares the same 14 dp gutter.
 * `Spacing.s4` (16 dp) is the general screen gutter; changing it here would move the approved F1 frame.
 */
private val BodyGutter = 14.dp
private val TileGap = 14.dp
internal val DiveBodyBottomPadding = 20.dp
private val RecordingIconSize = 22.dp
private val LoadingChartHeight = 150.dp
private val EditSlotWidth = 48.dp

private val HeaderTitleStyle = DiveHubText.section.copy(lineHeight = 25.sp)
private val NotesStyle = DiveHubText.label.copy(fontWeight = FontWeight.Normal, lineHeight = 21.sp)
private val LoadingFactLabelStyle = DiveHubText.label.copy(fontWeight = FontWeight.Normal, lineHeight = 19.sp)

/**
 * The dive page route: the page itself holds no navigation state; back returns the logbook as it was.
 */
@Composable
fun DiveDetailRoute(
    viewModel: DiveDetailViewModel,
    units: String?,
    onBack: () -> Unit,
    onOpenDive: (String) -> Unit,
    /** `null` while writability is still loading, `true` when writable, `false` when read-only. */
    showEdit: Boolean? = false,
    onEdit: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DiveDetailScreen(
        state = state,
        units = units,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenDive = onOpenDive,
        showEdit = showEdit,
        onEdit = onEdit,
    )
}

/**
 * One Dive, read-only (client contract, Dives). Everything on it is drawn from [state], so the contract-visible
 * states — an edited value with what the recording says, the time-zone note, a Dive without a Recording, a water
 * mismatch and Surface breaks — have screenshot tests.
 *
 * The approved F1 frame leads with the four-figure summary card and the profile under it, then the details and gear
 * tiles. Previous and Next dive stay visible in the top bar as ‹ › controls (owner decision 2026-12-21), overriding
 * the F1 frame's overflow menu. Paging to a neighbour carries its stored profile from the first frame; only a
 * profile that is not stored yet shows the pending tile with its reserved chart slot, so the page does not jump
 * (FAH-840, FAH-857).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiveDetailScreen(
    state: DiveDetailUiState,
    units: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenDive: (String) -> Unit,
    /**
     * `null` while writability is still loading, `true` when writable, `false` when read-only. Ignored while no Dive
     * is shown, so a failed or missing Dive has no Edit action or reserved slot even on a writable server (FAH-840).
     */
    showEdit: Boolean? = false,
    onEdit: () -> Unit = {},
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val neighbours = state.neighbours
    val inList = neighbours?.position != null
    val loading = state.loading && state.dive == null
    val editAction = if (state.dive != null) showEdit else false
    val previous = neighbours?.previous?.id
    val next = neighbours?.next?.id
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DiveTopBar(
                title = state.dive?.let { title(context, it, locale) } ?: "",
                onBack = onBack,
                inList = inList,
                previous = previous,
                next = next,
                loading = loading,
                onOpenDive = onOpenDive,
                showEdit = editAction,
                onEdit = onEdit,
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            DivePager(
                state = state,
                units = units,
                onBack = onBack,
                onRetry = onRetry,
                onOpenDive = onOpenDive,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * The Dive page as a three-page pager: the current Dive in the middle and the previous/next Dive's own page on either
 * side, read ahead from the store, so a swipe drags the next Dive in instead of a blank page (FAH-421). Once a swipe
 * settles, [onOpenDive] moves the page and the pager snaps back to the middle; at either end of the list the
 * spring-back is the end-stop hint. The top bar's ‹ › controls open the same neighbours directly.
 */
@Composable
private fun DivePager(
    state: DiveDetailUiState,
    units: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenDive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = CURRENT_DIVE_PAGE) { PAGER_PAGES }
    val currentState by rememberUpdatedState(state)
    val currentOnOpenDive by rememberUpdatedState(onOpenDive)
    val currentDiveId by rememberUpdatedState(state.dive?.id)
    // The adjacent pages as they were when the finger went down. A store write during the drag (a sync landing, a
    // newly synced neighbour) must not swap the page under the finger, and the settle must open the Dive that was
    // actually there (FAH-421 review). Kept until the re-anchor lands so the page cannot flip to the following Dive.
    val dragPages = remember { mutableStateOf<DragPages?>(null) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    // One settle at a time: the scroll the settle starts toggles `isScrollInProgress` again, and that must not start
    // a second step for the same gesture (FAH-421 review).
    var settling by remember { mutableStateOf(false) }
    // A swipe that settled while the new current's neighbours were still being read; applied when they arrive (FAH-866).
    val pendingSwipe = remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.dive?.id) {
        // A different Dive owns the pages now: an old remembered swipe must not run on it.
        pendingSwipe.value = null
    }
    LaunchedEffect(pagerState) {
        // A drag start, not `isScrollInProgress`: the settle's own scroll and the end-stop spring also set that, and
        // only a real gesture must freeze new pages. A new drag also cancels a settle still waiting on the last step.
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                val live = currentState
                pendingSwipe.value = null
                if (settling) {
                    // A new drag supersedes a settle still waiting on the last step, and freezes the page it starts on.
                    settling = false
                    settleJob?.cancel()
                    dragPages.value = DragPages(live.previousDive, live.nextDive, live.neighboursPending)
                } else if (dragPages.value == null) {
                    // `isScrollInProgress` may win the race on a short gesture; keep the freeze it captured.
                    dragPages.value = DragPages(live.previousDive, live.nextDive, live.neighboursPending)
                }
            }
        }
    }
    LaunchedEffect(pagerState) {
        // Gate on the gesture ending, not the page changing: an interrupted end-stop can settle back on the same
        // page, which emits no settledPage change but must still run the spring-back again (FAH-344 review).
        snapshotFlow { pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    // Freeze as the gesture starts. The interaction source usually arrives first; this is the
                    // fallback when a tool-driven swipe begins and ends between two frames (FAH-421 review).
                    if (!settling && dragPages.value == null) {
                        val live = currentState
                        dragPages.value = DragPages(live.previousDive, live.nextDive, live.neighboursPending)
                    }
                    return@collect
                }
                if (settling) return@collect
                val pages = dragPages.value ?: return@collect
                if (pagerState.currentPage == CURRENT_DIVE_PAGE) {
                    dragPages.value = null
                    return@collect
                }
                settling = true
                settleJob = launch {
                    try {
                        settle(
                            pagerState = pagerState,
                            pages = pages,
                            currentDiveId = { currentDiveId },
                            onOpenDive = currentOnOpenDive,
                            onPendingSwipe = { pendingSwipe.value = it },
                        )
                    } finally {
                        // A newer gesture owns the frozen pages now; only the settle that owns them may clear them.
                        if (dragPages.value === pages) dragPages.value = null
                        settling = false
                    }
                }
            }
    }
    LaunchedEffect(pagerState) {
        // Apply a swipe remembered in the neighbour-read gap once the re-anchor and the read have both landed (FAH-866).
        snapshotFlow {
            val live = currentState
            val side = pendingSwipe.value
            val target = when (side) {
                PREVIOUS_DIVE_PAGE -> live.previousDive?.dive?.id
                NEXT_DIVE_PAGE -> live.nextDive?.dive?.id
                else -> null
            }
            Triple(side, !settling && !live.neighboursPending && pagerState.currentPage == CURRENT_DIVE_PAGE, target)
        }
            .distinctUntilChanged()
            .collect { (side, ready, target) ->
                if (side == null || !ready) return@collect
                pendingSwipe.value = null
                target?.let(currentOnOpenDive)
            }
    }
    // A frozen null is "no page", not "use the live one": a store write must not add a page under the finger either.
    val frozen = dragPages.value
    val previousPage = if (frozen != null) frozen.previous else state.previousDive
    val nextPage = if (frozen != null) frozen.next else state.nextDive
    HorizontalPager(
        state = pagerState,
        // Keyed by Dive id so a page never keeps the previous Dive's scroll, table or scrub state (FAH-421).
        key = { page ->
            when (page) {
                PREVIOUS_DIVE_PAGE -> "previous:${previousPage?.dive?.id.orEmpty()}"
                CURRENT_DIVE_PAGE -> "current:${state.dive?.id.orEmpty()}"
                else -> "next:${nextPage?.dive?.id.orEmpty()}"
            }
        },
        modifier = modifier.testTag("dive_pager"),
    ) { page ->
        when (page) {
            CURRENT_DIVE_PAGE -> DiveContent(state, units, onBack, onRetry, Modifier.fillMaxSize())
            PREVIOUS_DIVE_PAGE -> NeighbourPage(
                page = previousPage,
                state = state,
                units = units,
                tag = "dive_previous_page",
            )
            else -> NeighbourPage(
                page = nextPage,
                state = state,
                units = units,
                tag = "dive_next_page",
            )
        }
    }
}

/**
 * The adjacent pages frozen when the finger went down; an identity change marks a new gesture (FAH-421 review).
 * [pending] records that the new current Dive's neighbours were still being read when the drag started (FAH-866).
 */
private data class DragPages(
    val previous: NeighbourDive?,
    val next: NeighbourDive?,
    val pending: Boolean,
)

/**
 * Opens the Dive under the finger and re-anchors on it. A frozen page with no Dive springs back rather than opening a
 * page the store cannot draw (FAH-421 review); when the drag started while the new neighbours were still being read,
 * the swipe is remembered and run once they arrive (FAH-866).
 */
private suspend fun settle(
    pagerState: PagerState,
    pages: DragPages,
    currentDiveId: () -> String?,
    onOpenDive: (String) -> Unit,
    onPendingSwipe: (Int?) -> Unit,
) {
    val page = pagerState.currentPage
    if (page == CURRENT_DIVE_PAGE) return
    val previous = page < CURRENT_DIVE_PAGE
    val target = if (previous) pages.previous?.dive?.id else pages.next?.dive?.id
    if (target == null) {
        // At the ends of the list, or a neighbour the store cannot draw, the spring-back says there is nothing
        // further (FAH-344, FAH-421 review). If the neighbours are still being read, remember the direction instead:
        // an empty page in that window is not the end of the list (FAH-866).
        onPendingSwipe(if (pages.pending) (if (previous) PREVIOUS_DIVE_PAGE else NEXT_DIVE_PAGE) else null)
        pagerState.animateScrollToPage(CURRENT_DIVE_PAGE)
        return
    }
    onPendingSwipe(null)
    onOpenDive(target)
    // The dragged page already shows the target; keep it under the finger until the middle page is that Dive, so the
    // re-anchor never flashes the Dive the swipe just left (FAH-421).
    snapshotFlow { currentDiveId() }.first { it == target || it == null }
    pagerState.scrollToPage(CURRENT_DIVE_PAGE)
}

/** An adjacent page drawn from the Dive read ahead for it; an empty Box is the end-stop when there is none. */
@Composable
private fun NeighbourPage(
    page: NeighbourDive?,
    state: DiveDetailUiState,
    units: String?,
    tag: String,
) {
    if (page == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    DiveBody(
        // The neighbour carries its own stored profile; only a profile that is not stored yet falls to the pending
        // tile with its reserved chart slot (FAH-421, FAH-840, FAH-857).
        state = state.copy(
            dive = page.dive,
            syncedAt = page.syncedAt,
            samples = page.profile.samples,
            samplesError = page.profile.samplesError,
            samplesPending = page.profile.samplesPending,
        ),
        dive = page.dive,
        units = units,
        scrollTag = tag,
    )
}

/** Which of the screen's exclusive states is on stage; [Crossfade] fades the page in over the skeleton. */
private enum class DivePhase { Loading, Offline, Error, Dive }

@Composable
private fun DiveContent(
    state: DiveDetailUiState,
    units: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    val phase = when {
        state.loading && state.dive == null -> DivePhase.Loading
        state.offline && state.dive == null -> DivePhase.Offline
        state.error != null && state.dive == null -> DivePhase.Error
        state.dive != null -> DivePhase.Dive
        else -> DivePhase.Loading
    }
    Crossfade(
        targetState = phase,
        modifier = modifier,
        animationSpec = tween(if (rememberReducedMotion()) 0 else ContentRevealMs),
        label = "dive content",
    ) { shown ->
        when (shown) {
            DivePhase.Loading -> Loading(Modifier.fillMaxSize())
            DivePhase.Offline -> NoContent(
                modifier = Modifier.fillMaxSize(),
                title = stringResource(R.string.dive_offline_title),
                message = stringResource(R.string.dive_offline),
                actionLabel = stringResource(R.string.dive_retry),
                onAction = onRetry,
            )
            DivePhase.Error -> if (isNotFound(state.error)) {
                NoContent(
                    modifier = Modifier.fillMaxSize(),
                    title = stringResource(R.string.dive_not_found_title),
                    message = errorText(LocalContext.current, state.error),
                    actionLabel = stringResource(R.string.dive_back_to_logbook),
                    icon = R.drawable.ic_chevron_left,
                    onAction = onBack,
                )
            } else {
                NoContent(
                    modifier = Modifier.fillMaxSize(),
                    title = stringResource(R.string.dive_error_title),
                    message = errorText(LocalContext.current, state.error),
                    actionLabel = stringResource(R.string.dive_retry),
                    onAction = onRetry,
                )
            }
            DivePhase.Dive -> state.dive?.let { DiveBody(state, it, units) }
        }
    }
}

private fun title(context: Context, dive: DiveView, locale: Locale): String = dive.values.number?.let {
    context.getString(R.string.dive_title_number, it)
} ?: DiveDetailText.start(context, dive.values.startsAt.at, dive.values.startsAt.utcOffsetSeconds, locale)

/**
 * The Dive page's top bar (owner decision 2026-12-21): back, the title at the start, the Previous and Next dive
 * controls as 48 dp ‹ › buttons, then the editor's pencil when the server takes writes. [showEdit] is `null` while
 * writability is still loading: the slot is held empty so the arrows stay put when the pencil arrives, and a
 * read-only server drops the slot after loading (FAH-840). The title is left-aligned and stacks under the icons at
 * 150 % and above (K4). A Dive outside the list it was opened from has no neighbours to name, so it shows no arrows
 * (ADR 0042). At the ends of the list the unavailable arrow is disabled and muted and names the missing neighbour as
 * its TalkBack state. The kit's ⋮ slot stays on [DiveHubTopBar] for screens that use it; this page has no overflow
 * menu.
 */
@Composable
private fun DiveTopBar(
    title: String,
    onBack: () -> Unit,
    inList: Boolean,
    previous: String?,
    next: String?,
    loading: Boolean,
    onOpenDive: (String) -> Unit,
    showEdit: Boolean?,
    onEdit: () -> Unit,
) {
    val titleModifier = Modifier.semantics { heading() }
    DiveHubTopBar(
        title = title,
        onBack = onBack,
        stackedTitle = true,
        loading = loading,
        titleModifier = titleModifier,
        actions = {
            if (!loading) {
                val actionTint = MaterialTheme.colorScheme.onSurface
                if (inList) {
                    TopBarActionButton(
                        icon = R.drawable.ic_chevron_left,
                        label = stringResource(R.string.dive_previous),
                        tint = actionTint,
                        interactions = remember { MutableInteractionSource() },
                        onClick = { previous?.let(onOpenDive) },
                        enabled = previous != null,
                        stateText = if (previous == null) {
                            stringResource(R.string.dive_previous_unavailable)
                        } else {
                            null
                        },
                    )
                    TopBarActionButton(
                        icon = R.drawable.ic_chevron_right,
                        label = stringResource(R.string.dive_next),
                        tint = actionTint,
                        interactions = remember { MutableInteractionSource() },
                        onClick = { next?.let(onOpenDive) },
                        enabled = next != null,
                        stateText = if (next == null) {
                            stringResource(R.string.dive_next_unavailable)
                        } else {
                            null
                        },
                    )
                    // Keep s2 between the neighbour controls and the editor's pencil: a tap on the boundary must page
                    // or edit, never the wrong one (ADR 0018, 2026-11-25 amendment).
                    when (showEdit) {
                        true -> Spacer(Modifier.width(Spacing.s2))
                        null -> {
                            Spacer(Modifier.width(Spacing.s2))
                            Spacer(Modifier.width(EditSlotWidth))
                        }
                        false -> Unit
                    }
                }
                if (showEdit == true) {
                    TopBarActionButton(
                        icon = R.drawable.ic_pencil,
                        label = stringResource(R.string.dive_edit),
                        tint = actionTint,
                        interactions = remember { MutableInteractionSource() },
                        onClick = onEdit,
                    )
                }
            }
        },
    )
}

private fun isNotFound(code: String?): Boolean = code == "dive_not_found" || code == "not_found"

private fun errorText(context: Context, code: String?): String = when {
    isNotFound(code) -> context.getString(R.string.dive_error_not_found)
    code == ErrorCodes.SIGN_IN_REQUIRED -> context.getString(R.string.error_sign_in_required)
    code == ErrorCodes.SERVER_ERROR -> context.getString(R.string.error_server)
    else -> context.getString(R.string.error_unknown)
}

/** The approved F1 loading frame: real labels in the final layout, grey bars after the kit's 150 ms delay. */
@Composable
private fun Loading(modifier: Modifier) {
    val density = LocalDensity.current
    val titleHeight = with(density) { HeaderTitleStyle.lineHeight.toDp() }
    val metaHeight = with(density) { DiveHubText.meta.lineHeight.toDp() }
    Skeleton(
        loading = true,
        modifier = modifier.fillMaxSize(),
        skeleton = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .testTag("dive_skeleton_bars")
                    .padding(horizontal = BodyGutter, vertical = BodyGutter),
                verticalArrangement = Arrangement.spacedBy(TileGap),
            ) {
                Column {
                    SkeletonBar(Modifier.fillMaxWidth(0.6f), height = titleHeight)
                    Spacer(Modifier.height(Spacing.s1))
                    SkeletonBar(Modifier.fillMaxWidth(0.45f), height = metaHeight)
                }
                Box(Modifier.clearAndSetSemantics {}) {
                    SummaryCard(
                        figures = listOf(
                            SummaryFigure(stringResource(R.string.dive_max_depth), ""),
                            SummaryFigure(stringResource(R.string.dive_duration), ""),
                            SummaryFigure(stringResource(R.string.dive_gas_used), ""),
                            SummaryFigure(stringResource(R.string.dive_avg_depth), ""),
                        ),
                        loading = true,
                    )
                }
                Tile {
                    TileHeading(stringResource(R.string.dive_profile))
                    SkeletonBar(Modifier.fillMaxWidth(), height = LoadingChartHeight)
                }
                Tile {
                    TileHeading(stringResource(R.string.dive_details))
                    LoadingFactRow(stringResource(R.string.dive_start), showTopDivider = false)
                    LoadingFactRow(stringResource(R.string.dive_edit_site), showTopDivider = true)
                    LoadingFactRow(stringResource(R.string.dive_water_temperature), showTopDivider = true)
                    LoadingFactRow(stringResource(R.string.dive_water_type), showTopDivider = true)
                }
            }
        },
    )
}

@Composable
private fun LoadingFactRow(label: String, showTopDivider: Boolean) {
    ListRowFrame(showTopDivider = showTopDivider) {
        if (LocalDensity.current.fontScale >= LargeTextFontScale) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    label,
                    style = LoadingFactLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.s1))
                SkeletonBar(Modifier.fillMaxWidth(0.55f))
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    modifier = Modifier.weight(0.4f),
                    style = LoadingFactLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkeletonBar(Modifier.weight(0.6f))
            }
        }
    }
}

@Composable
private fun NoContent(
    modifier: Modifier,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    @DrawableRes icon: Int? = null,
) {
    Column(modifier.fillMaxSize().padding(horizontal = BodyGutter)) {
        Tile {
            EmptyState(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                title = title,
                message = message,
                action = { Button(actionLabel, onAction, icon = icon) },
            )
        }
    }
}

@Composable
private fun DiveBody(
    state: DiveDetailUiState,
    dive: DiveView,
    units: String?,
    scrollTag: String = "dive_scroll",
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    val primary = profileRecording(dive.recordings)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(scrollTag),
        contentPadding = PaddingValues(bottom = DiveBodyBottomPadding),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        item { SyncLine(state.syncedAt, state.connected, state.offline, R.string.dive_offline_cached) }
        item { WriteQueueLine() }
        item { DiveHeader(dive, locale) }
        item { DiveSummary(dive, primary, locale, imperial) }
        if (primary != null) {
            item { Profile(state, primary, locale, imperial, Modifier.padding(horizontal = BodyGutter)) }
        }
        val mismatch = dive.waterMismatch
        if (mismatch != null) {
            item { WaterMismatchNotice(mismatch, locale) }
        }
        item { Details(dive, locale, imperial) }
        if (dive.cylinders.isNotEmpty()) {
            item { Cylinders(dive, locale, imperial) }
        }
        if (hasWeighting(dive)) {
            item { Weighting(dive, locale, imperial) }
        }
        item { Recordings(dive, locale, imperial, state.providers) }
        if (!dive.notes.isNullOrBlank()) {
            item { Notes(dive.notes) }
        }
        if (dive.participants.isNotEmpty()) {
            item { Participants(dive) }
        }
        dive.position?.let { position ->
            item { Position(position.latitude, position.longitude, locale) }
        }
    }
}

private fun hasWeighting(dive: DiveView): Boolean =
    dive.suit != null || dive.lead.isNotEmpty() || dive.weightingFeedback != null

@Composable
private fun TileHeading(text: String) {
    Text(
        text,
        modifier = Modifier.semantics { heading() },
        style = TileTitleStyle,
    )
}

/** The Dive's site as the page heading and its start line, with the time zone note when the zone is unknown. */
@Composable
private fun DiveHeader(dive: DiveView, locale: Locale) {
    val context = LocalContext.current
    val note = timeZoneNote(dive.utcOffsetSource, dive.startSetByHand)
    val noteText = note?.let { timeZoneText(context, it) }?.takeIf { it.isNotEmpty() }
    val meta = if (note == TimeZoneOrigin.UNKNOWN) {
        noteText.orEmpty()
    } else {
        DiveDetailText.start(context, dive.values.startsAt.at, dive.values.startsAt.utcOffsetSeconds, locale)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        Text(
            dive.site?.name ?: stringResource(R.string.logbook_no_site),
            modifier = Modifier.semantics { heading() },
            style = HeaderTitleStyle,
        )
        if (meta.isNotEmpty()) {
            Text(
                meta,
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The four-figure summary card that leads the approved F1 dive page: max depth, duration, gas used, average depth. */
@Composable
private fun DiveSummary(dive: DiveView, primary: DiveViewRecordingsItem?, locale: Locale, imperial: Boolean) {
    val context = LocalContext.current
    val values = dive.values
    val depthUnit = stringResource(if (imperial) R.string.dive_edit_unit_feet else R.string.dive_edit_unit_metres)
    val minutesUnit = stringResource(R.string.dive_edit_unit_minutes)
    val maxDepth = values.maxDepthM?.let { Formats.depthValue(locale, it, imperial) } ?: "–"
    val duration = durationFigure(context, values.durationSeconds, minutesUnit)
    val gasUsed = gasUsedFigure(dive, primary, context, locale, imperial)
    val averageDepth = values.avgDepthM?.let { Formats.depthValue(locale, it, imperial) } ?: "–"
    Column(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        SummaryCard(
            figures = listOf(
                SummaryFigure(stringResource(R.string.dive_max_depth), maxDepth, if (values.maxDepthM != null) depthUnit else null),
                SummaryFigure(stringResource(R.string.dive_duration), duration.first, duration.second),
                SummaryFigure(stringResource(R.string.dive_gas_used), gasUsed.first, gasUsed.second),
                SummaryFigure(stringResource(R.string.dive_avg_depth), averageDepth, if (values.avgDepthM != null) depthUnit else null),
            ),
        )
        val marks = listOfNotNull(
            DiveDetailText.editedValue(context, dive.markOf(DiveValue.MAX_DEPTH_M), DiveValue.MAX_DEPTH_M, locale, imperial),
            DiveDetailText.editedValue(
                context,
                dive.markOf(DiveValue.DURATION_SECONDS),
                DiveValue.DURATION_SECONDS,
                locale,
                imperial,
            ),
        )
        if (marks.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.s1))
            marks.forEach { mark ->
                Text(
                    mark,
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun durationFigure(context: Context, seconds: Double, minutesUnit: String): Pair<String, String> {
    val minutes = durationMinutes(seconds)
    val hours = minutes / 60
    val rest = minutes % 60
    val value = if (hours > 0) {
        "$hours ${context.getString(R.string.dive_unit_hours)} $rest"
    } else {
        rest.toString()
    }
    return value to minutesUnit
}

private fun gasUsedFigure(
    dive: DiveView,
    primary: DiveViewRecordingsItem?,
    context: Context,
    locale: Locale,
    imperial: Boolean,
): Pair<String, String?> {
    val usedBar = dive.cylinders.firstNotNullOfOrNull { cylinder ->
        val start = cylinder.startPressureBar
        val end = cylinder.endPressureBar
        if (start != null && end != null && start > end) start - end else null
    } ?: primary?.summary?.gases?.firstNotNullOfOrNull { gas ->
        val start = gas.startPressureBar
        val end = gas.endPressureBar
        if (start != null && end != null && start > end) start - end else null
    } ?: return "–" to null
    val value = Formats.pressureValue(locale, usedBar, imperial)
    val unit = context.getString(if (imperial) R.string.dive_unit_psi else R.string.dive_unit_bar)
    return value to unit
}

@Composable
private fun WaterMismatchNotice(mismatch: dev.divehub.api.models.DiveViewWaterMismatch, locale: Locale) {
    val context = LocalContext.current
    val body = listOf(
        context.getString(
            R.string.dive_water_mismatch,
            DiveDetailText.waterInSentence(context, mismatch.computer),
            DiveDetailText.waterInSentence(context, mismatch.site),
        ),
        DiveDetailText.depthReadingText(context, depthReading(mismatch.depthPercent), locale),
    ).joinToString(" ")
    Notice(
        text = body,
        title = stringResource(R.string.dive_water_mismatch_title),
        level = NoticeLevel.Warning,
        modifier = Modifier.padding(horizontal = BodyGutter),
    )
}

@Composable
private fun Details(dive: DiveView, locale: Locale, imperial: Boolean) {
    val context = LocalContext.current
    val values = dive.values
    val note = timeZoneNote(dive.utcOffsetSource, dive.startSetByHand)
    val noteText = note?.let { timeZoneText(context, it) }?.takeIf { it.isNotEmpty() }
    val waterNote = when {
        dive.site == null -> context.getString(R.string.dive_choose_site_for_water)
        dive.waterType == null -> context.getString(R.string.dive_water_unknown)
        else -> context.getString(R.string.dive_water_from_site)
    }
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        TileHeading(stringResource(R.string.dive_details))
        FactRow(
            label = stringResource(R.string.dive_start),
            value = DiveDetailText.start(context, values.startsAt.at, values.startsAt.utcOffsetSeconds, locale),
            mark = DiveDetailText.editedValue(context, dive.markOf(DiveValue.STARTS_AT), DiveValue.STARTS_AT, locale, imperial),
            notes = listOfNotNull(noteText),
        )
        FactRow(
            label = stringResource(R.string.dive_edit_site),
            value = dive.site?.name ?: stringResource(R.string.logbook_no_site),
            showTopDivider = true,
        )
        FactRow(
            label = stringResource(R.string.dive_avg_depth),
            value = values.avgDepthM?.let { DiveDetailText.depth(context, it, locale, imperial) } ?: "–",
            mark = DiveDetailText.editedValue(context, dive.markOf(DiveValue.AVG_DEPTH_M), DiveValue.AVG_DEPTH_M, locale, imperial),
            showTopDivider = true,
        )
        FactRow(
            label = stringResource(R.string.dive_water_temperature),
            value = values.waterTemperatureC?.let { DiveDetailText.temperature(context, it, locale, imperial) } ?: "–",
            mark = DiveDetailText.editedValue(
                context,
                dive.markOf(DiveValue.WATER_TEMPERATURE_C),
                DiveValue.WATER_TEMPERATURE_C,
                locale,
                imperial,
            ),
            showTopDivider = true,
        )
        FactRow(
            label = stringResource(R.string.dive_water_type),
            value = dive.waterType?.let { DiveDetailText.waterName(context, it) } ?: stringResource(R.string.dive_no_water_type),
            notes = listOf(waterNote),
            showTopDivider = true,
        )
        val sac = dive.sac
        val sacMissing = dive.sacMissing
        when {
            sac != null -> FactRow(
                label = stringResource(R.string.dive_sac),
                value = stringResource(
                    R.string.dive_sac_litres_value,
                    Formats.decimal(locale, sac.litresPerMinute, 1),
                ),
                notes = listOfNotNull(
                    sac.barPerMinute?.let {
                        stringResource(
                            R.string.dive_sac_bar_value,
                            Formats.pressureRate(context, it, locale, imperial),
                        )
                    },
                ),
                showTopDivider = true,
            )
            sacMissing != null -> FactRow(
                label = stringResource(R.string.dive_sac),
                value = stringResource(R.string.dive_sac_missing),
                notes = listOf(sacMissingText(context, sacMissing)),
                showTopDivider = true,
            )
        }
    }
}

/** The Dive's Cylinders in their order (ADR 0045); the SAC is one of the Details rows. */
@Composable
private fun Cylinders(dive: DiveView, locale: Locale, imperial: Boolean) {
    if (dive.cylinders.isEmpty()) return
    val context = LocalContext.current
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        TileHeading(stringResource(R.string.dive_cylinders))
        dive.cylinders.forEachIndexed { index, cylinder ->
            FactRow(
                label = stringResource(R.string.dive_cylinder_n, index + 1),
                value = cylinderLine(context, cylinder, locale, imperial),
                notes = buildList {
                    add(cylinderPressures(context, cylinder, locale, imperial))
                    if (cylinder.fromPod) add(stringResource(R.string.dive_cylinder_from_pod))
                },
                showTopDivider = index > 0,
            )
        }
    }
}

private fun cylinderLine(
    context: Context,
    cylinder: DiveViewCylindersItem,
    locale: Locale,
    imperial: Boolean,
): String = buildList {
    cylinder.volumeL?.let { add(DiveDetailText.volume(context, it, locale)) }
    cylinder.material?.let { add(DiveDetailText.material(context, it)) }
    cylinder.workingPressureBar?.let {
        add(context.getString(R.string.dive_cylinder_working_pressure, Formats.pressure(context, it, locale, imperial)))
    }
    add(DiveDetailText.gas(context, cylinder.gas?.o2, cylinder.gas?.he))
}.joinToString(" · ")

private fun cylinderPressures(
    context: Context,
    cylinder: DiveViewCylindersItem,
    locale: Locale,
    imperial: Boolean,
): String {
    val start = cylinder.startPressureBar
    val end = cylinder.endPressureBar
    if (start == null && end == null) return context.getString(R.string.dive_cylinder_pressures_unknown)
    val startText = start?.let { Formats.pressure(context, it, locale, imperial) } ?: "–"
    val endText = end?.let { Formats.pressure(context, it, locale, imperial) } ?: "–"
    if (start != null && end != null && start > end) {
        val used = Formats.pressure(context, start - end, locale, imperial)
        return context.getString(R.string.dive_cylinder_pressures_used, startText, endText, used)
    }
    return context.getString(R.string.dive_cylinder_pressures, startText, endText)
}

private fun sacMissingText(context: Context, missing: String): String = when (missing) {
    "too_short" -> context.getString(R.string.dive_sac_missing_too_short)
    "no_average_depth" -> context.getString(R.string.dive_sac_missing_no_average_depth)
    "cylinder_incomplete" -> context.getString(R.string.dive_sac_missing_cylinder_incomplete)
    else -> context.getString(R.string.dive_sac_missing)
}

/**
 * The suit, the Lead entries and how the weighting felt (ADR 0031). Only composed when [hasWeighting], so the rows
 * are never empty.
 */
@Composable
private fun Weighting(dive: DiveView, locale: Locale, imperial: Boolean) {
    val context = LocalContext.current
    val rows = buildList {
        dive.suit?.let { add(stringResource(R.string.dive_suit) to suitText(context, locale, it)) }
        add(stringResource(R.string.dive_lead) to leadText(context, dive, locale, imperial))
        dive.weightingFeedback?.let {
            add(stringResource(R.string.dive_feedback) to feedbackText(context, it, locale, imperial))
        }
    }
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        TileHeading(stringResource(R.string.dive_weighting))
        rows.forEachIndexed { index, (label, value) ->
            FactRow(label = label, value = value, showTopDivider = index > 0)
        }
    }
}

private fun suitText(context: Context, locale: Locale, suit: DiveViewSuit): String =
    DiveDetailText.suit(context, locale, suit.type, suit.thicknessMm, (suit.hood as? JsonPrimitive)?.booleanOrNull, suit.undergarment)

private fun leadText(context: Context, dive: DiveView, locale: Locale, imperial: Boolean): String {
    if (dive.lead.isEmpty()) return context.getString(R.string.dive_lead_unknown)
    if (dive.leadTotalKg == 0.0) return context.getString(R.string.dive_lead_none)
    val entries = dive.lead.joinToString("\n") { entry ->
        val amount = DiveDetailText.mass(context, entry.amountKg, locale, imperial)
        entry.placement?.let { "$amount ${DiveDetailText.placement(context, it)}" } ?: amount
    }
    val total = dive.leadTotalKg?.let {
        "\n" + context.getString(R.string.dive_lead_total, DiveDetailText.mass(context, it, locale, imperial))
    }.orEmpty()
    return entries + total
}

private fun feedbackText(
    context: Context,
    feedback: DiveViewWeightingFeedback,
    locale: Locale,
    imperial: Boolean,
): String = when (feedback.felt) {
    "right" -> context.getString(R.string.dive_feedback_right)
    "too_heavy" -> feedback.amountKg?.let {
        context.getString(R.string.dive_feedback_too_heavy, DiveDetailText.mass(context, it, locale, imperial))
    } ?: context.getString(R.string.dive_feedback_too_heavy_unknown)
    "too_light" -> feedback.amountKg?.let {
        context.getString(R.string.dive_feedback_too_light, DiveDetailText.mass(context, it, locale, imperial))
    } ?: context.getString(R.string.dive_feedback_too_light_unknown)
    else -> feedback.felt
}

@Composable
private fun Notes(notes: String?) {
    if (notes.isNullOrBlank()) return
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        TileHeading(stringResource(R.string.dive_notes))
        Text(notes, style = NotesStyle)
    }
}

@Composable
internal fun timeZoneText(context: Context, origin: TimeZoneOrigin): String = when (origin) {
    TimeZoneOrigin.POSITION -> context.getString(R.string.dive_time_zone_position)
    TimeZoneOrigin.NEARBY -> context.getString(R.string.dive_time_zone_nearby)
    TimeZoneOrigin.UNKNOWN -> context.getString(R.string.dive_time_zone_unknown)
    TimeZoneOrigin.DEVICE -> ""
}

/** The Recordings by Device, the Primary marked and a joined Recording's parts listed under it (ADR 0016, ADR 0063). */
@Composable
private fun Recordings(dive: DiveView, locale: Locale, imperial: Boolean, providers: ProviderDirectory) {
    val context = LocalContext.current
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        TileHeading(stringResource(R.string.dive_recordings))
        val computers = computerRecordings(dive.recordings)
        if (computers.isEmpty()) {
            val body = listOfNotNull(
                dive.fromProvider?.let { provider ->
                    context.getString(R.string.dive_no_recording_from, providers.nameOf(provider))
                },
                context.getString(R.string.dive_no_recording_next),
            ).joinToString(" ")
            Notice(
                text = body,
                title = stringResource(R.string.dive_no_recording),
                level = NoticeLevel.Info,
            )
            return@Tile
        }
        computers.forEachIndexed { index, recording ->
            ListRowFrame(showTopDivider = index > 0) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                ) {
                    DiveHubIcon(
                        R.drawable.ic_watch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(RecordingIconSize),
                    )
                    Column(Modifier.weight(1f)) {
                        val title = listOfNotNull(
                            context.getString(R.string.dive_recording_n, dive.recordings.indexOf(recording) + 1),
                            if (recording.isPrimary) context.getString(R.string.dive_primary) else null,
                        ).joinToString(" · ")
                        Text(title, style = DiveHubText.label)
                        val meta = listOfNotNull(
                            recording.device?.let { deviceName(it.manufacturer, it.product) },
                            DiveDetailText.duration(context, recording.durationSeconds),
                            recording.maxDepthM?.let { DiveDetailText.depth(context, it, locale, imperial) },
                        ).joinToString(" · ")
                        Text(
                            meta,
                            style = DiveHubText.meta,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        recording.summary.waterType?.let {
                            Text(
                                stringResource(R.string.dive_computer_water) + ": " + DiveDetailText.waterName(context, it),
                                modifier = Modifier.padding(top = Spacing.s1),
                                style = DiveHubText.meta,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val parts = partsOf(recording, dive.recordings)
                        if (parts.isNotEmpty()) {
                            Text(
                                stringResource(R.string.dive_parts),
                                modifier = Modifier.padding(top = Spacing.s3),
                                style = DiveHubText.label,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            parts.forEach { part ->
                                Text(
                                    context.getString(
                                        R.string.dive_recording_line,
                                        recordingName(context, dive, part),
                                        DiveDetailText.start(context, part.startsAt, dive.values.startsAt.utcOffsetSeconds, locale),
                                        DiveDetailText.duration(context, part.durationSeconds),
                                    ),
                                    style = DiveHubText.meta,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun recordingName(context: Context, dive: DiveView, recording: DiveViewRecordingsItem): String =
    recording.device?.let { "${deviceName(it.manufacturer, it.product)} (${it.serialNumber})" }
        ?: context.getString(R.string.dive_recording_n, dive.recordings.indexOf(recording) + 1)

/** The depth profile with its text alternative: the summary and the samples per minute as a table (WCAG 1.1.1). */
@Composable
private fun Profile(
    state: DiveDetailUiState,
    recording: DiveViewRecordingsItem,
    locale: Locale,
    imperial: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val title = stringResource(R.string.dive_profile)
    val samples = state.samples
    val depth = samples?.let(::depthSeries)
    val summary = if (samples != null && depth != null) summarize(depth, temperatureSeries(samples)) else null
    if (depth == null || summary == null) {
        val pending = state.samplesPending
        val failed = state.samplesError != null || samples != null
        if (!pending && !failed) return
        Tile(modifier) {
            TileHeading(title)
            if (pending) {
                Skeleton(
                    loading = true,
                    modifier = Modifier.testTag("dive_profile_pending_slot"),
                    skeleton = { SkeletonBar(Modifier.fillMaxWidth(), height = ProfileChartHeight) },
                )
                Notice(stringResource(R.string.dive_profile_pending), level = NoticeLevel.Info)
            } else {
                Notice(
                    stringResource(R.string.dive_profile_failed_unaffected),
                    title = stringResource(R.string.dive_profile_failed),
                    level = NoticeLevel.Warning,
                    announce = true,
                )
            }
        }
        return
    }
    val summaryText = profileSummaryText(context, summary, locale, imperial)
    val temperature = temperatureSeries(samples)
    val pressures = pressureSeries(samples)
    val podGases = recording.summary.gases.orEmpty().filter { it.startPressureBar != null || it.endPressureBar != null }
    val tanks = pressures.mapIndexed { index, series ->
        ProfileTank(tankLabel(pressures.size, index, podGases.getOrNull(index), locale), series)
    }
    val reference = state.dive?.values?.avgDepthM?.let { average ->
        ProfileReference(
            depthM = average,
            label = context.getString(
                R.string.dive_profile_reference_average,
                DiveDetailText.depth(context, average, locale, imperial),
            ),
        )
    }
    ProfileChart(
        title = title,
        depth = depth,
        summary = summary,
        summaryText = summaryText,
        locale = locale,
        imperial = imperial,
        modifier = modifier,
        temperature = temperature,
        tanks = tanks,
        bands = surfaceBands(recording.summary.surfaceBreaks.orEmpty(), summary.durationSeconds),
        reference = reference,
        surfaceBreaks = surfaceBreakSeconds(recording),
    )
}

/** A tank by the gas and size it holds, else by its pod or number; several also by their number (ADR 0045). */
@Composable
private fun tankLabel(
    count: Int,
    index: Int,
    gas: DiveViewRecordingsItemSummaryGasesItem?,
    locale: Locale,
): String {
    if (gas != null) {
        val context = LocalContext.current
        val mix = mixName(gas.o2, gas.he, stringResource(R.string.dive_air))
        val volume = gas.tankVolumeL?.let { DiveDetailText.litres(context, it, locale) }
        val what = if (volume == null) mix else stringResource(R.string.dive_tank_gas_size, mix, volume)
        return if (count == 1) what else stringResource(R.string.dive_tank_numbered_gas, index + 1, what)
    }
    return if (count == 1) stringResource(R.string.dive_tank_pressure) else stringResource(R.string.dive_tank_numbered, index + 1)
}

private fun profileSummaryText(context: Context, summary: ProfileSummary, locale: Locale, imperial: Boolean): String {
    val head = context.getString(
        R.string.dive_profile_summary,
        DiveDetailText.depth(context, summary.maxDepthM, locale, imperial),
        DiveDetailText.duration(context, summary.maxDepthAtSeconds),
        DiveDetailText.duration(context, summary.durationSeconds),
    )
    val min = summary.minTemperatureC ?: return head
    val max = summary.maxTemperatureC ?: return head
    val range = if (min == max) {
        DiveDetailText.temperature(context, min, locale, imperial)
    } else {
        context.getString(
            R.string.dive_profile_temperature_range,
            DiveDetailText.temperature(context, min, locale, imperial),
            DiveDetailText.temperature(context, max, locale, imperial),
        )
    }
    return head + " " + context.getString(R.string.dive_profile_temperature, range)
}

@Composable
private fun Participants(dive: DiveView) {
    val context = LocalContext.current
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter)) {
        TileHeading(stringResource(R.string.dive_participants))
        dive.participants.forEachIndexed { index, person ->
            ListRowFrame(showTopDivider = index > 0) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(initials(person.name))
                    Column(Modifier.weight(1f)) {
                        Text(person.name, style = DiveHubText.label)
                        Text(
                            DiveDetailText.role(context, person.role),
                            style = DiveHubText.meta,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** A Dive's position is private: only what the API sends is shown, and nothing is sent anywhere by itself. */
@Composable
private fun Position(latitude: Double, longitude: Double, locale: Locale) {
    val context = LocalContext.current
    Tile(Modifier.fillMaxWidth().padding(horizontal = BodyGutter).testTag("dive_position")) {
        TileHeading(stringResource(R.string.dive_position))
        ListRowFrame {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiveHubIcon(
                    R.drawable.ic_map_pin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(RecordingIconSize),
                )
                Text(
                    DiveDetailText.position(context, latitude, longitude, locale),
                    style = DiveHubText.label,
                )
            }
        }
    }
}
