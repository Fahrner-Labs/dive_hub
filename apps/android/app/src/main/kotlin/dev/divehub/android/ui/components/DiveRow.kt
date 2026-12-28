package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.api.models.DiveListViewDivesItem
import dev.divehub.api.models.DiveListViewDivesItemParticipantsItem
import dev.divehub.shared.logbook.SAME_DAY_SECONDS
import dev.divehub.shared.logbook.initials
import dev.divehub.shared.logbook.mixName
import java.util.Locale

private val DiveTitle = DiveHubText.bodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp)
private val DiveDepth = DiveHubText.bodyStrong.copy(fontSize = 17.sp, lineHeight = 20.sp)

/** The dive-number column from the F1 frame: 2ch at 12 sp, growing with the font scale. */
private val NumberColumn = 16.dp
private val SkeletonNumberBar = 12.dp
private val SkeletonSketchBar = 10.dp
private val SkeletonFigureWidth = 44.dp
private val NumberStyle: TextStyle = DiveHubText.meta.copy(lineHeight = 19.sp)

/**
 * The logbook's dive row (components.md row 12, [ListRow]): a title in 15 sp medium with its facts under it in muted
 * 12 sp meta, an optional number column, and the depth (17 sp medium with a small unit) and duration end-aligned on the
 * right. The whole row is one target and keeps [Spacing.s3] above and below; rows after the first inside a [Tile]
 * pass `showTopDivider = true` for the 1 px hairline.
 *
 * Under the title line the second line holds the depth sketch ([footer]) and the participant stack ([avatars]), with
 * the sketch taking the remaining width and the participants at the end. At large text (150 % and above) the figures
 * move under the facts, so the title never breaks inside a word. Month headings sit above the rows, not inside one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiveRow(
    title: String,
    depth: String,
    duration: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    facts: List<String> = emptyList(),
    badge: (@Composable () -> Unit)? = null,
    avatars: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    depthUnit: String? = null,
    showTopDivider: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onClick: () -> Unit,
) {
    val stacked = LocalDensity.current.fontScale >= LargeTextFontScale
    ListRowFrame(
        modifier = modifier,
        onClick = onClick,
        showTopDivider = showTopDivider,
        interactionSource = interactionSource,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.Top,
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                RowFacts(title, facts, badge)
                if (stacked) Figures(depth, depthUnit, duration, stacked = true, modifier = Modifier.padding(top = Spacing.s1))
                SecondLine(avatars, footer)
            }
            if (!stacked) Figures(depth, depthUnit, duration)
        }
    }
}

/**
 * The skeleton of a [DiveRow] with a facts line and a profile sketch (FAH-995): the same frame, columns and text lines
 * as the loaded row, each bar as tall as its line, and the sketch's slot at the sketch's height, so the rows take the
 * same space and nothing shifts when the dives arrive. Matches a row without participants; with them the loaded
 * second line is taller. Decoration only.
 */
@Composable
fun SkeletonDiveRow(index: Int) {
    val stacked = LocalDensity.current.fontScale >= LargeTextFontScale
    val numberWidth = NumberColumn * LocalDensity.current.fontScale
    val titleFraction = when (index % 3) {
        0 -> 0.55f
        1 -> 0.45f
        else -> 0.60f
    }
    val factsFraction = when (index % 3) {
        0 -> 0.70f
        1 -> 0.80f
        else -> 0.65f
    }
    ListRowFrame(showTopDivider = index > 0) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.Top,
        ) {
            SkeletonTextLine(NumberStyle, 1f, Modifier.width(numberWidth), barHeight = SkeletonNumberBar)
            Column(Modifier.weight(1f)) {
                SkeletonTextLine(DiveTitle, titleFraction)
                Spacer(Modifier.height(Spacing.s1))
                SkeletonTextLine(DiveHubText.meta, factsFraction)
                if (stacked) {
                    Spacer(Modifier.height(Spacing.s1))
                    SkeletonTextLine(DiveDepth, 0.5f)
                }
                Spacer(Modifier.height(Spacing.s1))
                Box(Modifier.fillMaxWidth().height(SketchHeight), contentAlignment = Alignment.CenterStart) {
                    SkeletonBar(Modifier.fillMaxWidth(0.5f), height = SkeletonSketchBar)
                }
            }
            if (!stacked) {
                Column(Modifier.width(SkeletonFigureWidth)) {
                    SkeletonTextLine(DiveDepth, 1f)
                    SkeletonTextLine(DiveHubText.meta, 0.7f)
                }
            }
        }
    }
}

