package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val ChipTarget = 48.dp
private val ChipHorizontalPadding = 16.dp
private val ChipIcon = 16.dp
private val ChipIconGap = 6.dp
private val ChipCountSize = 12.sp
private val SegmentOptionPadding = 14.dp
private val SegmentInset = 4.dp
private val FocusStroke = 2.dp
private val FocusOffset = 2.dp

private val ChipLabel = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 16.sp)
private val SegmentMinLabel = 9.sp

/**
 * The kit's filter chip (components.md row 11): a 48 dp pill in `card` with a 1 px `border-strong`, 13 sp `muted`
 * label and optional [count]. Selected is the `accent` border, text and a 16 dp check mark, never colour alone. Pressed
 * shows the `press` overlay; focus shows the 2 dp `focus` ring with a 2 dp offset. Disabled uses `dis-bg` / `dis-fg` and
 * ignores taps (Q7). [role] is [Role.Checkbox] for a multi-select filter and [Role.RadioButton] for a single-select
 * group.
 */
@Composable
fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    enabled: Boolean = true,
    role: Role = Role.Checkbox,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val card = MaterialTheme.colorScheme.surface
    val controlBorder = MaterialTheme.colorScheme.outline
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    val containerColor = if (enabled) card else DiveHubColors.disabledBg
    val contentColor = when {
        !enabled -> DiveHubColors.disabledFg
        selected -> accent
        else -> muted
    }
    val borderColor = when {
        !enabled -> Color.Transparent
        selected -> accent
        else -> controlBorder
    }
    val pressed by interactionSource.collectIsPressedAsState()
    val sourceFocused by interactionSource.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = enabled && (sourceFocused || nativeFocused)
    val shape = CircleShape
    Row(
        modifier = modifier
            .onFocusChanged { nativeFocused = it.isFocused }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                val radius = size.height / 2f
                val corner = CornerRadius(radius, radius)
                drawRoundRect(color = containerColor, cornerRadius = corner)
                if (borderColor != Color.Transparent) {
                    val stroke = 1.dp.toPx()
                    val half = stroke / 2f
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(half, half),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(radius - half, radius - half),
                        style = Stroke(width = stroke),
                    )
                }
                if (pressed && enabled) {
                    drawRoundRect(color = pressColor, cornerRadius = corner)
                }
                if (focused) {
                    val stroke = FocusStroke.toPx()
                    val center = FocusOffset.toPx() + stroke / 2f
                    val ringRadius = radius + center
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-center, -center),
                        size = Size(size.width + center * 2, size.height + center * 2),
                        cornerRadius = CornerRadius(ringRadius, ringRadius),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .defaultMinSize(minWidth = ChipTarget, minHeight = ChipTarget)
            .clip(shape)
            .padding(horizontal = ChipHorizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            DiveHubIcon(
                icon = R.drawable.ic_check,
                contentDescription = null,
                modifier = Modifier.size(ChipIcon),
                tint = contentColor,
            )
            Spacer(Modifier.width(ChipIconGap))
        }
        Text(
            text = chipText(label, count, contentColor),
            style = ChipLabel,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

private fun chipText(label: String, count: Int?, color: Color) = if (count == null) {
    AnnotatedString(label)
} else {
    buildAnnotatedString {
        append(label)
        append('\u00A0')
        withStyle(
            SpanStyle(
                fontSize = ChipCountSize,
                fontWeight = FontWeight.Normal,
                color = color.copy(alpha = 0.85f),
            ),
        ) { append(count.toString()) }
    }
}

/**
 * The kit's segmented control (components.md row 11): a pill container on `card` with a 1 px `border-strong` and 3 dp
 * inner padding plus its 1 dp border; each option is a 48 dp pill with 14 dp side padding and a 13 sp label. The
 * selected option is solid `accent` with `on-accent` text; the others are `muted`. Focus shows the 2 dp ring around the
 * control. Labels stay on one line and shrink to fit at large text instead of splitting a word.
 */
@Composable
fun Segment(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val card = MaterialTheme.colorScheme.surface
    val controlBorder = MaterialTheme.colorScheme.outline
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    val interactions = remember(options.size) { List(options.size) { MutableInteractionSource() } }
    val focusedStates = interactions.map { it.collectIsFocusedAsState() }
    var nativeFocusedIndex by remember { mutableStateOf<Int?>(null) }
    val focused = focusedStates.any { it.value } || nativeFocusedIndex != null
    val shape = CircleShape
    Row(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .selectableGroup()
            .drawBehind {
                val radius = size.height / 2f
                val corner = CornerRadius(radius, radius)
                drawRoundRect(color = card, cornerRadius = corner)
                val stroke = 1.dp.toPx()
                val half = stroke / 2f
                drawRoundRect(
                    color = controlBorder,
                    topLeft = Offset(half, half),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(radius - half, radius - half),
                    style = Stroke(width = stroke),
                )
                if (focused) {
                    val focusStroke = FocusStroke.toPx()
                    val center = FocusOffset.toPx() + focusStroke / 2f
                    val ringRadius = radius + center
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-center, -center),
                        size = Size(size.width + center * 2, size.height + center * 2),
                        cornerRadius = CornerRadius(ringRadius, ringRadius),
                        style = Stroke(width = focusStroke),
                    )
                }
            }
            .clip(shape)
            .padding(SegmentInset),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interaction = interactions[index]
            val pressed by interaction.collectIsPressedAsState()
            val textColor = if (selected) onAccent else muted
            Box(
                modifier = Modifier
                    .then(if (fullWidth) Modifier.weight(1f) else Modifier)
                    .onFocusChanged { state ->
                        nativeFocusedIndex = when {
                            state.isFocused -> index
                            nativeFocusedIndex == index -> null
                            else -> nativeFocusedIndex
                        }
                    }
                    .selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .semantics(mergeDescendants = true) {}
                    .drawBehind {
                        val radius = size.height / 2f
                        val corner = CornerRadius(radius, radius)
                        if (selected) drawRoundRect(color = accent, cornerRadius = corner)
                        if (pressed) drawRoundRect(color = pressColor, cornerRadius = corner)
                    }
                    .defaultMinSize(minWidth = ChipTarget, minHeight = ChipTarget)
                    .clip(shape)
                    .padding(horizontal = SegmentOptionPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = ChipLabel,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = SegmentMinLabel,
                        maxFontSize = ChipLabel.fontSize,
                        stepSize = 0.5.sp,
                    ),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FilterChipPreview() {
    DiveHubTheme {
        Column(Modifier.padding(Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                FilterChip("Night dives", selected = false, onClick = {})
                FilterChip("Deep dives", selected = true, count = 12, onClick = {})
            }
            Segment(options = listOf("Mine", "Buddies"), selectedIndex = 0, onSelect = {})
        }
    }
}
