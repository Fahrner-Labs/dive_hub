package dev.divehub.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val AvatarSize = 34.dp
private val AvatarStackSize = 26.dp
private val AvatarStackOverlap = 3.dp
private val AvatarStackSeparator = 2.dp
private val AvatarButtonSize = 48.dp
private val AvatarFontSize = 12.sp
private val AvatarStackFontSize = 10.sp
private val AvatarMaxFontScale = 1.2f
private val AvatarStackMaxFontScale = 1.2f
private val AvatarFocusOffset = 4.dp
private val AvatarFocusStroke = 2.dp

/**
 * The kit's avatar (components.md row 14): a 34 dp circle in `card` with a 1 px `line`, 12 sp / 500 `muted` initials
 * capped at 1.2× font scale so they never clip. Decorative: the name stands beside it as text, visible or described
 * by the surrounding row, so TalkBack skips the circle. The approved F1 stack variant is [AvatarStack]; the F2
 * account-menu target is [AvatarButton].
 */
@Composable
fun Avatar(
    initials: String,
    modifier: Modifier = Modifier,
) {
    AvatarCircle(
        initials = initials,
        size = AvatarSize,
        fontSize = AvatarFontSize,
        maxFontScale = AvatarMaxFontScale,
        modifier = modifier,
    )
}

/**
 * Up to three avatars at 26 dp, overlapping by 3 dp with a 2 dp page-background separator ring so the circles and their
 * initials stay apart, then one `+N` circle for anyone beyond three (F1). Decorative as a group: the row that carries
 * the stack gives the names in its accessible text.
 */
@Composable
fun AvatarStack(
    initials: List<String>,
    modifier: Modifier = Modifier,
) {
    if (initials.isEmpty()) return
    val shown = initials.take(MaxStackAvatars)
    val more = initials.size - shown.size
    val labels = if (more > 0) shown + "+$more" else shown
    Layout(
        content = {
            labels.forEach { label ->
                AvatarCircle(
                    initials = label,
                    size = AvatarStackSize,
                    fontSize = AvatarStackFontSize,
                    maxFontScale = AvatarStackMaxFontScale,
                    separator = AvatarStackSeparator,
                    modifier = Modifier,
                )
            }
        },
        modifier = modifier.clearAndSetSemantics {},
    ) { measurables, constraints ->
        val size = AvatarStackSize.roundToPx()
        val step = (AvatarStackSize - AvatarStackOverlap).roundToPx()
        val placeables = measurables.map {
            it.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = size, maxHeight = size))
        }
        val width = if (placeables.isEmpty()) 0 else size + step * (placeables.size - 1)
        layout(width, size) {
            placeables.forEachIndexed { index, placeable -> placeable.placeRelative(index * step, 0) }
        }
    }
}

/**
 * The avatar as the account-menu target (F2): the 34 dp circle inside a 48 dp button target, with the `press` overlay
 * and the inset 2 dp `focus` ring. The caller names the target in [contentDescription]; the circle stays decorative.
 */
@Composable
fun AvatarButton(
    initials: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    val pressed by interactionSource.collectIsPressedAsState()
    val sourceFocused by interactionSource.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    Box(
        modifier = modifier
            .size(AvatarButtonSize)
            .onFocusChanged { nativeFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
            .drawBehind {
                val radius = size.minDimension / 2f
                if (pressed) drawCircle(color = pressColor, radius = radius)
                if (focused) {
                    val stroke = AvatarFocusStroke.toPx()
                    drawCircle(
                        color = focusColor,
                        radius = radius - AvatarFocusOffset.toPx() - stroke / 2f,
                        style = Stroke(width = stroke),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Avatar(initials)
    }
}

@Composable
private fun AvatarCircle(
    initials: String,
    size: Dp,
    fontSize: TextUnit,
    maxFontScale: Float,
    modifier: Modifier,
    separator: Dp = 0.dp,
) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(maxFontScale))
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.background, shape)
            .padding(separator)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(1.dp, DiveHubColors.border, shape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalDensity provides capped) {
            Text(
                text = initials,
                style = DiveHubText.metaStrong.copy(fontSize = fontSize, lineHeight = (fontSize.value * 1.2f).sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private const val MaxStackAvatars = 3

@Preview(showBackground = true)
@Composable
private fun AvatarPreview() {
    DiveHubTheme {
        Column(Modifier.padding(Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                Avatar("MT")
                AvatarButton("MT", "Account menu", onClick = {})
                AvatarStack(listOf("MT", "JK", "AL", "BS", "CD"))
            }
        }
    }
}
