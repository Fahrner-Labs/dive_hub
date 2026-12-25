package dev.divehub.android.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTopBar
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel
import dev.divehub.android.ui.components.Skeleton
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.Tile
import dev.divehub.api.models.ApiDiversIdLoadingsGet200Response
import java.time.Instant
import java.util.Locale

/** The sources the client contract asks a client to link beside the numbers (ADR 0071). */
private data class LoadingSource(val title: Int, val url: String)

private val LOADING_SOURCES = listOf(
    LoadingSource(
        R.string.tools_loadings_source_rules,
        "https://github.com/Fahrner-Labs/dive_hub/blob/main/docs/decisions/0071-current-loadings-estimate.md",
    ),
    LoadingSource(
        R.string.tools_loadings_source_cns,
        "https://shearwater.com/blogs/community/shearwater-and-the-cns-oxygen-clock",
    ),
    LoadingSource(
        R.string.tools_loadings_source_otu,
        "https://www8.garmin.com/manuals/webhelp/GUID-D6BA1847-E20D-4241-B08C-DF0D8B052B28/EN-US/GUID-8179D8C5-35C9-450E-9E61-49180CD82701.html",
    ),
)

private val LoadingsGutter = 14.dp
private val LoadingsTopInset = 4.dp
private val LoadingsBottomInset = 24.dp
private val LoadingsGroupGap = 10.dp
private val LoadingsNoteGap = 6.dp
private val LoadingsLinkGap = 6.dp
private val LoadingsLinkIcon = 16.dp
private val LoadingsInfoIcon = 16.dp
private val LoadingsLinkHeight = 48.dp

private val LoadingsValueStyle: TextStyle = DiveHubText.body.copy(
    fontSize = 18.sp,
    lineHeight = 25.sp,
    fontWeight = FontWeight.Medium,
)
private val EmptyTitleStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 17.sp, lineHeight = 22.sp)
private val EmptyBodyStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 21.sp)
private val LinkStyle: TextStyle = DiveHubText.label.copy(fontSize = 14.sp, lineHeight = 18.sp)

@Composable
fun LoadingsRoute(viewModel: LoadingsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.start() }
    LoadingsScreen(state = state, onBack = onBack, onReload = viewModel::reload)
}

/**
 * What the Diver's synced dives leave in them now (A-19, F5; FAH-276, ADR 0071): residual N₂, CNS and OTU with DAN's
 * no-fly time beside them. A missing estimate stays missing, a returned zero stays a real zero, and every result says
 * how old the synced dives are — with the profiles-syncing marker while they arrive.
 */
@Composable
fun LoadingsScreen(
    state: LoadingsUiState,
    onBack: () -> Unit,
    onReload: () -> Unit,
) {
    Scaffold(
        topBar = {
            DiveHubTopBar(
                title = stringResource(R.string.tools_loadings_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = LoadingsGutter,
                    end = LoadingsGutter,
                    top = LoadingsTopInset,
                    bottom = LoadingsBottomInset,
                ),
            verticalArrangement = Arrangement.spacedBy(ToolsSectionGap),
        ) {
            Notice(stringResource(R.string.tools_notice), NoticeLevel.Info)
            Skeleton(
                loading = state.loading,
                modifier = Modifier.fillMaxWidth(),
                skeleton = { LoadingsSkeletonTile() },
                content = { LoadingsContent(state, onReload) },
            )
        }
    }
}

@Composable
private fun LoadingsContent(state: LoadingsUiState, onReload: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ToolsSectionGap)) {
        when {
            state.storeError != null -> StoreErrorBlock(onRetry = onReload)
            !state.personalized || state.storeEmpty -> Notice(
                text = stringResource(R.string.tools_loadings_empty),
                level = NoticeLevel.Info,
                title = stringResource(R.string.tools_no_store_title),
            )
            state.answer == null -> NothingTile()
            else -> {
                StalenessLabel(state.syncedAt, state.profilesComplete, R.string.tools_not_fully_synced)
                LoadingsAnswer(state.answer)
            }
        }
    }
}

@Composable
private fun LoadingsSkeletonTile() {
    Tile {
        repeat(5) { index ->
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val rowWidth = maxWidth
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SkeletonBar(Modifier.width(rowWidth * ((46 - index * 4) / 100f)))
                    SkeletonBar(Modifier.width(rowWidth * ((24 + index * 3) / 100f)))
                }
            }
        }
    }
}

