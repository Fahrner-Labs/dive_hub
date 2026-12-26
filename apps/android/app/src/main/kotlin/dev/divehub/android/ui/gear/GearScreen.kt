package dev.divehub.android.ui.gear

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
import dev.divehub.android.ui.components.EmptyTile
import dev.divehub.android.ui.components.FilterChip
import dev.divehub.android.ui.components.ListRowFrame
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.Segment
import dev.divehub.android.ui.components.SettingsRow
import dev.divehub.android.ui.components.SettingsTile
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.api.models.EquipmentItem
import dev.divehub.shared.equipment.GearDiver
import dev.divehub.shared.equipment.GearDueDimension
import dev.divehub.shared.equipment.GearDuePart
import dev.divehub.shared.equipment.GearGroup
import dev.divehub.shared.equipment.GearItemStatus
import dev.divehub.shared.equipment.GearRow
import dev.divehub.shared.equipment.gearGroups
import dev.divehub.shared.equipment.gearStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GearGutter = 14.dp
private val GearBodyGap = 12.dp
private val GearGroupGap = 6.dp
private val GearBottom = 20.dp
private val GearStatusIcon = 16.dp
private val GearStatusGap = 6.dp
private val GearSkeletonRowGap = Spacing.s2
private val GearSkeletonSecondLine = 10.dp

private val GroupHeadingStyle: TextStyle = DiveHubText.meta.copy(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

/** The Gear destination's route: loads the User's Divers' equipment once and draws its state (A-21, F8). */
@Composable
fun GearRoute(viewModel: GearViewModel, userId: String?) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(userId) { userId?.let(viewModel::start) }
    GearScreen(
        state = state,
        onRetry = viewModel::retry,
        onSelectTab = viewModel::selectTab,
        onToggleDiver = viewModel::toggleDiver,
    )
}

/**
 * The Gear screen (A-21, F8): the service due summary, the Diver filter when several Divers exist, the In use /
 * Past gear segment, and the items grouped by category with their service line. Every state is drawn from [state].
 */
@Composable
fun GearScreen(
    state: GearUiState,
    onRetry: () -> Unit,
    onSelectTab: (GearTab) -> Unit,
    onToggleDiver: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            DiveHubTopBar(
                title = stringResource(R.string.gear_title),
                titleModifier = Modifier.semantics { heading() },
            )
            when {
                state.never -> GearMessagePage(
                    level = NoticeLevel.Info,
                    title = R.string.gear_never_title,
                    body = R.string.gear_never_body,
                    icon = R.drawable.ic_cloud_off,
                    retryEnabled = false,
                    disabledReason = R.string.gear_needs_connection,
                    onRetry = onRetry,
                )
                state.error && state.snapshot == null -> GearMessagePage(
                    level = NoticeLevel.Danger,
                    title = R.string.gear_error_title,
                    body = R.string.gear_error_body,
                    retryEnabled = true,
                    onRetry = onRetry,
                )
                else -> Skeleton(
                    loading = state.loading && state.snapshot == null,
                    modifier = Modifier.fillMaxSize(),
                    label = stringResource(R.string.gear_loading),
                    skeleton = { GearLoadingBody(state.tab, onSelectTab) },
                    content = { GearLoadedBody(state, onSelectTab, onToggleDiver) },
                )
            }
        }
    }
}

@Composable
private fun GearMessagePage(
    level: NoticeLevel,
    @StringRes title: Int,
    @StringRes body: Int,
    @DrawableRes icon: Int? = null,
    retryEnabled: Boolean,
    @StringRes disabledReason: Int? = null,
    onRetry: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GearGutter)
            .padding(top = Spacing.s4, bottom = GearBottom),
        verticalArrangement = Arrangement.spacedBy(GearBodyGap),
    ) {
        Notice(
            text = stringResource(body),
            level = level,
            title = stringResource(title),
            icon = icon,
        )
        Button(
            text = stringResource(R.string.gear_retry),
            onClick = onRetry,
            variant = ButtonVariant.Secondary,
            enabled = retryEnabled,
            icon = R.drawable.ic_refresh_cw,
            disabledReason = disabledReason?.let { stringResource(it) },
        )
    }
}

