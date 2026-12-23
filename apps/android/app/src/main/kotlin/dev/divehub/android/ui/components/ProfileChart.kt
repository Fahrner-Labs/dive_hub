package dev.divehub.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Formats
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.api.models.RecordingSamplesViewSeriesItem
import dev.divehub.shared.dive.ProfileSummary
import dev.divehub.shared.dive.SurfaceBand
import dev.divehub.shared.dive.nearest
import dev.divehub.shared.dive.nearestIndex
import dev.divehub.shared.dive.perMinute
import dev.divehub.shared.dive.timeAtFraction
import dev.divehub.shared.logbook.AscentBand
import dev.divehub.shared.tools.depthIn
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The reference line's tone: muted for the average, warning near a limit, danger over it (F1). */
enum class ProfileReferenceLevel { Muted, Warning, Danger }

/** A dashed reference line on the depth profile: the limit when known, else the average. */
data class ProfileReference(
    val depthM: Double,
    val label: String,
    val level: ProfileReferenceLevel = ProfileReferenceLevel.Muted,
)

/** One tank pressure series with the name the screen gives it ("EAN32, 12 L", "Tank 2"). */
data class ProfileTank(val label: String, val series: RecordingSamplesViewSeriesItem)

/** The plot height of the depth profile; the pending profile slot reserves the same height (FAH-857). */
internal val ProfileChartHeight = 190.dp
private val AxisLeft = 34.dp
private val AxisRight = 8.dp
private val AxisTop = 10.dp
private val AxisBottom = 26.dp
private val GridStroke = 1.dp
private val ChartStroke = 2.25.dp
private val ReferenceStroke = 1.5.dp
private val RefDashOn = 5.dp
private val RefDashOff = 4.dp
private val LabelHaloPadX = 3.dp
private val LabelHaloPadY = 1.dp
private val MarkerStroke = 1.dp
private val MarkerOutline = 2.dp
private val ScrubDot = 5.dp
private val TickGap = 6.dp
private val AscentWidth1 = 3.dp
private val AscentWidth2 = 4.dp
private val AscentWidth3 = 5.dp
private const val FillAlpha = 0.14f
private const val SurfaceBandAlpha = 0.14f
private const val AxisScaleCap = 1.6f
private const val MaxAxisIntervals = 5.5f

private val DepthSteps = listOf(1f, 2f, 5f, 10f, 20f, 25f, 50f, 100f, 200f, 250f, 500f)
private val TimeSteps = listOf(1f, 2f, 5f, 10f, 15f, 20f, 30f, 60f, 120f, 180f, 300f, 600f)

private val ReadoutLabelStyle = DiveHubText.meta.copy(fontSize = 11.sp, lineHeight = 13.sp)
private val ReadoutValueStyle = DiveHubText.figureStrong.copy(
    fontSize = 22.sp,
    lineHeight = 24.sp,
    fontWeight = FontWeight.SemiBold,
)

private data class ReadoutItem(val label: String, val value: String)

/**
 * The signature depth profile (components.md row 15) in its [Tile]: a single data tone with a flat low-opacity fill,
 * depth and time axes, a dashed reference line (limit or average), a crosshair readout in the big-number figure role,
 * the text summary and the "profile as a table" alternative. Surface breaks are a shaded band in the plot and a row
 * below the summary; fast ascent bands are drawn warm (the three ascent tokens, never danger red) and thicker.
 *
 * The plot is scrubbable by tap or horizontal drag; the selected sample owns the readout and is announced politely.
 * TalkBack moves the scrub with the adjustable action and reads the chart's text summary.
 */
