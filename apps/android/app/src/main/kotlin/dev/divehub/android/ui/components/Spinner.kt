package dev.divehub.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val KitSpinnerSize = 18.dp

/** The spinner's turn, or 0° with the system's animations off. */
@Composable
internal fun rememberKitSpinnerRotation(): Float {
    if (rememberReducedMotion()) return 0f
    val transition = rememberInfiniteTransition(label = "kitSpinner")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "kitSpinnerRotation",
    ).value
}

/**
 * The kit's 18 dp busy indicator: a 270° arc in [color] rotating at 900 ms per turn, so it reads against every fill
 * even in a still capture (Material's indeterminate ring starts as a near-zero sweep). With reduced motion the arc
 * stands still. [contentDescription] names the busy state for TalkBack and the node carries an indeterminate progress
 * range.
 */
@Composable
internal fun KitSpinner(color: Color, contentDescription: String) {
    val rotation = rememberKitSpinnerRotation()
    Canvas(
        Modifier
            .size(KitSpinnerSize)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val stroke = 2.5.dp.toPx()
        val inset = stroke / 2f
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