@Composable
private fun GearLoadingBody(tab: GearTab, onSelectTab: (GearTab) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = GearGutter)
            .padding(top = Spacing.s1, bottom = GearBottom),
        verticalArrangement = Arrangement.spacedBy(GearBodyGap),
    ) {
        GearStatusSegment(tab, onSelectTab)
        SettingsTile {
            repeat(4) { index ->
                ListRowFrame(showTopDivider = index > 0) {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(GearSkeletonRowGap),
                    ) {
                        SkeletonBar(Modifier.fillMaxWidth(0.62f))
                        SkeletonBar(Modifier.fillMaxWidth(0.38f), height = GearSkeletonSecondLine)
                        SkeletonBar(Modifier.fillMaxWidth(0.50f), height = GearSkeletonSecondLine)
                    }
                }
            }
        }
    }
}

@Composable
private fun GearLoadedBody(
    state: GearUiState,
    onSelectTab: (GearTab) -> Unit,
    onToggleDiver: (String) -> Unit,
) {
    val snapshot = state.snapshot ?: return
    val allItems = snapshot.divers.flatMap { it.items }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GearGutter)
            .padding(top = Spacing.s1, bottom = GearBottom),
        verticalArrangement = Arrangement.spacedBy(GearBodyGap),
    ) {
        if (allItems.isEmpty()) {
            EmptyTile(
                title = stringResource(R.string.gear_empty_title),
                message = stringResource(R.string.gear_empty_body),
            )
            return@Column
        }
        val filtering = state.selectedDiverIds.isNotEmpty()
        val shownDivers = snapshot.divers.filter { !filtering || it.id in state.selectedDiverIds }
        val shownItems = shownDivers.flatMap { it.items }
        val inUseItems = shownItems.filter { it.equipmentStatus == "in_use" }
        val pastItems = shownItems.filter { it.equipmentStatus != "in_use" }
        val inUseRows = inUseItems.map { item ->
            val status = gearStatus(item)
            GearRow(item, status.status, status.parts)
        }
        if (state.tab == GearTab.InUse && inUseRows.isNotEmpty()) {
            GearSummary(inUseRows)
        }
        if (snapshot.divers.size > 1) {
            GearDiverChips(snapshot.divers, state.selectedDiverIds, onToggleDiver)
        }
        GearStatusSegment(state.tab, onSelectTab)
        if (state.offline) {
            state.syncedAt?.let { GearOfflineLine(it) }
        }
        val tabItems = if (state.tab == GearTab.InUse) inUseItems else pastItems
        gearGroups(tabItems).forEach { group ->
            GearCategoryGroup(group, state.tab)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GearDiverChips(
    divers: List<GearDiver>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        divers.forEach { diver ->
            FilterChip(
                label = diver.name,
                selected = selected.isEmpty() || diver.id in selected,
                onClick = { onToggle(diver.id) },
            )
        }
    }
}

@Composable
private fun GearStatusSegment(tab: GearTab, onSelectTab: (GearTab) -> Unit) {
    Segment(
        options = listOf(stringResource(R.string.gear_tab_in_use), stringResource(R.string.gear_tab_past)),
        selectedIndex = if (tab == GearTab.InUse) 0 else 1,
        onSelect = { index -> onSelectTab(if (index == 0) GearTab.InUse else GearTab.PastGear) },
        modifier = Modifier.fillMaxWidth(),
        fullWidth = true,
    )
}

@Composable
private fun GearOfflineLine(syncedAt: String) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.sync_date_pattern)
    val time = formatSyncTime(syncedAt, locale, pattern)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(
            R.drawable.ic_cloud_off,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.size(GearStatusIcon),
        )
        Text(stringResource(R.string.gear_offline_from, time), style = DiveHubText.meta, color = muted)
    }
}

