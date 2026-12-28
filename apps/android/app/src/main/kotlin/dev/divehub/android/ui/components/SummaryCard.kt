package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.Spacing
import dev.divehub.api.models.DiveListView
import java.util.Locale

/** One figure on a [SummaryCard]; a null [unit] leaves the value alone. */
data class SummaryFigure(val label: String, val value: String, val unit: String? = null)

/** The limit state carried by a [SummaryCard]: calm within limits, or the one loud warning/danger notice. */
sealed interface SummaryStatus {
    /** The fourth status figure: calm good text in place of a number. */
    data class Within(val label: String, val text: String) : SummaryStatus

    /** Near the user's limit: a loud warning notice under the figures. */
    data class Near(val title: String, val body: String) : SummaryStatus

    /** Over the user's limit: a loud danger notice under the figures. */
    data class Over(val title: String, val body: String) : SummaryStatus
}

private val FigureLabelGap = 6.dp
private val SummaryValueStyle: TextStyle = DiveHubText.hero.copy(
    fontSize = 30.sp,
    lineHeight = 33.sp,
    letterSpacing = 0.sp,
)
private val SummaryUnitStyle: TextStyle = DiveHubText.meta.copy(fontSize = 13.sp, lineHeight = 16.sp)
private val SummaryNoticeTitle: TextStyle = DiveHubText.bodyStrong.copy(
    fontSize = 17.sp,
    lineHeight = 23.sp,
    fontWeight = FontWeight.SemiBold,
)
private val SummaryNoticeBody: TextStyle = DiveHubText.meta.copy(fontSize = 13.sp, lineHeight = 18.sp)
private val StatusIconSize = 20.dp
private val NoticeIconSize = 26.dp
private val UnitGap = 2.dp
private val NoticeVerticalPadding = 10.dp
private val NoticeBodyGap = 2.dp
private val LoadingValueWidth = 44.sp
private val LoadingValueHeight = 18.sp

/**
 * The signature four-figure [SummaryCard] (components.md row 6): one [Tile] with the figures in a 2 × 2 grid at phone
 * width, dropping to one column once a 150 dp × font-scale cell no longer fits (F1). Labels are the small-caps role
 * `DiveHubText.labelCaps` (Q5: uppercase, letter-spaced, 12 sp, summary card only); values use the kit's 30 sp figure
 * and a small muted unit.
 *
 * [loading] keeps the labels as real text and puts grey [SkeletonBar]s in the value slots: no placeholder digits and no
 * "all clear". A [SummaryStatus.Within] replaces the fourth slot with the calm status figure (pass the three numeric
 * figures; a fourth is dropped); [SummaryStatus.Near] and [SummaryStatus.Over] span the full card width under the
 * figures with the loud warning/danger fill.
 */
@Composable
fun SummaryCard(
    figures: List<SummaryFigure>,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    status: SummaryStatus? = null,
) {
    val loadingLabel = stringResource(R.string.loading)
    val loadingModifier = if (loading) {
        modifier.semantics { contentDescription = loadingLabel }
    } else {
        modifier
    }
    Tile(loadingModifier) {
        val cells = buildList {
            if (!loading && status is SummaryStatus.Within) {
                figures.take(3).forEach { add(SummaryCell.Figure(it)) }
                add(SummaryCell.Within(status))
            } else {
                figures.forEach { add(SummaryCell.Figure(it)) }
            }
        }
        val notice = status?.takeIf { !loading && it !is SummaryStatus.Within }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val minCell = 150.dp * LocalDensity.current.fontScale
                val columns = if (maxWidth >= minCell * 2) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                    cells.chunked(columns).forEach { rowCells ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                        ) {
                            rowCells.forEach { cell ->
                                Box(Modifier.weight(1f)) { SummaryCellContent(cell, loading) }
                            }
                            if (columns > 1 && rowCells.size < columns) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            when (notice) {
                is SummaryStatus.Near -> SummaryNotice(
                    title = notice.title,
                    body = notice.body,
                    icon = R.drawable.ic_triangle_alert,
                    tone = DiveHubColors.warn,
                    background = DiveHubColors.warnBgLoud,
                    liveRegion = LiveRegionMode.Polite,
                )
                is SummaryStatus.Over -> SummaryNotice(
                    title = notice.title,
                    body = notice.body,
                    icon = R.drawable.ic_octagon_alert,
                    tone = DiveHubColors.danger,
                    background = DiveHubColors.dangerBgLoud,
                    liveRegion = LiveRegionMode.Assertive,
                )
                else -> Unit
            }
        }
    }
}

