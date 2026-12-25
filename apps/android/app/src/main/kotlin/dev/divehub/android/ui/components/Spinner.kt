package dev.divehub.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class KitSpinnerSize(val diameter: Dp, val stroke: Dp) {
    Default(18.dp, 2.5.dp),
    Row(16.dp, 2.dp),
}

/**
 * The kit's busy indicator: a 270° arc in [color] rotating at 900 ms per turn, so it reads against every fill
 * even in a still capture (Material's indeterminate ring starts as a near-zero sweep). [size] picks the 18 dp
 * button spinner or the 16 dp row spinner; [contentDescription] names the busy state for TalkBack and the node
 * carries an indeterminate progress range.
 */
@Composable
internal fun KitSpinner(
    color: Color,
    contentDescription: String,
    size: KitSpinnerSize = KitSpinnerSize.Default,
) {
    val transition = rememberInfiniteTransition(label = "kitSpinner")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "kitSpinnerRotation",
    )
    val strokeWidth = size.stroke
    Canvas(
        Modifier
            .size(size.diameter)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
