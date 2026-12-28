package dev.divehub.android.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.DiveListRow
import dev.divehub.android.ui.components.EmptyTile
import dev.divehub.android.ui.components.LocalButtonStartEdge
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.ProgressBar
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonDiveRow
import dev.divehub.android.ui.components.SummaryCard
import dev.divehub.android.ui.components.Tile
import dev.divehub.android.ui.components.TileSurface
import dev.divehub.android.ui.components.summaryFigures
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.android.ui.logbook.LogbookUiState
import dev.divehub.android.ui.logbook.LogbookViewModel
import dev.divehub.api.models.DiveListView
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.EquipmentDue
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.logbook.sketchScale
import dev.divehub.shared.sync.SyncProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HomeGutter = 14.dp
private val BodyGap = 14.dp
private val BodyBottom = 20.dp
private val SectionTop = 6.dp
private val HeadingGap = 10.dp
private val SyncIconSize = 16.dp
private const val RecentDives = 3

private val SectionHeadingStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp)

/** Handles for the arrival tests; the skeleton's bars stay decorative for TalkBack. */
internal const val HomeLoadingSkeletonTag = "home_loading_skeleton"
internal const val HomeSyncingSkeletonTag = "home_syncing_skeleton"

/**
 * Home's route: the figures and recent dives from the logbook's local read, the Next step from the equipment due
 * schedules. Both start once per User; a refresh retries both.
 */
@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    logbook: LogbookViewModel,
    userId: String?,
    units: String?,
    onOpenDive: (String) -> Unit,
    onShowAll: () -> Unit,
) {
    val due by viewModel.due.collectAsStateWithLifecycle()
    val state by logbook.state.collectAsStateWithLifecycle()
    LaunchedEffect(userId) {
        val id = userId ?: return@LaunchedEffect
        logbook.startForHome(id)
        viewModel.start(id)
    }
    HomeScreen(
        logbook = state,
        due = due,
        units = units,
        onRefresh = {
            logbook.refresh()
            viewModel.refresh()
        },
        onRetryDue = viewModel::retry,
        onShowAll = onShowAll,
        onOpenDive = { dive -> onOpenDive(dive.id) },
    )
}

/**
 * The Home start screen (F3, A-10): the four-figure summary card, the worst due service as the Next step notice (or
 * its partial warning), the latest three dives as kit rows, and "Show all dives". Every state is drawn from the
 * passed [logbook] and [due], so the contract-visible states have screenshot and behaviour tests.
 */
