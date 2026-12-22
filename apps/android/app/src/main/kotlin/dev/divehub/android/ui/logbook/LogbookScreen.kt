package dev.divehub.android.ui.logbook

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.AvatarStack
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.BottomSheet
import dev.divehub.android.ui.components.ContentRevealMs
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.DiveRow
import dev.divehub.android.ui.components.FilterChip
import dev.divehub.android.ui.components.KitSpinner
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.LocalQuietActionAlignment
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.SummaryCard
import dev.divehub.android.ui.components.SummaryFigure
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.rememberReducedMotion
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.android.ui.writes.WriteQueueLine
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemParticipantsItem
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.logbook.FilterChip as FilterChipState
import dev.divehub.shared.logbook.LogbookFilter
import dev.divehub.shared.logbook.LogbookMonth
import dev.divehub.shared.logbook.SAME_DAY_SECONDS
import dev.divehub.shared.logbook.filterChips
import dev.divehub.shared.logbook.initials
import dev.divehub.shared.logbook.mixName
import dev.divehub.shared.logbook.monthGroups
import dev.divehub.shared.logbook.sketchScale
import java.util.Locale

private val LogbookGutter = 14.dp
private val ListItemGap = 10.dp
private val BodyGap = 14.dp
private val BodyBottom = 20.dp

/** The dive-number column from the F1 frame: 2ch at 12 sp, growing with the font scale. */
private val NumberColumn = 16.dp

/** The fixed filter target and its count bubble (F1 `.ib` and `.bdg`). */
private val FilterTarget = 48.dp
private val BadgeMin = 18.dp
private val BadgeTop = 5.dp
private val BadgeEnd = 3.dp
private val BadgeHorizontalPadding = 5.dp
private const val BadgeMaxFontScale = 1.3f
private val FilterBadgeShape = RoundedCornerShape(9.dp)

/** The sync line's icon, the progress bar and the skeleton row marks from the F1 frame. */
private val SyncIconSize = 16.dp
private val ProgressBarHeight = 6.dp
private val ProgressBarRadius = 3.dp
private val SkeletonNumberHeight = 12.dp
private val SkeletonTitleHeight = 16.dp
private val SkeletonLineHeight = 13.dp
private val SkeletonRowGap = 6.dp
private val SkeletonNumberWidth = 16.dp
private val SkeletonFigureWidth = 36.dp
private val MonthSkeletonWidth = 60.dp
private val FocusReveal = 32.dp
private val LoadingRowInset = 26.dp

/** The pre-count sync bar: a short ink segment that slides across the track (static at the start with reduced motion). */
private const val SyncIndeterminateSegment = 0.18f
private const val SyncIndeterminateMs = 1_200

/** Handles for the arrival tests; the skeleton's bars stay decorative for TalkBack. */
internal const val LogbookLoadingSkeletonTag = "logbook_loading_skeleton"
internal const val LogbookSyncingSkeletonTag = "logbook_syncing_skeleton"
internal const val LogbookSyncProgressTag = "logbook_sync_progress"

private val SectionTitleStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp)
private val NumberStyle: TextStyle = DiveHubText.meta.copy(lineHeight = 19.sp)
private val SheetTitleStyle: TextStyle = DiveHubText.bodyStrong.copy(
    fontSize = 18.sp,
    lineHeight = 23.sp,
    fontWeight = FontWeight.Medium,
)
private val FilterBadgeStyle: TextStyle = TextStyle(
    fontSize = 11.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.SemiBold,
)

/** Which of the screen's non-loading states is on stage; [Crossfade] fades it in once data arrives. */
private enum class LogbookPhase { Offline, Error, List }

/**
 * The logbook route: the list keeps its filters in the view model and its scroll position in the destination's saved
 * state. [focusDiveId] and [focusPosition] are a Dive the User came back from; the list loads up to its row when a
 * server-answered filter still has pages to append, scrolls to it, then [onFocusHandled] clears them.
 */
@Composable
fun LogbookRoute(
    viewModel: LogbookViewModel,
    units: String?,
    onOpenDive: (String, Set<LogbookFilter>) -> Unit,
    focusDiveId: String? = null,
    focusPosition: Int? = null,
    onFocusHandled: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LogbookScreen(
        state = state,
        units = units,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onShowAll = viewModel::showAll,
        onLoadMore = viewModel::loadMore,
        onToggleFilter = viewModel::toggle,
        focusDiveId = focusDiveId,
        focusPosition = focusPosition,
        onFocusHandled = onFocusHandled,
        onOpenDive = { dive -> onOpenDive(dive.id, state.filters) },
    )
}