private sealed interface SummaryCell {
    data class Figure(val figure: SummaryFigure) : SummaryCell
    data class Within(val status: SummaryStatus.Within) : SummaryCell
}

@Composable
private fun SummaryCellContent(cell: SummaryCell, loading: Boolean) {
    when (cell) {
        is SummaryCell.Figure -> Column {
            SummaryLabel(cell.figure.label)
            Spacer(Modifier.height(FigureLabelGap))
            if (loading) {
                val density = LocalDensity.current
                // An invisible value line gives the bar the loaded figure's line height (FAH-995).
                SkeletonTextLine(
                    SummaryValueStyle,
                    1f,
                    Modifier.width(with(density) { LoadingValueWidth.toDp() }),
                    barHeight = with(density) { LoadingValueHeight.toDp() },
                )
            } else {
                Row {
                    Text(
                        cell.figure.value,
                        modifier = Modifier.alignByBaseline(),
                        style = SummaryValueStyle,
                    )
                    cell.figure.unit?.let { unit ->
                        Spacer(Modifier.width(UnitGap))
                        Text(
                            unit,
                            modifier = Modifier.alignByBaseline(),
                            style = SummaryUnitStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        is SummaryCell.Within -> Column {
            SummaryLabel(cell.status.label)
            Spacer(Modifier.height(FigureLabelGap))
            Row(
                Modifier.padding(top = Spacing.s1).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiveHubIcon(
                    R.drawable.ic_circle_check,
                    contentDescription = null,
                    tint = DiveHubColors.good,
                    modifier = Modifier.size(StatusIconSize),
                )
                Text(cell.status.text, style = DiveHubText.label, color = DiveHubColors.good)
            }
        }
    }
}

@Composable
private fun SummaryLabel(label: String) {
    Text(
        label.uppercase(),
        style = DiveHubText.labelCaps,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SummaryNotice(
    title: String,
    body: String,
    @DrawableRes icon: Int,
    tone: Color,
    background: Color,
    liveRegion: LiveRegionMode,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.box))
            .background(background)
            .padding(horizontal = Spacing.s3, vertical = NoticeVerticalPadding)
            .semantics(mergeDescendants = true) { this.liveRegion = liveRegion },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        DiveHubIcon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(NoticeIconSize))
        Column(Modifier.weight(1f)) {
            Text(title, style = SummaryNoticeTitle, color = tone)
            if (body.isNotEmpty()) {
                Spacer(Modifier.height(NoticeBodyGap))
                Text(body, style = SummaryNoticeBody, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun summaryFigures(data: DiveListView?, locale: Locale, imperial: Boolean): List<SummaryFigure> {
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
    val water = KitText.waterFigure(context, totals.durationSeconds, locale)
    val deepest = totals.deepestM?.let { KitText.depthFigure(context, it, locale, imperial) }
        ?: ("–" to null)
    return listOf(
        SummaryFigure(divesLabel, Formats.number(locale, totals.dives)),
        SummaryFigure(waterLabel, water.first, water.second),
        SummaryFigure(deepestLabel, deepest.first, deepest.second),
        SummaryFigure(lastLabel, KitText.lastDive(context, totals.lastDiveAt, locale)),
    )
}

@Preview(showBackground = true)
@Composable
private fun SummaryCardPreview() {
    DiveHubTheme {
        SummaryCard(
            listOf(
                SummaryFigure("Max depth", "32.4", "m"),
                SummaryFigure("Duration", "48", "min"),
                SummaryFigure("Water", "27", "°C"),
                SummaryFigure("Gas used", "110", "bar"),
            ),
        )
    }
}
