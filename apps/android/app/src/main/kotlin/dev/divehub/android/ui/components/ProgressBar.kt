package dev.divehub.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubColors

private val ProgressBarHeight = 6.dp
private val ProgressBarRadius = 3.dp

/** The pre-count sync bar: a short ink segment that slides across the track (static at the start with reduced motion). */
private const val SyncIndeterminateSegment = 0.18f
private const val SyncIndeterminateMs = 1_200

internal const val ProgressBarTag = "sync_progress"

@Composable
fun ProgressBar(done: Int, total: Int, announcedDone: Int, announcedText: String) {
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    Box(
        Modifier
            .fillMaxWidth()
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(ProgressBarRadius))
            .background(DiveHubColors.border)
            .testTag(ProgressBarTag)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = announcedText
                progressBarRangeInfo = if (total > 0) {
                    ProgressBarRangeInfo(announcedDone.toFloat(), 0f..total.toFloat())
                } else {
                    ProgressBarRangeInfo.Indeterminate
                }
            },
    ) {
        if (total > 0) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(DiveHubColors.ink),
            )
        } else {
            val offset = rememberSyncSegmentOffset()
            val segmentColor = DiveHubColors.ink
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val width = size.width * SyncIndeterminateSegment
                        val x = (size.width - width) * offset
                        drawRoundRect(
                            color = segmentColor,
                            topLeft = Offset(x, 0f),
                            size = Size(width, size.height),
                            cornerRadius = CornerRadius(ProgressBarRadius.toPx()),
                        )
                    },
            )
        }
    }
}

@Composable
private fun rememberSyncSegmentOffset(): Float {
    if (rememberReducedMotion()) return 0f
    return rememberInfiniteTransition(label = "sync progress").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(SyncIndeterminateMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sync segment offset",
    ).value
}