@Composable
private fun NothingTile() {
    Tile {
        Text(
            stringResource(R.string.tools_loadings_nothing_title),
            modifier = Modifier.semantics { heading() },
            style = EmptyTitleStyle,
        )
        Text(
            stringResource(R.string.tools_loadings_nothing_body),
            style = EmptyBodyStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LoadingsAnswer(answer: ApiDiversIdLoadingsGet200Response) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = stringResource(R.string.tools_date_pattern)
    val n2 = answer.n2
    val cns = answer.cns
    val otu = answer.otu
    val noFly = answer.noFly

    Tile {
        TileHeading(stringResource(R.string.tools_loadings_numbers))
        LoadingSection(stringResource(R.string.tools_loadings_n2)) {
            if (n2 != null) {
                Text(
                    stringResource(
                        R.string.tools_loadings_n2_value,
                        percent(locale, n2.worstCompartmentPercent),
                        Formats.decimal(locale, n2.gfHigh, 0),
                    ),
                    style = LoadingsValueStyle,
                )
                LeadText(stringResource(R.string.tools_loadings_n2_downsampled))
            } else {
                QuietInfoLine(stringResource(R.string.tools_loadings_n2_missing))
            }
        }
        LoadingSection(stringResource(R.string.tools_loadings_cns)) {
            if (cns != null) {
                Text(
                    stringResource(
                        R.string.tools_loadings_cns_value,
                        percent(locale, cns.percentNow),
                        percent(locale, cns.percentAtLastDiveEnd),
                    ),
                    style = LoadingsValueStyle,
                )
                LeadText(stringResource(R.string.tools_loadings_cns_note, cns.halfLifeMinutes))
            } else {
                QuietInfoLine(stringResource(R.string.tools_loadings_cns_missing))
            }
        }
        LoadingSection(stringResource(R.string.tools_loadings_otu)) {
            if (otu != null) {
                Text(
                    Formats.decimal(locale, otu.last24Hours, 1),
                    style = LoadingsValueStyle,
                )
            } else {
                QuietInfoLine(stringResource(R.string.tools_loadings_otu_missing))
            }
        }
    }

    Tile {
        TileHeading(stringResource(R.string.tools_loadings_no_fly))
        if (noFly == null) {
            QuietInfoLine(stringResource(R.string.tools_loadings_no_fly_missing))
        } else {
            val until = dateTime(noFly.until, locale, pattern)
            if (noFlyHasPassed(noFly.until, answer.computedAt)) {
                QuietInfoLine(stringResource(R.string.tools_loadings_no_fly_past, until))
            } else {
                Notice(
                    text = stringResource(
                        when (noFly.reason) {
                            "several" -> R.string.tools_loadings_no_fly_several
                            "decompression" -> R.string.tools_loadings_no_fly_decompression
                            else -> R.string.tools_loadings_no_fly_single
                        },
                        until,
                        noFly.hours,
                    ),
                    level = NoticeLevel.Warning,
                )
            }
            ExternalLink(noFly.source.title, noFly.source.url)
        }
    }

    Tile {
        TileHeading(stringResource(R.string.tools_loadings_basis_title))
        Column(verticalArrangement = Arrangement.spacedBy(LoadingsNoteGap)) {
            val basis = answer.basis
            val last = basis.lastDiveEndedAt?.let { dateTime(it, locale, pattern) }
            LeadText(
                when {
                    last == null -> stringResource(R.string.tools_loadings_basis_no_dive)
                    basis.divesUsed == 0 -> stringResource(R.string.tools_loadings_basis_none, basis.windowHours, last)
                    else -> context.resources.getQuantityString(
                        R.plurals.tools_loadings_basis,
                        basis.divesUsed,
                        basis.divesUsed,
                        basis.windowHours,
                        last,
                    )
                },
            )
            if (basis.divesSkippedNoProfile > 0) {
                LeadText(
                    context.resources.getQuantityString(
                        R.plurals.tools_loadings_skipped,
                        basis.divesSkippedNoProfile,
                        basis.divesSkippedNoProfile,
                    ),
                )
            }
            LeadText(stringResource(R.string.tools_loadings_note))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(LoadingsGroupGap)) {
        Text(
            stringResource(R.string.tools_loadings_sources),
            style = LeadStyle,
        )
        LOADING_SOURCES.forEach { source ->
            ExternalLink(stringResource(source.title), source.url)
        }
    }
}

@Composable
private fun LoadingSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LoadingsGroupGap)) {
        SubHeading(label)
        content()
    }
}

@Composable
private fun QuietInfoLine(text: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(LoadingsInfoIcon),
        )
        Text(
            text,
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExternalLink(title: String, url: String) {
    val uriHandler = LocalUriHandler.current
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = LoadingsLinkHeight)
            .clickable { uriHandler.openUri(url) }
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(LoadingsLinkGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f, fill = false),
            color = accent,
            style = LinkStyle,
            textDecoration = TextDecoration.Underline,
        )
        DiveHubIcon(
            icon = R.drawable.ic_external_link,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(LoadingsLinkIcon),
        )
    }
}

private fun noFlyHasPassed(until: String, computedAt: String): Boolean = try {
    !Instant.parse(until).isAfter(Instant.parse(computedAt))
} catch (_: Exception) {
    false
}

private fun percent(locale: Locale, value: Double): String =
    "${Formats.decimal(locale, value, 1)} %"
