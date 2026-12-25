package dev.divehub.android.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.Spacing
import kotlinx.coroutines.delay

/** The skeleton bar's fixed height; not a spacing step. Its corner is the brief's [Radius.control]. */
private val SkeletonBarHeight = 12.dp

private val SkeletonNumberHeight = 12.dp
private val SkeletonTitleHeight = 16.dp
private val SkeletonLineHeight = 13.dp
private val SkeletonRowGap = 6.dp
private val SkeletonNumberWidth = 16.dp
private val SkeletonFigureWidth = 36.dp

private const val SkeletonPulseMs = 1_600
private const val SkeletonPulseAlpha = 0.7f
private const val AnimatorScaleDisabled = 0f

/** ADR 0064's pause before a skeleton replaces a blank slot; every screen's skeleton waits the same 150 ms. */
internal const val SkeletonDelayMs = 150L

/** Q6's minimum display once the bars have appeared, so a load that crosses the delay does not flash. */
internal const val SkeletonMinimumMs = 400L

/** ADR 0064's content arrival: the skeleton gives way to the page over the same 150 ms, instantly with motion off. */
internal const val ContentRevealMs = 150

private val LocalSkeletonAlpha = compositionLocalOf { 1f }

/**
 * ADR 0064's reduced motion: the system's animations are off, so the skeleton stands still and content arrives
 * without a fade. The shared reading for the screens that use it, so none of them invents its own test.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) ==
            AnimatorScaleDisabled
    }
}

/** The skeleton's gentle pulse, or a still 1f when the system's animations are off. */
@Composable
fun rememberSkeletonAlpha(label: String): Float {
    if (rememberReducedMotion()) return 1f
    return rememberInfiniteTransition(label = label).animateFloat(
        initialValue = 1f,
        targetValue = SkeletonPulseAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(SkeletonPulseMs, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "$label bar alpha",
    ).value
}

/**
 * The kit's skeleton (components.md row 16): [skeleton] holds flat bars in the final layout and [content] is the
 * loaded page. The bars stay hidden for [SkeletonDelayMs] so a fast load shows nothing, then appear and stay for at
 * least [SkeletonMinimumMs] once shown (Q6); the swap to [content] waits for that minimum.
 *
 * While loading, the region carries one hidden [label] ("Loading…") and a busy state for TalkBack (indeterminate
 * progress); the bars are decoration. The bars' layout is reserved while they are invisible during the delay, so the
 * page does not jump when they appear. The bars pulse gently and stand still with reduced motion. Static labels belong
 * outside [skeleton] so they render as real text at once.
 */
@Composable
fun Skeleton(
    loading: Boolean,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.loading),
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit = {},
) {
    val visible = rememberSkeletonVisible(loading)
    val revealMs = if (rememberReducedMotion()) 0 else ContentRevealMs
    val stage = when {
        visible -> SkeletonStage.Shown
        loading -> SkeletonStage.Waiting
        else -> SkeletonStage.Content
    }
    AnimatedContent(
        targetState = stage,
        modifier = modifier,
        transitionSpec = {
            // Only the reveal from shown bars to content fades; the 150 ms wait and a fast load are instant.
            val duration = if (initialState == SkeletonStage.Shown && targetState == SkeletonStage.Content) revealMs else 0
            val spec = tween<Float>(durationMillis = duration)
            fadeIn(spec) togetherWith fadeOut(spec)
        },
        label = "skeleton content",
    ) { shown ->
        when (shown) {
            SkeletonStage.Waiting -> SkeletonSlot(label) {
                Box(
                    Modifier
                        .alpha(0f)
                        .clearAndSetSemantics {},
                ) { skeleton() }
            }
            SkeletonStage.Shown -> SkeletonSlot(label) {
                val alpha = rememberSkeletonAlpha("skeleton")
                CompositionLocalProvider(LocalSkeletonAlpha provides alpha) { skeleton() }
            }
            SkeletonStage.Content -> Box { content() }
        }
    }
}

private enum class SkeletonStage { Waiting, Shown, Content }

@Composable
private fun SkeletonSlot(label: String, content: @Composable () -> Unit) {
    Box(
        Modifier.semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
    ) {
        content()
    }
}

/**
 * Whether the skeleton bars belong on screen for [loading]: hidden for the first [SkeletonDelayMs], then visible for
 * at least [SkeletonMinimumMs]. A load that finishes during the delay never shows them.
 */
@Composable
internal fun rememberSkeletonVisible(loading: Boolean): Boolean {
    var visible by remember { mutableStateOf(false) }
    var minimumElapsed by remember { mutableStateOf(false) }

    LaunchedEffect(loading, visible, minimumElapsed) {
        if (loading && !visible) {
            delay(SkeletonDelayMs)
            minimumElapsed = false
            visible = true
        } else if (!loading && visible && minimumElapsed) {
            visible = false
        }
    }
    LaunchedEffect(visible) {
        if (visible) {
            delay(SkeletonMinimumMs)
            minimumElapsed = true
        }
    }
    return visible
}

/** One flat bar of a skeleton, in the screen's final layout; decoration only, so TalkBack reads the screen's label. */
@Composable
fun SkeletonBar(modifier: Modifier, height: Dp = SkeletonBarHeight, alpha: Float = LocalSkeletonAlpha.current) {
    Box(
        modifier
            .height(height)
            .alpha(alpha)
            .clip(RoundedCornerShape(Radius.control))
            .background(DiveHubColors.skeleton),
    )
}

@Composable
fun SkeletonDiveRow(index: Int) {
    val scale = LocalDensity.current.fontScale
    val titleFraction = when (index % 3) {
        0 -> 0.55f
        1 -> 0.45f
        else -> 0.60f
    }
    val lineFraction = when (index % 3) {
        0 -> 0.70f
        1 -> 0.80f
        else -> 0.65f
    }
    val line = DiveHubColors.border
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                if (index > 0) {
                    val y = 0.5.dp.toPx()
                    drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
            }
            .padding(vertical = Spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.Top,
    ) {
        SkeletonBar(Modifier.width(SkeletonNumberWidth * scale), height = SkeletonNumberHeight)
        Column(Modifier.weight(1f)) {
            SkeletonBar(Modifier.fillMaxWidth(titleFraction), height = SkeletonTitleHeight)
            Spacer(Modifier.height(SkeletonRowGap))
            SkeletonBar(Modifier.fillMaxWidth(lineFraction), height = SkeletonLineHeight)
        }
        SkeletonBar(Modifier.width(SkeletonFigureWidth * scale), height = SkeletonTitleHeight)
    }
}