@Composable
fun ProfileChart(
    title: String,
    depth: RecordingSamplesViewSeriesItem,
    summary: ProfileSummary,
    summaryText: String,
    locale: Locale,
    imperial: Boolean,
    modifier: Modifier = Modifier,
    temperature: RecordingSamplesViewSeriesItem? = null,
    tanks: List<ProfileTank> = emptyList(),
    bands: List<SurfaceBand> = emptyList(),
    ascentBands: List<AscentBand> = emptyList(),
    reference: ProfileReference? = null,
    surfaceBreaks: List<Double> = emptyList(),
) {
    val context = LocalContext.current
    var scrubFraction by remember(depth) { mutableStateOf<Float?>(null) }
    val spanMs = depth.offsetsMs.lastOrNull() ?: 0
    val scrubIndex = scrubFraction?.let { nearestIndex(depth, timeAtFraction(it.toDouble(), spanMs)) }
    val scrubOffsetMs = scrubIndex?.let { depth.offsetsMs[it] }
    val deepestMs = (summary.maxDepthAtSeconds * 1000).toInt()
    val description = listOfNotNull(summaryText, reference?.label).joinToString(" ")
    Tile(modifier) {
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            style = TileTitleStyle,
        )
        ProfilePlot(
            depth = depth,
            bands = bands,
            ascentBands = ascentBands,
            reference = reference,
            markerMs = scrubOffsetMs ?: deepestMs,
            scrubbed = scrubOffsetMs != null,
            description = description,
            locale = locale,
            imperial = imperial,
            onScrub = { scrubFraction = it },
        )
        if (scrubOffsetMs == null) {
            Readout(
                items = listOf(
                    ReadoutItem(
                        stringResource(R.string.dive_profile_deepest),
                        Formats.depth(context, summary.maxDepthM, locale, imperial),
                    ),
                    ReadoutItem(
                        stringResource(R.string.dive_profile_after),
                        Formats.duration(context, summary.maxDepthAtSeconds),
                    ),
                ),
                announce = false,
            )
        } else {
            ScrubReadout(depth, temperature, tanks, scrubOffsetMs, locale, imperial)
        }
        Text(
            summaryText,
            style = DiveHubText.meta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        surfaceBreaks.forEach { seconds ->
            Text(
                context.getString(R.string.dive_surface_break, Formats.duration(context, seconds)),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProfileTable(depth, temperature, tanks, locale, imperial)
    }
}

/** What the touched moment of the profile reads, announced as a live region for TalkBack (FAH-337). */
@Composable
private fun ScrubReadout(
    depth: RecordingSamplesViewSeriesItem,
    temperature: RecordingSamplesViewSeriesItem?,
    tanks: List<ProfileTank>,
    offsetMs: Int,
    locale: Locale,
    imperial: Boolean,
) {
    val context = LocalContext.current
    val items = buildList {
        add(
            ReadoutItem(
                context.getString(R.string.dive_time),
                Formats.elapsed(offsetMs / 1000.0, locale),
            ),
        )
        add(
            ReadoutItem(
                context.getString(R.string.dive_depth),
                nearest(depth, offsetMs)?.let { Formats.depth(context, it, locale, imperial) } ?: "–",
            ),
        )
        add(
            ReadoutItem(
                context.getString(R.string.dive_temperature),
                nearest(temperature, offsetMs)?.let { Formats.temperature(context, it, locale, imperial) } ?: "–",
            ),
        )
        tanks.forEach { tank ->
            add(
                ReadoutItem(
                    tank.label,
                    nearest(tank.series, offsetMs)?.let { Formats.pressure(context, it, locale, imperial) } ?: "–",
                ),
            )
        }
    }
    Readout(items = items, announce = true)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Readout(items: List<ReadoutItem>, announce: Boolean) {
    FlowRow(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                if (announce) liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        items.forEach { item ->
            Column {
                Text(item.label, style = ReadoutLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.value, style = ReadoutValueStyle)
            }
        }
    }
}

@Composable
private fun ProfilePlot(
    depth: RecordingSamplesViewSeriesItem,
    bands: List<SurfaceBand>,
    ascentBands: List<AscentBand>,
    reference: ProfileReference?,
    markerMs: Int,
    scrubbed: Boolean,
    description: String,
    locale: Locale,
    imperial: Boolean,
    onScrub: (Float) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val axisScale = density.fontScale.coerceIn(1f, AxisScaleCap) / density.fontScale
    val axisText = MaterialTheme.colorScheme.onSurfaceVariant
    val axisStyle = remember(axisScale, axisText) {
        DiveHubText.meta.copy(fontSize = (11f * axisScale).sp, lineHeight = (14f * axisScale).sp, color = axisText)
    }
    val data = DiveHubColors.data
    val grid = DiveHubColors.border
    val surfaceBand = axisText.copy(alpha = SurfaceBandAlpha)
    val card = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val warn = DiveHubColors.warn
    val danger = DiveHubColors.danger
    val ascent1 = DiveHubColors.ascent1
    val ascent2 = DiveHubColors.ascent2
    val ascent3 = DiveHubColors.ascent3

    val span = (depth.offsetsMs.lastOrNull() ?: 0).toFloat().takeIf { it > 0f } ?: 1f
    val deepestDisplay = depthIn(depth.values.maxOrNull() ?: 0.0, imperial).toFloat().takeIf { it > 0f } ?: 1f
    val referenceDisplay = reference?.let { depthIn(it.depthM, imperial).toFloat() } ?: 0f
    val depthAxisMax = maxOf(deepestDisplay, referenceDisplay) * 1.12f
    val depthStep = niceStep(depthAxisMax, DepthSteps)
    val durationMinutes = (span / 60_000f).takeIf { it > 0f } ?: 1f
    val timeStep = niceStep(durationMinutes, TimeSteps)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(ProfileChartHeight)
            .testTag("dive_profile_chart")
            .pointerInput(depth) {
                detectTapGestures { offset ->
                    onScrub(plotFraction(offset.x, size.width.toFloat(), AxisLeft.toPx(), AxisRight.toPx()))
                }
            }
            .pointerInput(depth) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun at(x: Float) {
                        onScrub(plotFraction(x, size.width.toFloat(), AxisLeft.toPx(), AxisRight.toPx()))
                    }
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        at(change.position.x)
                        change.consume()
                    } ?: return@awaitEachGesture
                    at(drag.position.x)
                    horizontalDrag(drag.id) { change ->
                        at(change.position.x)
                        change.consume()
                    }
                }
            }
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo((markerMs / span).coerceIn(0f, 1f), 0f..1f)
                setProgress { fraction ->
                    onScrub(fraction.coerceIn(0f, 1f))
                    true
                }
            },
    ) {
        val left = AxisLeft.toPx()
        val right = size.width - AxisRight.toPx()
        val top = AxisTop.toPx()
        val bottom = size.height - AxisBottom.toPx()
        val plotWidth = (right - left).coerceAtLeast(1f)
        val plotHeight = (bottom - top).coerceAtLeast(1f)
        fun xOf(milliseconds: Int): Float = left + (milliseconds / span).coerceIn(0f, 1f) * plotWidth
        fun yOf(displayDepth: Float): Float = top + (displayDepth / depthAxisMax).coerceIn(0f, 1f) * plotHeight

        axisTicks(depthAxisMax, depthStep).forEach { value ->
            val y = yOf(value)
            drawLine(grid, Offset(left, y), Offset(right, y), strokeWidth = GridStroke.toPx())
            val layout = measurer.measure(formatTick(value, locale), axisStyle)
            val x = (left - TickGap.toPx() - layout.size.width).coerceAtLeast(0f)
            val textTop = (y - layout.size.height / 2f).coerceIn(0f, (size.height - layout.size.height).coerceAtLeast(0f))
            drawText(layout, topLeft = Offset(x, textTop))
        }
        axisTicks(durationMinutes, timeStep).forEach { value ->
            val x = left + (value / durationMinutes).coerceIn(0f, 1f) * plotWidth
            val layout = measurer.measure(formatTick(value, locale), axisStyle)
            val textLeft = (x - layout.size.width / 2f).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
            val textTop = bottom + ((AxisBottom.toPx() - layout.size.height).coerceAtLeast(0f) / 2f)
            drawText(layout, topLeft = Offset(textLeft, textTop))
        }
        bands.forEach { band ->
            val from = left + band.fromFraction.toFloat().coerceIn(0f, 1f) * plotWidth
            val to = left + band.toFraction.toFloat().coerceIn(0f, 1f) * plotWidth
            drawRect(surfaceBand, topLeft = Offset(from, top), size = Size((to - from).coerceAtLeast(0f), plotHeight))
        }
        val points = depth.offsetsMs.mapIndexed { index, offset ->
            Offset(
                xOf(offset),
                yOf(depthIn(depth.values.getOrNull(index) ?: 0.0, imperial).toFloat()),
            )
        }
        if (points.size < 2) return@Canvas
        val filled = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, top)
            lineTo(points.first().x, top)
            close()
        }
        drawPath(filled, data.copy(alpha = FillAlpha))
        val outline = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(outline, data, style = Stroke(width = ChartStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        ascentBands.forEach { band ->
            val fromMs = (band.fromSeconds * 1000).toInt()
            val toMs = (band.toSeconds * 1000).toInt()
            val bandPoints = depth.offsetsMs.mapIndexedNotNull { index, offset ->
                if (offset < fromMs || offset > toMs) {
                    null
                } else {
                    Offset(xOf(offset), yOf(depthIn(depth.values.getOrNull(index) ?: 0.0, imperial).toFloat()))
                }
            }
            if (bandPoints.size >= 2) {
                val path = Path().apply {
                    moveTo(bandPoints.first().x, bandPoints.first().y)
                    bandPoints.drop(1).forEach { lineTo(it.x, it.y) }
                }
                val color = when (band.band) {
                    3 -> ascent3
                    2 -> ascent2
                    else -> ascent1
                }
                val width = when (band.band) {
                    3 -> AscentWidth3
                    2 -> AscentWidth2
                    else -> AscentWidth1
                }
                drawPath(path, color, style = Stroke(width = width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        reference?.let { line ->
            val y = yOf(depthIn(line.depthM, imperial).toFloat())
            val color = when (line.level) {
                ProfileReferenceLevel.Muted -> axisText
                ProfileReferenceLevel.Warning -> warn
                ProfileReferenceLevel.Danger -> danger
            }
            drawLine(
                color = color,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = ReferenceStroke.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(RefDashOn.toPx(), RefDashOff.toPx())),
            )
            val layout = measurer.measure(line.label, axisStyle.copy(color = color))
            val x = (right - layout.size.width).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
            val textTop = (y - layout.size.height - 2.dp.toPx()).coerceAtLeast(0f)
            val haloLeft = (x - LabelHaloPadX.toPx()).coerceAtLeast(0f)
            val haloTop = (textTop - LabelHaloPadY.toPx()).coerceAtLeast(0f)
            val haloRight = (x + layout.size.width + LabelHaloPadX.toPx()).coerceAtMost(size.width)
            val haloBottom = (textTop + layout.size.height + LabelHaloPadY.toPx()).coerceAtMost(size.height)
            drawRect(card, Offset(haloLeft, haloTop), Size(haloRight - haloLeft, haloBottom - haloTop))
            drawText(layout, topLeft = Offset(x, textTop))
        }
        val markerX = xOf(markerMs)
        val markerColor = if (scrubbed) ink else data
        drawLine(markerColor, Offset(markerX, top), Offset(markerX, bottom), strokeWidth = MarkerStroke.toPx())
        nearestIndex(depth, markerMs)?.let { index ->
            val y = yOf(depthIn(depth.values.getOrNull(index) ?: 0.0, imperial).toFloat())
            drawCircle(color = card, radius = ScrubDot.toPx(), center = Offset(markerX, y))
            drawCircle(
                color = markerColor,
                radius = ScrubDot.toPx(),
                center = Offset(markerX, y),
                style = Stroke(width = MarkerOutline.toPx()),
            )
        }
    }
}

@Composable
private fun ProfileTable(
    depth: RecordingSamplesViewSeriesItem,
    temperature: RecordingSamplesViewSeriesItem?,
    tanks: List<ProfileTank>,
    locale: Locale,
    imperial: Boolean,
) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    if (open) {
        val rows = perMinute(depth, temperature)
        Column(Modifier.fillMaxWidth().testTag("dive_profile_table")) {
            if (LocalDensity.current.fontScale >= LargeTextFontScale) {
                val temperatureLabel = stringResource(R.string.dive_temperature)
                rows.forEach { row ->
                    FactRow(
                        label = Formats.duration(context, row.minute * 60.0),
                        value = Formats.depth(context, row.depthM, locale, imperial),
                        notes = buildList {
                            add(
                                temperatureLabel + ": " +
                                    (row.temperatureC?.let { Formats.temperature(context, it, locale, imperial) } ?: "–"),
                            )
                            tanks.forEach { tank ->
                                val pressure = nearest(tank.series, row.minute * 60_000)
                                    ?.let { Formats.pressure(context, it, locale, imperial) } ?: "–"
                                add("${tank.label}: $pressure")
                            }
                        },
                        valueStyle = DiveHubText.figure,
                    )
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.s2, bottom = Spacing.s1),
                ) {
                    TableHead(stringResource(R.string.dive_time), Modifier.weight(1f), TextAlign.Start)
                    TableHead(stringResource(R.string.dive_depth), Modifier.weight(1f), TextAlign.End)
                    TableHead(stringResource(R.string.dive_temperature), Modifier.weight(1f), TextAlign.End)
                    tanks.forEach { tank -> TableHead(tank.label, Modifier.weight(1f), TextAlign.End) }
                }
                HorizontalDivider(color = DiveHubColors.border)
                rows.forEach { row ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.s1),
                    ) {
                        TableCell(Formats.duration(context, row.minute * 60.0), Modifier.weight(1f), TextAlign.Start)
                        TableCell(Formats.depth(context, row.depthM, locale, imperial), Modifier.weight(1f), TextAlign.End)
                        TableCell(
                            row.temperatureC?.let { Formats.temperature(context, it, locale, imperial) } ?: "–",
                            Modifier.weight(1f),
                            TextAlign.End,
                        )
                        tanks.forEach { tank ->
                            TableCell(
                                nearest(tank.series, row.minute * 60_000)
                                    ?.let { Formats.pressure(context, it, locale, imperial) } ?: "–",
                                Modifier.weight(1f),
                                TextAlign.End,
                            )
                        }
                    }
                }
            }
        }
    }
    Button(
        stringResource(R.string.dive_profile_table),
        onClick = { open = !open },
        variant = ButtonVariant.Quiet,
        small = true,
        expanded = open,
    )
}

@Composable
private fun TableHead(text: String, modifier: Modifier, align: TextAlign) {
    Text(
        text,
        modifier = modifier,
        style = DiveHubText.metaStrong,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
    )
}

@Composable
private fun TableCell(text: String, modifier: Modifier, align: TextAlign) {
    Text(text, modifier = modifier, style = DiveHubText.figure, textAlign = align)
}

private fun plotFraction(x: Float, width: Float, leftInset: Float, rightInset: Float): Float {
    val left = leftInset
    val plotWidth = (width - rightInset - left).coerceAtLeast(1f)
    return ((x - left) / plotWidth).coerceIn(0f, 1f)
}

private fun niceStep(span: Float, steps: List<Float>): Float {
    val target = span / MaxAxisIntervals
    return steps.firstOrNull { it >= target } ?: steps.last()
}

private fun axisTicks(axisMax: Float, step: Float): List<Float> = buildList {
    var index = 0
    while (index * step <= axisMax + 0.001f) {
        add(index * step)
        index += 1
    }
}

private fun formatTick(value: Float, locale: Locale): String =
    if (abs(value - value.roundToInt()) < 0.001f) {
        Formats.number(locale, value.roundToInt())
    } else {
        Formats.decimal(locale, value.toDouble(), 1)
    }