/**
 * The logbook's one screen (ADR 0040; F1 frames A-11 to A-12): the four-figure summary card above month groups of
 * tiles, "Show only" filters behind the top bar's filter action, the applied filters as selected chips above the
 * summary, and pull-to-refresh. The stored filters read the whole list; the two server-answered ones append their
 * pages as the list nears its end. Everything here is drawn from [state], so the contract-visible states have
 * screenshot tests.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogbookScreen(
    state: LogbookUiState,
    units: String?,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onShowAll: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleFilter: (LogbookFilter) -> Unit,
    onOpenDive: (DiveListViewDivesItem) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    focusDiveId: String? = null,
    focusPosition: Int? = null,
    onFocusHandled: () -> Unit = {},
) {
    val data = state.data
    // One grouping for the list and the focus effect; a sync write replaces the data, a status update does not.
    val groups = remember(data) { data?.let { monthGroups(it.dives, it.months) }.orEmpty() }
    val counts = state.data?.counts ?: state.lastCounts
    val chips = counts?.let { filterChips(it, state.filters) }.orEmpty()
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(chips.isEmpty()) {
        if (chips.isEmpty()) filtersOpen = false
    }

    val progress = state.syncProgress
    val totalSync = (progress?.storedDives ?: 0L).toInt()
    val doneSync = (progress?.detailedDives ?: 0L).toInt()
    // Every state without a list, an error or the offline notice is a loading state; none draws an empty background.
    val loading = data == null && state.error == null && !state.offline
    val syncing = loading && progress?.syncing == true
    val focusRequester = remember { BringIntoViewRequester() }
    val revealPx = with(LocalDensity.current) { FocusReveal.toPx() }

    LaunchedEffect(focusDiveId, focusPosition, state.paged, groups, state.loadingPage, state.pageError) {
        if (data == null || (focusDiveId == null && focusPosition == null)) return@LaunchedEffect
        // A server-answered filter appends pages; load up to the Dive's position before looking for its row.
        if (state.paged && focusPosition != null && data.dives.size < focusPosition && data.dives.size < data.total) {
            if (!state.loadingPage && !state.pageError) onLoadMore()
            return@LaunchedEffect
        }
        if (focusDiveId != null) {
            val index = logbookTileItemIndex(groups, focusDiveId)
            if (index != null) {
                listState.scrollToItem(index)
                withFrameNanos { }
                listState.scrollBy(-revealPx)
                withFrameNanos { }
                focusRequester.bringIntoView()
            }
        }
        onFocusHandled()
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            DiveHubTopBar(
                title = stringResource(R.string.logbook_title),
                titleModifier = Modifier.semantics { heading() },
                actions = {
                    if (chips.isNotEmpty()) {
                        FilterAction(selectedCount = state.filters.size, onClick = { filtersOpen = true })
                    }
                },
            )
            Skeleton(
                loading = loading,
                modifier = Modifier.fillMaxSize(),
                skeleton = {
                    if (syncing) SyncingSkeleton(done = doneSync, total = totalSync) else LoadingSkeleton()
                },
                content = {
                    val phase = when {
                        state.offline && data == null -> LogbookPhase.Offline
                        state.error != null && data == null -> LogbookPhase.Error
                        else -> LogbookPhase.List
                    }
                    val reducedMotion = rememberReducedMotion()
                    Crossfade(
                        targetState = phase,
                        modifier = Modifier.fillMaxSize(),
                        animationSpec = tween(if (reducedMotion) 0 else ContentRevealMs),
                        label = "logbook content",
                    ) { shown ->
                        when (shown) {
                            LogbookPhase.Offline -> OfflineState(onRetry)
                            LogbookPhase.Error -> ErrorState(state.error ?: ErrorCodes.SERVER_ERROR, onRetry)
                            LogbookPhase.List -> PullToRefreshBox(
                                isRefreshing = state.refreshing,
                                onRefresh = onRefresh,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                LogbookList(
                                    state = state,
                                    units = units,
                                    groups = groups,
                                    chips = chips,
                                    onRefresh = onRefresh,
                                    onRetry = onRetry,
                                    onShowAll = onShowAll,
                                    onLoadMore = onLoadMore,
                                    onToggleFilter = onToggleFilter,
                                    onOpenDive = onOpenDive,
                                    listState = listState,
                                    focusDiveId = focusDiveId,
                                    focusRequester = focusRequester,
                                )
                            }
                        }
                    }
                },
            )
        }

        if (filtersOpen && chips.isNotEmpty()) {
            FilterSheet(
                state = state,
                chips = chips,
                onToggle = onToggleFilter,
                onShowAll = onShowAll,
                onDismiss = { filtersOpen = false },
            )
        }
    }
}

@Composable
private fun FilterAction(selectedCount: Int, onClick: () -> Unit) {
    val label = if (selectedCount > 0) {
        stringResource(R.string.logbook_filters_selected, selectedCount)
    } else {
        stringResource(R.string.logbook_filters)
    }
    val iconColor = MaterialTheme.colorScheme.onBackground
    val badgeBg = DiveHubColors.ink
    val badgeText = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .size(FilterTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_funnel,
            contentDescription = null,
            tint = iconColor,
        )
        if (selectedCount > 0) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(BadgeMaxFontScale)),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = BadgeTop, end = BadgeEnd)
                        .defaultMinSize(minWidth = BadgeMin, minHeight = BadgeMin)
                        .clip(FilterBadgeShape)
                        .background(badgeBg)
                        .padding(horizontal = BadgeHorizontalPadding)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = selectedCount.toString(),
                        style = FilterBadgeStyle,
                        color = badgeText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSheet(
    state: LogbookUiState,
    chips: List<FilterChipState>,
    onToggle: (LogbookFilter) -> Unit,
    onShowAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val offline = state.offline || state.filterUnavailable
    BottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = Spacing.s3),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Text(
                stringResource(R.string.logbook_show_only),
                modifier = Modifier.semantics { heading() },
                style = SheetTitleStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (offline) {
                Text(
                    stringResource(R.string.logbook_filter_offline),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Filters(
                chips = chips,
                connected = state.providers.connected,
                offline = offline,
                onToggle = onToggle,
            )
            val data = state.data
            val applied = state.filters.isNotEmpty()
            if (data != null) {
                val total = data.totals.dives
                Text(
                    if (applied) {
                        pluralStringResource(R.plurals.logbook_match_range, total, data.total, total)
                    } else {
                        pluralStringResource(R.plurals.logbook_all_dives, total, total)
                    },
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = DiveHubText.label,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                if (applied) {
                    Button(
                        text = stringResource(R.string.logbook_clear_all),
                        onClick = onShowAll,
                        variant = ButtonVariant.Quiet,
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                val matching = data?.total
                Button(
                    text = when {
                        !applied -> stringResource(R.string.logbook_show_all)
                        matching != null -> pluralStringResource(R.plurals.logbook_show_dives, matching, matching)
                        else -> stringResource(R.string.logbook_show_results)
                    },
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun LoadingSkeleton() {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = LogbookText.imperial(null, locale)
    val scale = LocalDensity.current.fontScale
    Column(
        Modifier
            .fillMaxSize()
            .testTag(LogbookLoadingSkeletonTag)
            .verticalScroll(rememberScrollState())
            .padding(start = LogbookGutter, end = LogbookGutter, bottom = BodyBottom),
    ) {
        SummaryCard(
            figures = summaryFigures(data = null, locale = locale, imperial = imperial),
            loading = true,
        )
        Spacer(Modifier.height(20.dp))
        SkeletonBar(
            Modifier
                .padding(start = 2.dp)
                .width(MonthSkeletonWidth * scale),
            height = SkeletonTitleHeight,
        )
        Spacer(Modifier.height(10.dp))
        LogbookRowsTile {
            repeat(5) { index -> SkeletonDiveRow(index) }
        }
    }
}

@Composable
private fun SyncingSkeleton(done: Int, total: Int) {
    val countable = total > 0 && done > 0
    val startingText = stringResource(R.string.logbook_sync_progress_starting)
    val exactText = if (countable) {
        stringResource(R.string.logbook_sync_progress, done, total)
    } else {
        startingText
    }
    val tenth = if (countable) ((done.toLong() * 10) / total).toInt().coerceIn(0, 10) else 0
    val announcedText = if (tenth > 0) {
        val announcedDone = (((tenth.toLong() * total) + 9) / 10).toInt().coerceAtMost(done).coerceAtMost(total)
        stringResource(R.string.logbook_sync_progress, announcedDone, total)
    } else {
        startingText
    }
    Column(
        Modifier
            .fillMaxSize()
            .testTag(LogbookSyncingSkeletonTag)
            .verticalScroll(rememberScrollState())
            .padding(start = LogbookGutter, end = LogbookGutter, bottom = BodyBottom),
    ) {
        Tile {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Box {
                    Text(
                        exactText,
                        style = SectionTitleStyle,
                    )
                    Box(
                        Modifier
                            .size(0.dp)
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = announcedText
                            },
                    )
                }
                SyncProgressBar(done = if (countable) done else 0, total = if (countable) total else 0)
                Text(
                    stringResource(R.string.logbook_sync_continue),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(BodyGap))
        LogbookRowsTile {
            repeat(3) { index -> SkeletonDiveRow(index) }
        }
    }
}

@Composable
private fun SyncProgressBar(done: Int, total: Int) {
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    Box(
        Modifier
            .fillMaxWidth()
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(ProgressBarRadius))
            .background(DiveHubColors.border)
            .testTag(LogbookSyncProgressTag)
            .semantics {
                progressBarRangeInfo = if (total > 0) {
                    ProgressBarRangeInfo(done.toFloat(), 0f..total.toFloat())
                } else {
                    ProgressBarRangeInfo.Indeterminate
                }
            },
    ) {
        if (total > 0) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(DiveHubColors.ink),
            )
        } else {
            val offset = rememberSyncSegmentOffset()
            val segmentColor = DiveHubColors.ink
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val width = size.width * SyncIndeterminateSegment
                        val x = (size.width - width) * offset
                        drawRoundRect(
                            color = segmentColor,
                            topLeft = Offset(x, 0f),
                            size = Size(width, size.height),
                            cornerRadius = CornerRadius(ProgressBarRadius.toPx()),
                        )
                    },
            )
        }
    }
}

@Composable
private fun rememberSyncSegmentOffset(): Float {
    if (rememberReducedMotion()) return 0f
    return rememberInfiniteTransition(label = "sync progress").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(SyncIndeterminateMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sync segment offset",
    ).value
}

@Composable
private fun SkeletonDiveRow(index: Int) {
    val scale = LocalDensity.current.fontScale
    val titleFraction = when (index % 3) {
        0 -> 0.55f
        1 -> 0.45f
        else -> 0.60f
    }
    val lineFraction = when (index % 3) {
        0 -> 0.70f
        1 -> 0.80f
        else -> 0.65f
    }
    val line = DiveHubColors.border
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                if (index > 0) {
                    val y = 0.5.dp.toPx()
                    drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
            }
            .padding(vertical = Spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.Top,
    ) {
        SkeletonBar(Modifier.width(SkeletonNumberWidth * scale), height = SkeletonNumberHeight)
        Column(Modifier.weight(1f)) {
            SkeletonBar(Modifier.fillMaxWidth(titleFraction), height = SkeletonTitleHeight)
            Spacer(Modifier.height(SkeletonRowGap))
            SkeletonBar(Modifier.fillMaxWidth(lineFraction), height = SkeletonLineHeight)
        }
        SkeletonBar(Modifier.width(SkeletonFigureWidth * scale), height = SkeletonTitleHeight)
    }
}

@Composable
private fun OfflineState(onRetry: () -> Unit) {
    EmptyPage(
        title = stringResource(R.string.logbook_offline_title),
        message = stringResource(R.string.logbook_offline),
        action = {
            Button(
                text = stringResource(R.string.logbook_retry),
                onClick = onRetry,
                icon = R.drawable.ic_refresh_cw,
            )
        },
    )
}

@Composable
private fun ErrorState(code: String, onRetry: () -> Unit) {
    val context = LocalContext.current
    val message = when (code) {
        ErrorCodes.SIGN_IN_REQUIRED -> context.getString(R.string.error_sign_in_required)
        ErrorCodes.SERVER_ERROR -> context.getString(R.string.error_server)
        else -> context.getString(R.string.error_unknown)
    }
    EmptyPage(
        title = stringResource(R.string.logbook_error_title),
        message = message,
        action = {
            Button(
                text = stringResource(R.string.logbook_retry),
                onClick = onRetry,
                icon = R.drawable.ic_refresh_cw,
            )
        },
    )
}

@Composable
private fun EmptyPage(title: String, message: String, action: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = LogbookGutter, end = LogbookGutter, bottom = BodyBottom)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        EmptyTile(title = title, message = message, action = action)
    }
}

@Composable
private fun EmptyTile(title: String, message: String, action: @Composable () -> Unit) {
    Tile {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Text(
                title,
                modifier = Modifier.semantics { heading() },
                style = DiveHubText.bodyStrong,
            )
            Text(
                message,
                style = DiveHubText.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalQuietActionAlignment provides Alignment.CenterStart,
            ) {
                action()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun LogbookList(
    state: LogbookUiState,
    units: String?,
    groups: List<LogbookMonth>,
    chips: List<FilterChipState>,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onShowAll: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleFilter: (LogbookFilter) -> Unit,
    onOpenDive: (DiveListViewDivesItem) -> Unit,
    listState: LazyListState,
    focusDiveId: String?,
    focusRequester: BringIntoViewRequester,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = LogbookText.imperial(units, locale)
    val data = state.data ?: return
    val scaleM = sketchScale(data.totals.deepestM)
    val filtersEmpty = state.filters.isEmpty()
    val applied = chips.filter { it.applied }
    val empty = data.total == 0
    val background = MaterialTheme.colorScheme.background

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(background),
        contentPadding = PaddingValues(start = LogbookGutter, end = LogbookGutter, bottom = BodyBottom),
        verticalArrangement = Arrangement.spacedBy(ListItemGap),
    ) {
        item(key = "header") {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BodyGap),
            ) {
                if (!empty) LogbookSyncLine(state)
                WriteQueueLine()
                if (state.error != null) RefreshErrorNotice(onRetry)
                if (applied.isNotEmpty()) {
                    AppliedFilters(applied, state.providers.connected, onToggleFilter)
                }
                if (!empty) {
                    SummaryCard(
                        figures = summaryFigures(data, locale, imperial),
                        modifier = Modifier.testTag("logbook-summary"),
                    )
                    if (!filtersEmpty) {
                        ResultLine(data)
                    }
                } else if (filtersEmpty) {
                    EmptyTile(
                        title = stringResource(R.string.logbook_empty_title),
                        message = stringResource(R.string.logbook_none),
                        action = {
                            Button(
                                text = stringResource(R.string.logbook_refresh),
                                onClick = onRefresh,
                                variant = ButtonVariant.Secondary,
                                icon = R.drawable.ic_refresh_cw,
                            )
                        },
                    )
                } else {
                    EmptyTile(
                        title = stringResource(R.string.logbook_no_match_title),
                        message = stringResource(
                            R.string.logbook_no_match_filters,
                            state.filters.map { LogbookText.filterName(context, it, state.providers.connected) }
                                .joinToString(", "),
                        ),
                        action = {
                            Button(
                                text = stringResource(R.string.logbook_show_all),
                                onClick = onShowAll,
                            )
                        },
                    )
                }
            }
        }

        if (!empty) {
            groups.forEachIndexed { index, group ->
                val month = group.month
                if (month != null) {
                    stickyHeader(key = "month-$month-$index") {
                        MonthHead(context, month, group.figures?.dives, group.figures?.durationSeconds, locale)
                    }
                }
                item(key = "tile-${month ?: "all"}-$index") {
                    LogbookRowsTile {
                        group.dives.forEachIndexed { rowIndex, dive ->
                            LogbookDiveRow(
                                dive = dive,
                                scaleM = scaleM,
                                providerName = state.providers::nameOf,
                                profilePending = dive.id in state.profilePending,
                                locale = locale,
                                imperial = imperial,
                                showTopDivider = rowIndex > 0,
                                modifier = if (dive.id == focusDiveId) {
                                    Modifier.bringIntoViewRequester(focusRequester)
                                } else {
                                    Modifier
                                },
                                onOpen = { onOpenDive(dive) },
                            )
                        }
                    }
                }
            }
        }

        if (state.paged && !empty) {
            item(key = "page-footer") { PageFooter(state, onLoadMore) }
        }
    }
}

/**
 * The item index of the month tile that holds [diveId]: the header is item 0, then each month has a sticky heading
 * (when dated) followed by its row tile. Null when the filter does not show the Dive.
 */
