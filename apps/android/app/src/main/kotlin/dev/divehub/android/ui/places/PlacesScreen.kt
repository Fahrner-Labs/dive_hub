package dev.divehub.android.ui.places

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonRingSpace
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.EmptyTile
import dev.divehub.android.ui.components.KitSpinner
import dev.divehub.android.ui.components.KitSpinnerSize
import dev.divehub.android.ui.components.ListRowFrame
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.ProgressBar
import dev.divehub.android.ui.components.SearchField
import dev.divehub.android.ui.components.Segment
import dev.divehub.android.ui.components.SettingsRow
import dev.divehub.android.ui.components.SettingsTile
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.formatSyncTime
import dev.divehub.shared.places.PlaceAttribution
import dev.divehub.shared.places.PlaceCentre
import dev.divehub.shared.places.PlaceSite
import java.util.Locale

private val PlacesGutter = 14.dp
private val PlacesBodyGap = 14.dp
private val PlacesBottom = 20.dp
private val PlacesLeadIcon = 22.dp
private val PlacesSyncIcon = 16.dp
private val PlacesSkeletonLead = 22.dp
private val PlacesSkeletonSecondLine = 10.dp

/** The Places destination's route: loads the cached Dive sites and Dive centres once and draws the selected list. */
@Composable
fun PlacesRoute(viewModel: PlacesViewModel, userId: String?) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(userId) { userId?.let(viewModel::start) }
    PlacesScreen(
        state = state,
        onRetry = viewModel::retry,
        onSelectSegment = viewModel::selectSegment,
        onQueryChange = viewModel::setQuery,
    )
}

/**
 * The Places screen (A-20, F8): the Dive sites and Dive centres segment, search, the read-only site or centre list
 * with its counts and the OSM attribution once under the sites, and every state the approved frame draws.
 */