@Composable
private fun RowFacts(title: String, facts: List<String>, badge: (@Composable () -> Unit)?) {
    Column {
        Text(title, style = DiveTitle)
        if (facts.isNotEmpty() || badge != null) {
            Spacer(Modifier.height(Spacing.s1))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (facts.isNotEmpty()) {
                    Text(
                        facts.joinToString(" · "),
                        modifier = Modifier.clearAndSetSemantics {
                            contentDescription = facts.joinToString(", ")
                        },
                        style = DiveHubText.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                badge?.invoke()
            }
        }
    }
}

@Composable
private fun SecondLine(avatars: (@Composable () -> Unit)?, footer: (@Composable () -> Unit)?) {
    if (avatars == null && footer == null) return
    Spacer(Modifier.height(Spacing.s1))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        footer?.let { Box(Modifier.weight(1f)) { it() } }
        avatars?.invoke()
    }
}

@Composable
private fun Figures(
    depth: String,
    depthUnit: String?,
    duration: String,
    stacked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (stacked) {
        // Flow, so a duration that no longer fits moves to the next line whole instead of breaking inside "min". The
        // separator trails the depth, so a wrapped duration never starts a line with a middot that reads as a bullet.
        val depthText = if (depthUnit != null) "$depth $depthUnit" else depth
        FlowRow(
            modifier.clearAndSetSemantics { contentDescription = "$depthText, $duration" },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Text(
                depthValue(depth, depthUnit, suffix = "\u00A0·"),
                style = DiveDepth,
            )
            Text(
                duration.replace(' ', '\u00A0'),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.End) {
            Text(
                depthValue(depth, depthUnit),
                style = DiveDepth,
                textAlign = TextAlign.End,
            )
            Text(
                duration,
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun depthValue(depth: String, unit: String?, suffix: String = ""): AnnotatedString {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    return buildAnnotatedString {
        append(depth)
        if (unit != null) {
            withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = muted)) {
                append(" ")
                append(unit)
            }
        }
        append(suffix)
    }
}

@Composable
fun DiveListRow(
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
    val day = KitText.diveDay(context, dive.startsAt, dive.utcOffsetSeconds, dive.utcOffsetSource, locale)
    val noSite = stringResource(R.string.logbook_no_site)
    val air = stringResource(R.string.dive_air)
    val noRecording = stringResource(R.string.logbook_no_recording)
    val profileSyncing = stringResource(R.string.logbook_profile_pending)
    val fromProvider = dive.fromProvider?.let { stringResource(R.string.logbook_from_provider, providerName(it)) }
    val surfaceInterval = dive.surfaceIntervalSeconds?.takeIf { it < SAME_DAY_SECONDS }?.let {
        stringResource(R.string.logbook_surface_interval, Formats.duration(context, it))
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
    val depth = dive.maxDepthM?.let { KitText.depthFigure(context, it, locale, imperial) }
    DiveRow(
        title = dive.site?.name ?: day,
        depth = depth?.first ?: "–",
        depthUnit = depth?.second?.takeIf { it.isNotEmpty() },
        duration = Formats.duration(context, dive.durationSeconds),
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
        people.joinToString(", ") { "${it.name} (${Formats.role(context, it.role)})" },
    )
    Box(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        AvatarStack(people.map { initials(it.name) })
    }
}

@Preview(showBackground = true)
@Composable
private fun DiveRowPreview() {
    DiveHubTheme {
        DiveRow(
            title = "Blue Hole",
            depth = "32.4",
            depthUnit = "m",
            duration = "48 min",
            facts = listOf("Dahab", "12 May"),
            onClick = {},
        )
    }
}