@Composable
private fun GearSummary(rows: List<GearRow>) {
    val overdue = rows.filter { it.status == GearItemStatus.Overdue }
    val due = rows.filter { it.status == GearItemStatus.Due }
    val needs = overdue + due
    val soon = rows.filter { it.status == GearItemStatus.Soon }
    when {
        needs.isNotEmpty() -> {
            val context = LocalContext.current
            val resources = context.resources
            val named = if (overdue.isNotEmpty()) overdue else due
            val names = named.joinToString(", ") { it.item.name }
            val base = context.getString(
                if (overdue.isNotEmpty()) R.string.gear_summary_overdue_body else R.string.gear_summary_due_body,
                names,
            )
            val more = if (soon.isNotEmpty()) {
                " " + resources.getQuantityString(R.plurals.gear_summary_more_soon, soon.size, soon.size)
            } else {
                ""
            }
            Notice(
                text = base + more,
                title = resources.getQuantityString(R.plurals.gear_summary_danger_title, needs.size, needs.size),
                level = NoticeLevel.Danger,
                loud = true,
            )
        }
        soon.isNotEmpty() -> Notice(
            text = pluralStringResource(R.plurals.gear_summary_warning_body, soon.size, soon.size),
            title = pluralStringResource(R.plurals.gear_summary_warning_title, soon.size, soon.size),
            level = NoticeLevel.Warning,
            loud = true,
        )
        else -> Row(
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiveHubIcon(
                R.drawable.ic_circle_check,
                contentDescription = null,
                tint = DiveHubColors.good,
                modifier = Modifier.size(GearStatusIcon),
            )
            Text(
                stringResource(R.string.gear_summary_ok),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GearCategoryGroup(group: GearGroup, tab: GearTab) {
    Column(verticalArrangement = Arrangement.spacedBy(GearGroupGap)) {
        Text(
            text = stringResource(categoryTitle(group.category)),
            modifier = Modifier
                .padding(horizontal = Spacing.s1)
                .semantics { heading() },
            style = GroupHeadingStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsTile {
            group.rows.forEachIndexed { index, row ->
                GearRowItem(row = row, tab = tab, showTopDivider = index > 0)
            }
        }
    }
}

@Composable
private fun GearRowItem(row: GearRow, tab: GearTab, showTopDivider: Boolean) {
    SettingsRow(
        title = row.item.name,
        subtitle = row.item.serial?.let { stringResource(R.string.gear_serial, it) },
        icon = categoryIcon(row.item.category),
        showChevron = false,
        showTopDivider = showTopDivider,
        content = {
            when (tab) {
                GearTab.InUse -> GearStatusLine(row)
                GearTab.PastGear -> PastGearMeta(row.item)
            }
        },
    )
}

@Composable
private fun GearStatusLine(row: GearRow) {
    val icon: Int
    val tone: androidx.compose.ui.graphics.Color
    @StringRes val label: Int
    when (row.status) {
        GearItemStatus.Overdue -> {
            icon = R.drawable.ic_octagon_alert
            tone = DiveHubColors.danger
            label = R.string.gear_status_overdue
        }
        GearItemStatus.Due -> {
            icon = R.drawable.ic_octagon_alert
            tone = DiveHubColors.danger
            label = R.string.gear_status_due
        }
        GearItemStatus.Soon -> {
            icon = R.drawable.ic_triangle_alert
            tone = DiveHubColors.warn
            label = R.string.gear_status_soon
        }
        GearItemStatus.Ok -> {
            icon = R.drawable.ic_circle_check
            tone = DiveHubColors.good
            label = R.string.gear_status_ok
        }
        GearItemStatus.None -> {
            icon = R.drawable.ic_info
            tone = DiveHubColors.info
            label = R.string.gear_status_none
        }
    }
    val labelText = stringResource(label)
    val reason = gearReason(row.parts)
    val text = buildAnnotatedString {
        when (row.status) {
            GearItemStatus.Ok, GearItemStatus.None -> append(labelText)
            else -> {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = tone)) { append(labelText) }
                if (reason.isNotBlank()) {
                    append(" \u00B7 ")
                    append(reason)
                }
            }
        }
    }
    Row(
        Modifier.padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(GearStatusGap),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = icon,
            contentDescription = null,
            tint = tone,
            modifier = Modifier.size(GearStatusIcon),
        )
        Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun gearReason(parts: List<GearDuePart>): String {
    if (parts.isEmpty()) return ""
    val combined = parts.size > 1
    val phrases = ArrayList<String>(parts.size)
    for (part in parts) phrases.add(gearPartPhrase(part, combined))
    if (phrases.size == 1) return phrases[0]
    val head = phrases.dropLast(1).joinToString(", ")
    val joined = stringResource(R.string.gear_reason_and_last, head, phrases.last())
    return stringResource(
        if (parts.size == 2) R.string.gear_reason_earlier_two else R.string.gear_reason_earlier_more,
        joined,
    )
}

@Composable
private fun gearPartPhrase(part: GearDuePart, combined: Boolean): String {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    return when (part.dimension) {
        GearDueDimension.Months -> {
            val month = part.dueMonth.orEmpty()
            when {
                !combined -> stringResource(R.string.gear_reason_month, month)
                part.interval == 12.0 -> stringResource(R.string.gear_reason_annual_due, month)
                else -> stringResource(R.string.gear_reason_service_due, month)
            }
        }
        GearDueDimension.Dives -> {
            val used = part.used.toInt()
            val interval = part.interval.toInt()
            if (part.state == "due_soon") {
                pluralStringResource(R.plurals.gear_reason_dives_of, interval, used, interval)
            } else {
                pluralStringResource(R.plurals.gear_reason_dives_reached, interval, interval)
            }
        }
        GearDueDimension.Hours -> {
            fun text(value: Double) = Formats.decimal(locale, value, if (value % 1.0 == 0.0) 0 else 1)
            val quantity = if (part.interval == 1.0) 1 else 2
            if (part.state == "due_soon") {
                pluralStringResource(
                    R.plurals.gear_reason_hours_of,
                    quantity,
                    text(part.used),
                    text(part.interval),
                )
            } else {
                pluralStringResource(R.plurals.gear_reason_hours_reached, quantity, text(part.interval))
            }
        }
    }
}

@Composable
private fun PastGearMeta(item: EquipmentItem) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val status = item.equipmentStatus
    if (status != "sold" && status != "retired" && status != "lost") return
    val date = item.inUseUntil?.let { raw ->
        runCatching {
            LocalDate.parse(raw).format(DateTimeFormatter.ofPattern(context.getString(R.string.gear_date_pattern), locale))
        }.getOrNull()
    }
    val text = if (date != null) {
        val pattern = when (status) {
            "sold" -> R.string.gear_sold_date
            "retired" -> R.string.gear_retired_date
            else -> R.string.gear_lost_date
        }
        context.getString(pattern, date)
    } else {
        val word = when (status) {
            "retired" -> R.string.gear_retired
            "lost" -> R.string.gear_lost
            else -> R.string.gear_sold
        }
        context.getString(word)
    }
    Spacer(Modifier.height(2.dp))
    Text(text, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@DrawableRes
private fun categoryIcon(category: String): Int = when (category) {
    "regulator" -> R.drawable.ic_gear_regulator
    "bcd", "wing", "backplate" -> R.drawable.ic_gear_bcd
    "cylinder" -> R.drawable.ic_gear_tank
    "drysuit" -> R.drawable.ic_gear_drysuit
    "wetsuit" -> R.drawable.ic_gear_wetsuit
    "dive_computer" -> R.drawable.ic_watch
    "transmitter" -> R.drawable.ic_radio
    "light" -> R.drawable.ic_flashlight
    "camera" -> R.drawable.ic_camera
    "fins" -> R.drawable.ic_gear_fins
    else -> R.drawable.ic_package
}

@StringRes
private fun categoryTitle(category: String): Int = when (category) {
    "regulator" -> R.string.gear_category_regulator
    "bcd" -> R.string.gear_category_bcd
    "wing" -> R.string.gear_category_wing
    "backplate" -> R.string.gear_category_backplate
    "cylinder" -> R.string.gear_category_cylinder
    "drysuit" -> R.string.gear_category_drysuit
    "wetsuit" -> R.string.gear_category_wetsuit
    "dive_computer" -> R.string.gear_category_dive_computer
    "transmitter" -> R.string.gear_category_transmitter
    "light" -> R.string.gear_category_light
    "camera" -> R.string.gear_category_camera
    "fins" -> R.string.gear_category_fins
    else -> R.string.gear_category_other
}