@Composable
fun HomeScreen(
    logbook: LogbookUiState,
    due: HomeDueState,
    units: String?,
    onRefresh: () -> Unit,
    onRetryDue: () -> Unit,
    onShowAll: () -> Unit,
    onOpenDive: (DiveListViewDivesItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val data = logbook.data
    val loading = data == null && logbook.error == null && !logbook.offline
    val syncing = loading && logbook.syncProgress?.syncing == true
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            DiveHubTopBar(
                title = stringResource(R.string.home_title),
                titleModifier = Modifier.semantics { heading() },
            )
            Skeleton(
                loading = loading,
                modifier = Modifier.fillMaxSize(),
                skeleton = {
                    if (syncing) SyncingBody(logbook.syncProgress) else LoadingBody()
                },
                content = {
                    when {
                        logbook.offline && data == null -> EmptyPage(
                            title = stringResource(R.string.logbook_offline_title),
                            message = stringResource(R.string.logbook_offline),
                        ) {
                            Button(
                                text = stringResource(R.string.logbook_retry),
                                onClick = onRefresh,
                                icon = R.drawable.ic_refresh_cw,
                            )
                        }
                        logbook.error != null && data == null -> EmptyPage(
                            title = stringResource(R.string.logbook_error_title),
                            message = errorMessage(logbook.error),
                        ) {
                            Button(
                                text = stringResource(R.string.logbook_retry),
                                onClick = onRefresh,
                                icon = R.drawable.ic_refresh_cw,
                            )
                        }
                        else -> if (data != null) {
                            HomeBody(
                                logbook = logbook,
                                data = data,
                                due = due,
                                units = units,
                                onRefresh = onRefresh,
                                onRetryDue = onRetryDue,
                                onShowAll = onShowAll,
                                onOpenDive = onOpenDive,
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeBody(
    logbook: LogbookUiState,
    data: DiveListView,
    due: HomeDueState,
    units: String?,
    onRefresh: () -> Unit,
    onRetryDue: () -> Unit,
    onShowAll: () -> Unit,
    onOpenDive: (DiveListViewDivesItem) -> Unit,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(units, locale)
    if (data.total == 0) {
        EmptyPage(
            title = stringResource(R.string.logbook_empty_title),
            message = stringResource(R.string.logbook_none),
        ) {
            Button(
                text = stringResource(R.string.logbook_refresh),
                onClick = onRefresh,
                variant = ButtonVariant.Secondary,
                icon = R.drawable.ic_refresh_cw,
            )
        }
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = HomeGutter, end = HomeGutter, bottom = BodyBottom),
    ) {
        if (logbook.offline) {
            OfflineLine(logbook.syncedAt)
            Spacer(Modifier.height(BodyGap))
        }
        if (logbook.error != null) {
            RefreshErrorNotice(onRefresh)
            Spacer(Modifier.height(BodyGap))
        }
        SummaryCard(
            figures = summaryFigures(data, locale, imperial),
            modifier = Modifier.testTag("home-summary"),
        )
        if (!logbook.offline && due.error) {
            Spacer(Modifier.height(BodyGap + SectionTop))
            SectionHeading(stringResource(R.string.home_next))
            Spacer(Modifier.height(HeadingGap))
            NextErrorNotice(onRetryDue)
        } else if (!logbook.offline && due.due.isNotEmpty()) {
            Spacer(Modifier.height(BodyGap + SectionTop))
            SectionHeading(stringResource(R.string.home_next))
            Spacer(Modifier.height(HeadingGap))
            NextStepNotice(due.due, locale)
        }
        Spacer(Modifier.height(BodyGap + SectionTop))
        SectionHeading(stringResource(R.string.home_recent))
        Spacer(Modifier.height(HeadingGap))
        RecentTile(logbook, data, locale, imperial, onOpenDive)
        Spacer(Modifier.height(BodyGap))
        Button(
            text = stringResource(R.string.logbook_show_all),
            onClick = onShowAll,
            variant = ButtonVariant.Quiet,
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text,
        modifier = Modifier
            .padding(start = 2.dp, end = 2.dp)
            .semantics { heading() },
        style = SectionHeadingStyle,
    )
}

@Composable
private fun RecentTile(
    logbook: LogbookUiState,
    data: DiveListView,
    locale: Locale,
    imperial: Boolean,
    onOpenDive: (DiveListViewDivesItem) -> Unit,
) {
    val scaleM = sketchScale(data.totals.deepestM)
    TileSurface(
        contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = Spacing.s1),
        verticalArrangement = Arrangement.Top,
    ) {
        data.dives.take(RecentDives).forEachIndexed { index, dive ->
            DiveListRow(
                dive = dive,
                scaleM = scaleM,
                providerName = logbook.providers::nameOf,
                profilePending = dive.id in logbook.profilePending,
                locale = locale,
                imperial = imperial,
                showTopDivider = index > 0,
                onOpen = { onOpenDive(dive) },
            )
        }
    }
}

@Composable
private fun NextStepNotice(items: List<EquipmentDue>, locale: Locale) {
    val worst = items.first()
    val level = if (worst.due.state == "overdue") NoticeLevel.Danger else NoticeLevel.Warning
    Notice(
        text = dueBody(worst, more = (items.size - 1).coerceAtLeast(0), locale = locale),
        level = level,
        title = dueTitle(worst),
        announce = true,
        footer = {
            Text(
                stringResource(R.string.home_next_web),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun dueTitle(entry: EquipmentDue): String = when (entry.due.state) {
    "overdue" -> stringResource(R.string.home_next_overdue, entry.itemName, entry.scheduleName)
    "due" -> stringResource(R.string.home_next_due, entry.itemName, entry.scheduleName)
    else -> stringResource(R.string.home_next_due_soon, entry.itemName, entry.scheduleName)
}

@Composable
private fun dueBody(entry: EquipmentDue, more: Int, locale: Locale): String {
    val due = entry.due
    val pattern = stringResource(R.string.home_due_month)
    val parts = buildList {
        due.months?.let { months ->
            add(stringResource(R.string.home_next_due_month, monthYear(months.dueDate, pattern, locale)))
        }
        due.dives?.let { dives ->
            add(
                when {
                    dives.remaining > 0 -> pluralStringResource(
                        R.plurals.home_next_dives_left,
                        dives.remaining,
                        dives.remaining,
                    )
                    dives.remaining == 0 -> pluralStringResource(
                        R.plurals.home_next_dives_reached,
                        dives.used,
                        dives.used,
                    )
                    else -> pluralStringResource(
                        R.plurals.home_next_dives_over,
                        -dives.remaining,
                        -dives.remaining,
                    )
                },
            )
        }
        due.hours?.let { hours -> add(hoursPart(hours.used, hours.remaining, locale)) }
    }
    val main = when {
        parts.isNotEmpty() -> parts.joinToString(", ") + "."
        due.reason != null -> due.reason + "."
        else -> ""
    }
    val cylinder = if (due.state == "overdue" && entry.category == "cylinder") {
        " " + stringResource(R.string.home_next_cylinder_warning)
    } else {
        ""
    }
    val extra = if (more > 0) " " + pluralStringResource(R.plurals.home_next_more, more, more) else ""
    return (main + cylinder + extra).trim()
}

private fun monthYear(date: String, pattern: String, locale: Locale): String = try {
    LocalDate.parse(date).format(DateTimeFormatter.ofPattern(pattern, locale))
} catch (_: Exception) {
    date
}

@Composable
private fun hoursPart(used: Double, remaining: Double, locale: Locale): String {
    fun quantity(value: Double) = if (value == 1.0) 1 else 2
    fun text(value: Double) = Formats.decimal(locale, value, if (value % 1.0 == 0.0) 0 else 1)
    return when {
        remaining > 0 -> pluralStringResource(R.plurals.home_next_hours_left, quantity(remaining), text(remaining))
        remaining == 0.0 -> pluralStringResource(R.plurals.home_next_hours_reached, quantity(used), text(used))
        else -> pluralStringResource(R.plurals.home_next_hours_over, quantity(-remaining), text(-remaining))
    }
}

@Composable
private fun NextErrorNotice(onRetry: () -> Unit) {
    Notice(
        text = stringResource(R.string.home_next_error_body),
        level = NoticeLevel.Warning,
        title = stringResource(R.string.home_next_error_title),
        announce = true,
        footer = { RetryButton(onRetry) },
    )
}

@Composable
private fun RefreshErrorNotice(onRetry: () -> Unit) {
    Notice(
        text = stringResource(R.string.home_refresh_kept),
        level = NoticeLevel.Warning,
        title = stringResource(R.string.home_refresh_failed),
        announce = true,
        footer = { RetryButton(onRetry) },
    )
}

@Composable
private fun RetryButton(onRetry: () -> Unit) {
    CompositionLocalProvider(LocalButtonStartEdge provides true) {
        Button(
            text = stringResource(R.string.logbook_retry),
            onClick = onRetry,
            variant = ButtonVariant.Quiet,
            small = true,
        )
    }
}

@Composable
private fun OfflineLine(syncedAt: String?) {
    val synced = syncedAt ?: return
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val time = formatSyncTime(synced, locale, stringResource(R.string.sync_date_pattern))
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_cloud_off,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.size(SyncIconSize),
        )
        Text(
            stringResource(R.string.logbook_offline_cached, time),
            style = DiveHubText.meta,
            color = muted,
        )
    }
}

@Composable
private fun LoadingBody() {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val imperial = Formats.imperial(null, locale)
    Column(
        Modifier
            .fillMaxSize()
            .testTag(HomeLoadingSkeletonTag)
            .verticalScroll(rememberScrollState())
            .padding(start = HomeGutter, end = HomeGutter, bottom = BodyBottom),
    ) {
        SummaryCard(
            figures = summaryFigures(null, locale, imperial),
            modifier = Modifier.testTag("home-summary"),
            loading = true,
        )
        Spacer(Modifier.height(BodyGap + SectionTop))
        SectionHeading(stringResource(R.string.home_recent))
        Spacer(Modifier.height(HeadingGap))
        TileSurface(
            contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = Spacing.s1),
            verticalArrangement = Arrangement.Top,
        ) {
            repeat(RecentDives) { index -> SkeletonDiveRow(index) }
        }
    }
}

@Composable
private fun SyncingBody(progress: SyncProgress?) {
    val total = (progress?.storedDives ?: 0L).toInt()
    val done = (progress?.detailedDives ?: 0L).toInt()
    val countable = total > 0 && done > 0
    val startingText = stringResource(R.string.logbook_sync_progress_starting)
    val exactText = if (countable) stringResource(R.string.logbook_sync_progress, done, total) else startingText
    val tenth = if (countable) ((done.toLong() * 10) / total).toInt().coerceIn(0, 10) else 0
    val announcedDone = if (tenth > 0) {
        (((tenth.toLong() * total) + 9) / 10).toInt().coerceAtMost(done).coerceAtMost(total)
    } else {
        0
    }
    val announcedText = if (tenth > 0) stringResource(R.string.logbook_sync_progress, announcedDone, total) else startingText
    Column(
        Modifier
            .fillMaxSize()
            .testTag(HomeSyncingSkeletonTag)
            .verticalScroll(rememberScrollState())
            .padding(start = HomeGutter, end = HomeGutter, bottom = BodyBottom),
    ) {
        Tile {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Text(exactText, style = SectionHeadingStyle)
                ProgressBar(
                    done = if (countable) done else 0,
                    total = if (countable) total else 0,
                    announcedDone = announcedDone,
                    announcedText = announcedText,
                )
                Text(
                    stringResource(R.string.logbook_sync_continue),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyPage(title: String, message: String, action: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = HomeGutter, end = HomeGutter, bottom = BodyBottom)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        EmptyTile(title = title, message = message, action = action)
    }
}

@Composable
private fun errorMessage(code: String?): String {
    val context = LocalContext.current
    return when (code) {
        ErrorCodes.SIGN_IN_REQUIRED -> context.getString(R.string.error_sign_in_required)
        ErrorCodes.SERVER_ERROR -> context.getString(R.string.error_server)
        else -> context.getString(R.string.error_unknown)
    }
}
