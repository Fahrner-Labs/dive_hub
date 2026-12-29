package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Spacing

/** The button's four roles from the kit (components.md row 2). */
enum class ButtonVariant { Primary, Secondary, Quiet, Danger }

/** The quiet action's disclosure chevron; not a spacing step. */
private val QuietActionIcon = 18.dp

/** The kit's button icon is 20 dp at the start of the label. */
private val ButtonIcon = 20.dp

private val ButtonSpinnerSize = 18.dp

/** The pending spinner's turn, or 0° with the system's animations off. */
@Composable
internal fun rememberButtonSpinnerRotation(): Float {
    if (rememberReducedMotion()) return 0f
    val transition = rememberInfiniteTransition(label = "buttonSpinner")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "buttonSpinnerRotation",
    ).value
}

@Composable
private fun ButtonSpinner(color: Color, contentDescription: String) {
    val rotation = rememberButtonSpinnerRotation()
    Canvas(
        Modifier
            .size(ButtonSpinnerSize)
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

/** The target's 48 dp includes the 2 dp offset plus 2 dp focus ring around the 40 dp look. */
internal val ButtonRingSpace = 4.dp

/** The content's vertical padding inside the look, above and below the label. */
internal val ButtonVerticalPadding = 10.dp

/**
 * The natural width a dialog action button takes before its label has to wrap: its label, the leading spinner when
 * pending, the ring space and the variant's horizontal padding, never below the 48 dp target. [Dialog] uses the same
 * measure as [Button] to decide when its two actions no longer fit on one line.
 */
internal fun buttonNaturalWidth(
    measurer: TextMeasurer,
    density: Density,
    text: String,
    variant: ButtonVariant,
    pending: Boolean = false,
): Int = with(density) {
    val textWidth = measurer.measure(
        text = text,
        style = DiveHubText.label,
        maxLines = 1,
        softWrap = false,
    ).size.width
    val horizontal = if (variant == ButtonVariant.Quiet) QuietHorizontalPadding else ButtonHorizontalPadding
    val leading = if (pending) ButtonSpinnerSize.roundToPx() + Spacing.s2.roundToPx() else 0
    val padded = textWidth + leading + 2 * (ButtonRingSpace + horizontal).roundToPx()
    maxOf(QuietActionTarget.roundToPx(), padded)
}

private val ButtonHorizontalPadding = 18.dp
private val QuietHorizontalPadding = Spacing.s3

/** How far a quiet button's look starts inside its box: ring space plus its horizontal padding. */
internal val QuietButtonStartInset = ButtonRingSpace + QuietHorizontalPadding

/** The brief's 48 × 48 dp target: a quiet action may look smaller, but its target never does. */
internal val QuietActionTarget = 48.dp

/**
 * The edge a quiet action's label takes inside its 48 dp target. The content column starts at [Alignment.CenterStart];
 * a Section's action slot asks for [Alignment.CenterEnd] when its heading and action share a line, so a short label
 * such as "Edit" ends on the column's right edge instead of centring in a minimum-width box (FAH-366 critique).
 */
internal val LocalQuietActionAlignment = staticCompositionLocalOf<Alignment> { Alignment.CenterStart }

/**
 * Whether a quiet action takes no horizontal content padding, so its label sits flush on its parent's start edge.
 * The kit Notice's actions row turns this on for its quiet actions: two side-by-side actions must fit the text column
 * as they do in the approved F7 frame (FAH-790), while the 48 dp target and focus ring stay around the label.
 */
internal val LocalQuietActionFlush = staticCompositionLocalOf { false }

/**
 * Whether the button's visible start edge should sit on its parent's start edge instead of its 48 dp target's edge.
 * An empty state asks for this so its title, message and action share one edge (FAH-759 design critique); the target
 * and focus ring still extend around the look.
 */
internal val LocalButtonStartEdge = staticCompositionLocalOf { false }

/**
 * Whether a full-width button whose visible start edge is aligned by [LocalButtonStartEdge] also puts its visible end
 * edge on its parent's end edge. Both together make a full-width action's rectangle span the parent column while its
 * 48 dp target and focus ring extend into the gutter (Dive edit Add actions, FAH-910). Quiet actions have no rectangle,
 * and scopes that turn off [LocalButtonStartEdge] (a dialog's action row) turn this off too.
 */
internal val LocalButtonEndEdge = staticCompositionLocalOf { false }

/**
 * The kit's button (components.md row 2): a 12 dp rectangle with [ButtonVariant.Primary], [ButtonVariant.Secondary],
 * [ButtonVariant.Quiet] or [ButtonVariant.Danger], a 48 dp target and a 40 dp look. The primary is ink; the quiet
 * action is text-like; the danger button confirms a destructive action.
 *
 * [pending] keeps the label, size and focus, shows a spinner at the start and ignores taps without disabling the
 * button (DESIGN.md "Busy"). A disabled button uses the `dis-bg` / `dis-fg` pair at 4.5:1 and shows [disabledReason]
 * as muted text below it where the reason is not obvious (Q7).
 *
 * [icon] is a Lucide drawable drawn at 20 dp before the label; [expanded] adds a quiet disclosure chevron and names
 * its state for TalkBack; [onClickLabel] names the action for TalkBack where the visible label is a value.
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    small: Boolean = false,
    enabled: Boolean = true,
    pending: Boolean = false,
    @DrawableRes icon: Int? = null,
    expanded: Boolean? = null,
    onClickLabel: String? = null,
    disabledReason: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val quietFlush = LocalQuietActionFlush.current
    val startEdge = LocalButtonStartEdge.current || (variant == ButtonVariant.Quiet && quietFlush)
    val quietInset = if (quietFlush) 0.dp else QuietHorizontalPadding
    val edgeInset = when {
        !startEdge -> 0.dp
        variant == ButtonVariant.Quiet -> ButtonRingSpace + quietInset
        else -> ButtonRingSpace
    }
    val endEdge = LocalButtonEndEdge.current && LocalButtonStartEdge.current && variant != ButtonVariant.Quiet
    val endInset = if (endEdge) ButtonRingSpace else 0.dp
    val alignedModifier = if (endEdge) {
        Modifier.expandEdges(edgeInset, endInset).then(modifier)
    } else {
        modifier.offset(x = -edgeInset)
    }
    val reason = disabledReason?.takeIf { !enabled && !pending }
    if (reason == null) {
        ButtonBox(
            text = text,
            onClick = onClick,
            variant = variant,
            small = small,
            enabled = enabled,
            pending = pending,
            icon = icon,
            expanded = expanded,
            onClickLabel = onClickLabel,
            interactionSource = interactionSource,
            modifier = alignedModifier,
        )
        return
    }
    var anchoredAtEnd by remember { mutableStateOf(false) }
    val anchorEnd = anchoredAtEnd
    val layoutModifier = alignedModifier.onGloballyPositioned { coordinates ->
        if (variant == ButtonVariant.Quiet) return@onGloballyPositioned
        val parent = coordinates.parentLayoutCoordinates ?: return@onGloballyPositioned
        val position = coordinates.positionInParent()
        val atEnd = position.x > 0f &&
            position.x + coordinates.size.width >= parent.size.width - 0.5f
        if (anchoredAtEnd != atEnd) anchoredAtEnd = atEnd
    }
    SubcomposeLayout(layoutModifier) { constraints ->
        val button = subcompose("button") {
            ButtonBox(
                text = text,
                onClick = onClick,
                variant = variant,
                small = small,
                enabled = enabled,
                pending = pending,
                icon = icon,
                expanded = expanded,
                onClickLabel = onClickLabel,
                interactionSource = interactionSource,
                modifier = Modifier,
            )
        }.first().measure(constraints)
        val ring = ButtonRingSpace.roundToPx()
        val reasonInset = if (variant == ButtonVariant.Quiet) {
            (ButtonRingSpace + quietInset).roundToPx()
        } else {
            ring
        }
        val maxReasonWidth = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - reasonInset - ring).coerceAtLeast(0)
        } else {
            (button.width - reasonInset - ring).coerceAtLeast(0)
        }
        val why = subcompose("reason") {
            Text(
                reason,
                modifier = Modifier.padding(top = Spacing.s1),
                style = DiveHubText.meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }.first().measure(Constraints(maxWidth = maxReasonWidth))
        val layoutWidth = maxOf(button.width, why.width + reasonInset + ring)
        layout(layoutWidth, button.height + why.height) {
            val buttonX = if (anchorEnd && variant != ButtonVariant.Quiet) layoutWidth - button.width else 0
            button.place(buttonX, 0)
            why.place(reasonInset, button.height)
        }
    }
}

/**
 * The target's ring space on the edges a full-width action spans beyond its parent column. The look takes the
 * caller's width plus [startInset] and [endInset]; the target grows by the same ring space and shifts by
 * [startInset], so the visible rectangle reaches the column's edges while its focus ring and touch target keep the
 * ring space outside them.
 */
private fun Modifier.expandEdges(startInset: Dp, endInset: Dp): Modifier = layout { measurable, constraints ->
    val start = startInset.roundToPx()
    val end = endInset.roundToPx()
    if (!constraints.hasBoundedWidth || (start == 0 && end == 0)) {
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        val width = constraints.maxWidth + start + end
        val expanded = constraints.copy(
            minWidth = if (constraints.minWidth == constraints.maxWidth) width else constraints.minWidth,
            maxWidth = width,
        )
        val placeable = measurable.measure(expanded)
        layout(placeable.width.coerceIn(constraints.minWidth, constraints.maxWidth), placeable.height) {
            placeable.place(-start, 0)
        }
    }
}

@Composable
private fun ButtonBox(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    variant: ButtonVariant,
    small: Boolean,
    enabled: Boolean,
    pending: Boolean,
    @DrawableRes icon: Int?,
    expanded: Boolean?,
    onClickLabel: String?,
    interactionSource: MutableInteractionSource,
) {
    val disabled = !enabled && !pending
    val ink = DiveHubColors.ink
    val onInk = DiveHubColors.onInk
    val danger = DiveHubColors.danger
    val onDanger = MaterialTheme.colorScheme.onError
    val textColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val disabledBg = DiveHubColors.disabledBg
    val disabledFg = DiveHubColors.disabledFg
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus

    val containerColor: Color
    val contentColor: Color
    val borderColor: Color?
    when (variant) {
        ButtonVariant.Primary -> {
            containerColor = if (disabled) disabledBg else ink
            contentColor = if (disabled) disabledFg else onInk
            borderColor = null
        }
        ButtonVariant.Secondary -> {
            containerColor = Color.Transparent
            contentColor = if (disabled) disabledFg else textColor
            borderColor = if (disabled) disabledFg else outline
        }
        ButtonVariant.Quiet -> {
            containerColor = Color.Transparent
            contentColor = if (disabled) disabledFg else accent
            borderColor = null
        }
        ButtonVariant.Danger -> {
            containerColor = if (disabled) disabledBg else danger
            contentColor = if (disabled) disabledFg else onDanger
            borderColor = null
        }
    }

    val pressed by interactionSource.collectIsPressedAsState()
    val sourceFocused by interactionSource.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    val active = enabled || pending
    val scale by animateFloatAsState(
        targetValue = if (pressed && !pending && active) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "buttonPressScale",
    )
    val state = expanded?.let {
        stringResource(if (it) R.string.action_expanded else R.string.action_collapsed)
    }
    val loadingLabel = stringResource(R.string.loading)
    val shape = RoundedCornerShape(Radius.control)
    val horizontalPadding = when {
        variant == ButtonVariant.Quiet && LocalQuietActionFlush.current -> 0.dp
        small || variant == ButtonVariant.Quiet -> QuietHorizontalPadding
        else -> ButtonHorizontalPadding
    }
    val contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = ButtonVerticalPadding)
    val labelStyle = if (small) DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 16.sp) else DiveHubText.label
    val arrangement = when {
        variant != ButtonVariant.Quiet -> Arrangement.Center
        LocalQuietActionAlignment.current == Alignment.CenterEnd -> Arrangement.End
        LocalQuietActionAlignment.current == Alignment.CenterStart -> Arrangement.Start
        else -> Arrangement.Center
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .sizeIn(minWidth = QuietActionTarget, minHeight = QuietActionTarget)
                .onFocusChanged { nativeFocused = it.isFocused }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = active,
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onClick = { if (!pending) onClick() },
                )
                .semantics(mergeDescendants = true) {
                    if (state != null) stateDescription = state
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .padding(ButtonRingSpace)
                .drawBehind {
                    val radius = Radius.control.toPx()
                    val corner = CornerRadius(radius, radius)
                    drawRoundRect(color = containerColor, cornerRadius = corner)
                    borderColor?.let {
                        drawRoundRect(
                            color = it,
                            cornerRadius = corner,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                    if (pressed && !pending && active) {
                        drawRoundRect(color = pressColor, cornerRadius = corner)
                    }
                    if (focused) {
                        val width = 2.dp.toPx()
                        val center = 2.dp.toPx() + width / 2f
                        drawRoundRect(
                            color = focusColor,
                            topLeft = Offset(-center, -center),
                            size = Size(size.width + center * 2, size.height + center * 2),
                            cornerRadius = CornerRadius(radius + center, radius + center),
                            style = Stroke(width = width),
                        )
                    }
                }
                .clip(shape)
                .indication(interactionSource, ripple())
                .padding(contentPadding),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ButtonContent(
                text = text,
                pending = pending,
                icon = icon,
                expanded = expanded,
                contentColor = contentColor,
                loadingLabel = loadingLabel,
                labelStyle = labelStyle,
                arrangement = arrangement,
                textAlign = if (variant == ButtonVariant.Quiet && arrangement != Arrangement.Center) {
                    TextAlign.Start
                } else {
                    TextAlign.Center
                },
            )
        }
    }
}

@Composable
private fun ButtonContent(
    text: String,
    pending: Boolean,
    @DrawableRes icon: Int?,
    expanded: Boolean?,
    contentColor: Color,
    loadingLabel: String,
    labelStyle: TextStyle,
    arrangement: Arrangement.Horizontal,
    textAlign: TextAlign,
) {
    val hasLeading = pending || icon != null
    val hasTrailing = expanded != null
    val textLayoutResult = remember { arrayOfNulls<TextLayoutResult>(1) }
    Layout(
        content = {
            if (pending) {
                ButtonSpinner(color = contentColor, contentDescription = loadingLabel)
            } else if (icon != null) {
                DiveHubIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(ButtonIcon),
                )
            }
            Text(
                text,
                style = labelStyle,
                color = contentColor,
                textAlign = textAlign,
                onTextLayout = { textLayoutResult[0] = it },
            )
            if (expanded != null) {
                DiveHubIcon(
                    icon = R.drawable.ic_chevron_down,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .size(QuietActionIcon)
                        .rotate(if (expanded) 180f else 0f),
                )
            }
        },
    ) { measurables, constraints ->
        val textIndex = if (hasLeading) 1 else 0
        val leading = if (hasLeading) measurables[0].measure(Constraints()) else null
        val trailing = if (hasTrailing) measurables[textIndex + 1].measure(Constraints()) else null
        val leadingGap = if (leading != null) Spacing.s2.roundToPx() else 0
        val trailingGap = if (trailing != null) Spacing.s1.roundToPx() else 0
        val fixed = (leading?.width ?: 0) + leadingGap + trailingGap + (trailing?.width ?: 0)
        val maxTextWidth = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - fixed).coerceAtLeast(0)
        } else {
            Constraints.Infinity
        }
        val label = measurables[textIndex].measure(Constraints(maxWidth = maxTextWidth))
        val result = textLayoutResult[0]
        val hasPendingLines = pending && result != null && result.lineCount > 0
        // A wrapped pending label can centre each line inside the text box, so the visual ink block can start right
        // of the box's left edge. Measure the block from its min line-left and subtract that inset when placing the
        // label, so the spinner is centred against the glyph block rather than the empty box padding.
        val blockLeft = if (hasPendingLines) {
            (0 until result.lineCount).minOf { result.getLineLeft(it) }.toInt()
        } else {
            0
        }
        val blockRight = if (hasPendingLines) {
            (0 until result.lineCount).maxOf { result.getLineRight(it) }.toInt()
        } else {
            label.width
        }
        val visualTextWidth = (blockRight - blockLeft).coerceAtLeast(0)
        val contentWidth = fixed + visualTextWidth
        val rawWidth = fixed + label.width
        val layoutWidth = if (constraints.hasBoundedWidth) rawWidth.coerceAtMost(constraints.maxWidth) else rawWidth
        val layoutHeight = maxOf(leading?.height ?: 0, label.height, trailing?.height ?: 0)
        layout(layoutWidth, layoutHeight) {
            val slack = (layoutWidth - contentWidth).coerceAtLeast(0)
            val start = when (arrangement) {
                Arrangement.Start -> 0
                Arrangement.End -> slack
                else -> slack / 2
            }
            leading?.placeRelative(start, (layoutHeight - leading.height) / 2)
            val labelStart = start + (leading?.width ?: 0) + leadingGap
            label.placeRelative(labelStart - blockLeft, (layoutHeight - label.height) / 2)
            trailing?.placeRelative(
                labelStart + visualTextWidth + trailingGap,
                (layoutHeight - trailing.height) / 2,
            )
        }
    }
}
