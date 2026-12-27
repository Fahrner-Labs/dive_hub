package dev.divehub.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.api.models.DiveProfileView
import dev.divehub.shared.logbook.SKETCH_HEIGHT
import dev.divehub.shared.logbook.SKETCH_WIDTH
import dev.divehub.shared.logbook.SketchCurve
import dev.divehub.shared.logbook.durationMinutes
import dev.divehub.shared.logbook.sketchGeometry
import dev.divehub.shared.logbook.toSketchProfile

/** The sketch's fixed marks from the F1 frame, not spacing steps. */
internal val SketchHeight = 26.dp
private val SketchOutlineWidth = 1.5.dp
private val SketchDashOn = 3.dp
private val SketchDashOff = 3.dp
private val AscentWidth1 = 2.dp
private val AscentWidth2 = 3.5.dp
private val AscentWidth3 = 5.dp
private val SketchFillAlpha = 0.14f

/**
 * The shape of a dive in a logbook row (ADR 0041; F1): one flat low-opacity data-tone fill and a data-tone outline,
 * with fast ascents thicker and warm. Decoration only, so it is hidden from assistive technology; depth and duration
 * are text beside it. The outline spans the row's available width in proportion to the dive's duration, on the one
 * depth scale shared by every row. A row awaiting its profile or without a recording carries a dashed surface line.
 */
@Composable
fun ProfileSketch(profile: DiveProfileView?, hasRecording: Boolean, scaleM: Double, modifier: Modifier = Modifier) {
    val box = Modifier.fillMaxWidth().height(SketchHeight)
    val hasProfile = hasRecording && profile != null
    val line = DiveHubColors.border
    val data = DiveHubColors.data
    val ascent1 = DiveHubColors.ascent1
    val ascent2 = DiveHubColors.ascent2
    val ascent3 = DiveHubColors.ascent3
    Canvas(box.then(modifier).clearAndSetSemantics {}) {
        if (!hasProfile) {
            if (!hasRecording) {
                drawLine(
                    color = line,
                    start = Offset(0f, 1.dp.toPx()),
                    end = Offset(size.width, 1.dp.toPx()),
                    strokeWidth = SketchOutlineWidth.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(SketchDashOn.toPx(), SketchDashOff.toPx())),
                )
            }
            return@Canvas
        }
        val geometry = sketchGeometry(profile.toSketchProfile(), scaleM) ?: return@Canvas
        val minutes = durationMinutes(profile.spanSeconds).toDouble()
        val fraction = ((minutes / 72.0 * 100.0).coerceIn(30.0, 100.0) / 100.0).toFloat()
        val xScale = (size.width * fraction) / SKETCH_WIDTH.toFloat()
        val yScale = size.height / SKETCH_HEIGHT.toFloat()
        val xEnd = geometry.outline.last().x.toFloat() * xScale
        val fill = Path().apply {
            moveTo(geometry.outline.first().x.toFloat() * xScale, geometry.outline.first().y.toFloat() * yScale)
            geometry.outline.drop(1).forEach { lineTo(it.x.toFloat() * xScale, it.y.toFloat() * yScale) }
            lineTo(xEnd, 0f)
            lineTo(0f, 0f)
            close()
        }
        drawPath(fill, data.copy(alpha = SketchFillAlpha))
        val outline = Path().apply {
            moveTo(geometry.outline.first().x.toFloat() * xScale, geometry.outline.first().y.toFloat() * yScale)
            geometry.outline.drop(1).forEach { lineTo(it.x.toFloat() * xScale, it.y.toFloat() * yScale) }
        }
        drawPath(outline, data, style = Stroke(width = SketchOutlineWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        geometry.bands.forEach { band -> drawBand(band, xScale, yScale, ascent1, ascent2, ascent3) }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBand(
    band: SketchCurve,
    scaleX: Float,
    scaleY: Float,
    ascent1: Color,
    ascent2: Color,
    ascent3: Color,
) {
    if (band.points.size < 2) return
    val width = when (band.band) {
        3 -> AscentWidth3
        2 -> AscentWidth2
        else -> AscentWidth1
    }
    val colour = when (band.band) {
        3 -> ascent3
        2 -> ascent2
        else -> ascent1
    }
    val path = Path().apply {
        moveTo(band.points.first().x.toFloat() * scaleX, band.points.first().y.toFloat() * scaleY)
        band.points.drop(1).forEach { lineTo(it.x.toFloat() * scaleX, it.y.toFloat() * scaleY) }
    }
    drawPath(path, colour, style = Stroke(width = width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