internal fun logbookTileItemIndex(groups: List<LogbookMonth>, diveId: String): Int? {
    var index = 1
    for (group in groups) {
        if (group.month != null) index += 1
        if (group.dives.any { it.id == diveId }) return index
        index += 1
    }
    return null
}

@Composable
private fun LogbookSyncLine(state: LogbookUiState) {
    if (state.connected) return
    val syncedAt = state.syncedAt ?: return
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.sync_date_pattern)
    val time = formatSyncTime(syncedAt, locale, pattern)
    val text = if (state.offline) {
        stringResource(R.string.logbook_offline_cached, time)
    } else {
        stringResource(R.string.sync_last, time)
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(
            icon = if (state.offline) R.drawable.ic_cloud_off else R.drawable.ic_clock,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.size(SyncIconSize),
        )
        Text(text, style = DiveHubText.meta, color = muted)
    }
}

@Composable
private fun RefreshErrorNotice(onRetry: () -> Unit) {
    Notice(
        text = stringResource(R.string.logbook_refresh_kept),
        level = NoticeLevel.Warning,
        title = stringResource(R.string.logbook_refresh_failed),
        announce = true,
        action = {
            Button(
                text = stringResource(R.string.logbook_retry),
                onClick = onRetry,
                variant = ButtonVariant.Quiet,
                small = true,
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppliedFilters(
    chips: List<FilterChipState>,
    connected: List<String>,
    onToggle: (LogbookFilter) -> Unit,
) {
    val context = LocalContext.current
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        chips.forEach { chip ->
            FilterChip(
                label = LogbookText.filterName(context, chip.filter, connected),
                selected = true,
                onClick = { onToggle(chip.filter) },
                count = chip.count,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filters(
    chips: List<FilterChipState>,
    connected: List<String>,
    offline: Boolean,
    onToggle: (LogbookFilter) -> Unit,
) {
    val context = LocalContext.current
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        chips.forEach { chip ->
            val disabled = offline && chip.filter.needsServer && !chip.applied
            FilterChip(
                label = LogbookText.filterName(context, chip.filter, connected),
                selected = chip.applied,
                onClick = { onToggle(chip.filter) },
                count = chip.count,
                enabled = !disabled,
            )
        }
    }
}

@Composable
private fun ResultLine(data: DiveListView) {
    val total = data.totals.dives
    Text(
        pluralStringResource(R.plurals.logbook_match_range, total, data.total, total),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = DiveHubText.meta,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun summaryFigures(data: DiveListView?, locale: Locale, imperial: Boolean): List<SummaryFigure> {
    val context = LocalContext.current
    val divesLabel = stringResource(R.string.logbook_figure_dives)
    val waterLabel = stringResource(R.string.logbook_figure_water)
    val deepestLabel = stringResource(R.string.logbook_figure_deepest)
    val lastLabel = stringResource(R.string.logbook_figure_last)
    if (data == null) {
        return listOf(
            SummaryFigure(divesLabel, ""),
            SummaryFigure(waterLabel, ""),
            SummaryFigure(deepestLabel, ""),
            SummaryFigure(lastLabel, ""),
        )
    }
    val totals = data.totals
    val water = LogbookText.waterFigure(context, totals.durationSeconds, locale)
    val deepest = totals.deepestM?.let { LogbookText.depthFigure(context, it, locale, imperial) }
        ?: ("–" to null)
    return listOf(
        SummaryFigure(divesLabel, LogbookText.number(locale, totals.dives)),
        SummaryFigure(waterLabel, water.first, water.second),
        SummaryFigure(deepestLabel, deepest.first, deepest.second),
        SummaryFigure(lastLabel, LogbookText.lastDive(context, totals.lastDiveAt, locale)),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthHead(context: Context, month: String, dives: Int?, durationSeconds: Double?, locale: Locale) {
    FlowRow(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 10.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        Text(
            LogbookText.month(context, month, locale),
            modifier = Modifier.semantics { heading() },
            style = SectionTitleStyle,
        )
        if (dives != null && durationSeconds != null) {
            Text(
                context.resources.getQuantityString(
                    R.plurals.logbook_month_figures,
                    dives,
                    dives,
                    LogbookText.duration(context, durationSeconds),
                ),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LogbookDiveRow(
    dive: DiveListViewDivesItem,
    scaleM: Double,
    providerName: (String) -> String,
    profilePending: Boolean,
    locale: Locale,
    imperial: Boolean,
    showTopDivider: Boolean,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val numberWidth = NumberColumn * LocalDensity.current.fontScale
    val day = LogbookText.diveDay(context, dive.startsAt, dive.utcOffsetSeconds, dive.utcOffsetSource, locale)
    val noSite = stringResource(R.string.logbook_no_site)
    val air = stringResource(R.string.dive_air)
    val noRecording = stringResource(R.string.logbook_no_recording)
    val profileSyncing = stringResource(R.string.logbook_profile_pending)
    val fromProvider = dive.fromProvider?.let { stringResource(R.string.logbook_from_provider, providerName(it)) }
    val surfaceInterval = dive.surfaceIntervalSeconds?.takeIf { it < SAME_DAY_SECONDS }?.let {
        stringResource(R.string.logbook_surface_interval, LogbookText.duration(context, it))
    }
    val facts = buildList {
        add(if (dive.site != null) day else noSite)
        dive.gases.forEach { gas -> add(mixName(gas.o2, gas.he, air)) }
        if (dive.recordings == 0) {
            add(noRecording)
            fromProvider?.let { add(it) }
        }
        surfaceInterval?.let { add(it) }
        if (profilePending && dive.recordings > 0) {
            add(profileSyncing)
        }
    }
    val depth = dive.maxDepthM?.let { LogbookText.depthFigure(context, it, locale, imperial) }
    DiveRow(
        title = dive.site?.name ?: day,
        depth = depth?.first ?: "–",
        depthUnit = depth?.second?.takeIf { it.isNotEmpty() },
        duration = LogbookText.duration(context, dive.durationSeconds),
        modifier = modifier,
        leading = {
            Text(
                dive.number?.toString() ?: "–",
                modifier = Modifier.widthIn(min = numberWidth),
                style = NumberStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        },
        facts = facts,
        avatars = if (dive.participants.isEmpty()) {
            null
        } else {
            { Participants(dive.participants) }
        },
        footer = {
            ProfileSketch(
                profile = if (profilePending) null else dive.profile,
                hasRecording = dive.recordings > 0 && !profilePending,
                scaleM = scaleM,
            )
        },
        showTopDivider = showTopDivider,
        onClick = onOpen,
    )
}

@Composable
private fun Participants(people: List<DiveListViewDivesItemParticipantsItem>) {
    val context = LocalContext.current
    val description = context.getString(
        R.string.logbook_with,
        people.joinToString(", ") { "${it.name} (${LogbookText.role(context, it.role)})" },
    )
    Box(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        AvatarStack(people.map { initials(it.name) })
    }
}

/** The end of a server-answered filter's list: a loading row, an inline retry for a failed page, or the total. */
@Composable
private fun PageFooter(state: LogbookUiState, onLoadMore: () -> Unit) {
    val total = state.data?.total ?: return
    when {
        state.pageError -> Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Notice(
                text = stringResource(R.string.logbook_page_kept),
                level = NoticeLevel.Warning,
                title = stringResource(R.string.logbook_page_failed),
                announce = true,
            )
            CompositionLocalProvider(
                LocalButtonStartEdge provides true,
                LocalQuietActionAlignment provides Alignment.CenterStart,
            ) {
                Button(
                    text = stringResource(R.string.logbook_retry),
                    onClick = onLoadMore,
                    variant = ButtonVariant.Quiet,
                    small = true,
                )
            }
        }
        state.hasMore -> {
            LoadingMoreRow()
            LaunchedEffect(state.data.dives.size, state.loadingPage) {
                if (!state.loadingPage) onLoadMore()
            }
        }
        else -> {
            Text(
                pluralStringResource(R.plurals.logbook_end_of_list, total, total),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.s1)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LoadingMoreRow() {
    val label = stringResource(R.string.logbook_loading_more)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = LoadingRowInset, vertical = Spacing.s3)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KitSpinner(color = MaterialTheme.colorScheme.onSurfaceVariant, contentDescription = label)
        Spacer(Modifier.width(Spacing.s2))
        Text(
            label,
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The month's row tile from the F1 frames: the kit tile's surface, radius and lift with the frame's compact 4 dp
 * vertical inset and 12 dp between rows. [Tile] keeps its 16 dp inset for its own callers.
 */
@Composable
private fun LogbookRowsTile(content: @Composable ColumnScope.() -> Unit) {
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
            .padding(start = Spacing.s4, end = Spacing.s4, top = Spacing.s1, bottom = Spacing.s1),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        content = content,
    )
}