@Composable
fun PlacesScreen(
    state: PlacesUiState,
    onRetry: () -> Unit,
    onSelectSegment: (PlacesSegment) -> Unit,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenUrl: ((String) -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    val openUrl = onOpenUrl ?: { url -> uriHandler.openUri(url) }
    val hasData = !state.loading && !state.never && !state.error
    val rowsEmpty = when (state.segment) {
        PlacesSegment.Sites -> state.sites.isEmpty()
        PlacesSegment.Centres -> state.centres.isEmpty()
    }
    val showSearch = when {
        state.never || state.error -> false
        state.loading -> true
        else -> !rowsEmpty || state.query.isNotBlank()
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding(),
        ) {
            DiveHubTopBar(
                title = stringResource(R.string.places_title),
                titleModifier = Modifier.semantics { heading() },
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PlacesGutter)
                    .padding(top = Spacing.s1, bottom = PlacesBottom),
                verticalArrangement = Arrangement.spacedBy(PlacesBodyGap),
            ) {
                PlacesSegmentControl(state.segment, onSelectSegment)
                if (showSearch) {
                    SearchField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        label = stringResource(R.string.places_search_label),
                        placeholder = stringResource(
                            if (state.segment == PlacesSegment.Sites) {
                                R.string.places_search_sites
                            } else {
                                R.string.places_search_centres
                            },
                        ),
                        showLabel = false,
                        clearContentDescription = stringResource(R.string.places_clear_search),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                when {
                    state.loading -> Skeleton(
                        loading = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.places_loading),
                        skeleton = { PlacesLoadingTile(state.segment) },
                    )
                    state.never -> PlacesNever(onRetry)
                    state.error -> PlacesError(state.segment, onRetry)
                    hasData -> PlacesContent(
                        state = state,
                        onQueryChange = onQueryChange,
                        onOpenUrl = openUrl,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlacesSegmentControl(segment: PlacesSegment, onSelect: (PlacesSegment) -> Unit) {
    Segment(
        options = listOf(
            stringResource(R.string.places_segment_sites),
            stringResource(R.string.places_segment_centres),
        ),
        selectedIndex = if (segment == PlacesSegment.Sites) 0 else 1,
        onSelect = { index -> onSelect(if (index == 0) PlacesSegment.Sites else PlacesSegment.Centres) },
        modifier = Modifier.fillMaxWidth(),
        fullWidth = true,
    )
}

@Composable
private fun PlacesNever(onRetry: () -> Unit) {
    Notice(
        text = stringResource(R.string.places_never_body),
        title = stringResource(R.string.places_never_title),
        level = NoticeLevel.Info,
        icon = R.drawable.ic_cloud_off,
    )
    Button(
        text = stringResource(R.string.places_retry),
        onClick = onRetry,
        variant = ButtonVariant.Secondary,
        enabled = false,
        icon = R.drawable.ic_refresh_cw,
        disabledReason = stringResource(R.string.places_needs_connection),
    )
}

@Composable
private fun PlacesError(segment: PlacesSegment, onRetry: () -> Unit) {
    Notice(
        text = stringResource(R.string.places_error_body),
        title = stringResource(
            if (segment == PlacesSegment.Sites) R.string.places_error_sites_title else R.string.places_error_centres_title,
        ),
        level = NoticeLevel.Danger,
    )
    Button(
        text = stringResource(R.string.places_retry),
        onClick = onRetry,
        variant = ButtonVariant.Secondary,
        icon = R.drawable.ic_refresh_cw,
    )
}

@Composable
private fun PlacesContent(
    state: PlacesUiState,
    onQueryChange: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val query = state.query.trim()
    if (state.offline) {
        state.syncedAt?.let { PlacesOfflineLine(it, state.segment) }
    }
    if (state.syncing) {
        PlacesSyncingLine(state)
    }
    when (state.segment) {
        PlacesSegment.Sites -> PlacesSites(state, locale, query, onQueryChange, onOpenUrl)
        PlacesSegment.Centres -> PlacesCentres(state, locale, query, onQueryChange)
    }
}

@Composable
private fun PlacesSites(
    state: PlacesUiState,
    locale: Locale,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    if (state.sites.isEmpty() && query.isEmpty()) {
        EmptyTile(
            title = stringResource(R.string.places_empty_sites_title),
            message = stringResource(R.string.places_empty_sites_body),
        )
        return
    }
    val shown = if (query.isEmpty()) {
        state.sites
    } else {
        state.sites.filter { site ->
            val haystack = listOfNotNull(site.name, placeText(site.place, locale)).joinToString(" ")
            haystack.contains(query, ignoreCase = true)
        }
    }
    if (query.isNotEmpty()) {
        PlacesResultLine(
            segment = PlacesSegment.Sites,
            matching = shown.size,
            total = state.sites.size,
            query = query,
        )
    }
    if (shown.isEmpty()) {
        PlacesNoMatch(
            segment = PlacesSegment.Sites,
            query = query,
            onClear = { onQueryChange("") },
        )
        return
    }
    SettingsTile {
        shown.forEachIndexed { index, site ->
            PlacesSiteRow(site, locale, showTopDivider = index > 0)
        }
    }
    val shownAttribution = shown.firstNotNullOfOrNull { it.attribution }
    if (shownAttribution != null) {
        PlacesAttributionRow(shownAttribution, onOpenUrl)
    }
}

@Composable
private fun PlacesCentres(
    state: PlacesUiState,
    locale: Locale,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    if (state.centres.isEmpty() && query.isEmpty()) {
        EmptyTile(
            title = stringResource(R.string.places_empty_centres_title),
            message = stringResource(R.string.places_empty_centres_body),
        )
        return
    }
    val shown = if (query.isEmpty()) {
        state.centres
    } else {
        state.centres.filter { centre ->
            val haystack = listOfNotNull(centre.displayName, placeText(centre.place, locale)).joinToString(" ")
            haystack.contains(query, ignoreCase = true)
        }
    }
    if (query.isNotEmpty()) {
        PlacesResultLine(
            segment = PlacesSegment.Centres,
            matching = shown.size,
            total = state.centres.size,
            query = query,
        )
    }
    if (shown.isEmpty()) {
        PlacesNoMatch(
            segment = PlacesSegment.Centres,
            query = query,
            onClear = { onQueryChange("") },
        )
        return
    }
    SettingsTile {
        shown.forEachIndexed { index, centre ->
            PlacesCentreRow(centre, locale, showTopDivider = index > 0)
        }
    }
}

@Composable
private fun PlacesSiteRow(site: PlaceSite, locale: Locale, showTopDivider: Boolean) {
    SettingsRow(
        title = site.name,
        icon = R.drawable.ic_map_pin,
        showChevron = false,
        showTopDivider = showTopDivider,
        subtitle = placeText(site.place, locale),
        content = {
            site.diveCount?.let { count ->
                Text(
                    diveCountText(count),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                )
            }
        },
    )
}

@Composable
private fun PlacesCentreRow(centre: PlaceCentre, locale: Locale, showTopDivider: Boolean) {
    SettingsRow(
        title = centre.displayName,
        icon = R.drawable.ic_store,
        showChevron = false,
        showTopDivider = showTopDivider,
        subtitle = placeText(centre.place, locale),
        content = {
            Text(
                centreSitesText(centre.siteCount),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            )
        },
    )
}

@Composable
private fun diveCountText(count: Int): String =
    if (count == 0) stringResource(R.string.places_site_no_dives) else pluralStringResource(R.plurals.places_site_dives, count, count)

@Composable
private fun centreSitesText(count: Int): String =
    if (count == 0) {
        stringResource(R.string.places_centre_no_sites)
    } else {
        pluralStringResource(R.plurals.places_centre_sites, count, count)
    }

@Composable
private fun PlacesResultLine(segment: PlacesSegment, matching: Int, total: Int, query: String) {
    if (matching == 0) {
        Text(
            stringResource(
                if (segment == PlacesSegment.Sites) R.string.places_no_match_sites else R.string.places_no_match_centres,
                query,
            ),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Text(
            pluralStringResource(
                if (segment == PlacesSegment.Sites) R.plurals.places_result_sites else R.plurals.places_result_centres,
                total,
                matching,
                total,
            ),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlacesNoMatch(segment: PlacesSegment, query: String, onClear: () -> Unit) {
    val title = stringResource(
        if (segment == PlacesSegment.Sites) R.string.places_no_match_sites else R.string.places_no_match_centres,
        query,
    )
    EmptyTile(
        title = title,
        message = stringResource(R.string.places_no_match_body),
        action = {
            Button(
                text = stringResource(R.string.places_clear_search),
                onClick = onClear,
                variant = ButtonVariant.Quiet,
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlacesAttributionRow(attribution: PlaceAttribution, onOpen: (String) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.places_attribution_lead),
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            text = attribution.text,
            onClick = { onOpen(attribution.url) },
            modifier = Modifier.offset(x = -ButtonRingSpace),
            variant = ButtonVariant.Quiet,
            small = true,
        )
    }
}

@Composable
private fun PlacesOfflineLine(syncedAt: String, segment: PlacesSegment) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.sync_date_pattern)
    val time = formatSyncTime(syncedAt, locale, pattern)
    val text = stringResource(
        if (segment == PlacesSegment.Sites) R.string.places_offline_sites else R.string.places_offline_centres,
        time,
    )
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
            modifier = Modifier.size(PlacesSyncIcon),
        )
        Text(text, style = DiveHubText.meta, color = muted)
    }
}

@Composable
private fun PlacesSyncingLine(state: PlacesUiState) {
    val sites = state.segment == PlacesSegment.Sites
    val total = state.syncingTotal
    val text = if (total != null) {
        stringResource(
            if (sites) R.string.places_syncing_sites else R.string.places_syncing_centres,
            state.syncingDone,
            total,
        )
    } else {
        stringResource(if (sites) R.string.places_syncing_sites_starting else R.string.places_syncing_centres_starting)
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KitSpinner(
                color = muted,
                contentDescription = text,
                size = KitSpinnerSize.Row,
            )
            Text(text, style = DiveHubText.meta, color = muted)
        }
        ProgressBar(
            done = if (total != null) state.syncingDone else 0,
            total = total ?: 0,
            announcedDone = state.syncingDone,
            announcedText = text,
        )
    }
}

@Composable
private fun PlacesLoadingTile(segment: PlacesSegment) {
    val icon = if (segment == PlacesSegment.Sites) R.drawable.ic_map_pin else R.drawable.ic_store
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    SettingsTile {
        repeat(6) { index ->
            ListRowFrame(showTopDivider = index > 0) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DiveHubIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = muted,
                        modifier = Modifier.size(PlacesSkeletonLead),
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                    ) {
                        SkeletonBar(Modifier.fillMaxWidth(0.62f))
                        SkeletonBar(Modifier.fillMaxWidth(0.38f), height = PlacesSkeletonSecondLine)
                        SkeletonBar(Modifier.fillMaxWidth(0.28f), height = PlacesSkeletonSecondLine)
                    }
                }
            }
        }
    }
}
