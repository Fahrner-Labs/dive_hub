package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.spokenPpo2

private val FactLabelStyle = DiveHubText.label.copy(fontWeight = FontWeight.Normal, lineHeight = 19.sp)
private val FactLabelMinShare = 0.4f
private val FactLabelMaxShare = 0.6f
private val FactLabelSlack = 0.5.dp
private val FactIconSize = 16.dp
private val FactIconGap = 4.dp
private val SkeletonValueWidth = 56.dp
private val SkeletonValueBar = 10.dp

/**
 * A label–value line (components.md row 12, [ListRow]): the label in 14 sp regular and muted, the value in 14 sp
 * medium and end-aligned so figures line up down the column. An edited mark and its notes sit under the value in
 * [DiveHubText.meta]. It keeps [Spacing.s3] above and below, the one comfortable density; rows after the first inside
 * a [Tile] pass `showTopDivider = true` for the 1 px hairline. [notes] is for a value explained over several lines,
 * such as a water mismatch or a set of pressures, so each line stays its own readable text; a mark is one note too.
 * `valueStyle` is the figure role for callers whose table uses Plex ([DiveHubText.figure] in the profile table).
 *
 * At large text the label takes the full width above the value, so "Duration" or "Water temperature" wraps at its
 * words instead of breaking inside one; the row grows, it is never squeezed to fit. At normal text the label column
 * keeps its 40 % share minimum and grows to the label's natural width up to 60 %, so "No-decompression" stays on one
 * line beside its value instead of breaking inside the word.
 */
@Composable
fun FactRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mark: String? = null,
    notes: List<String> = emptyList(),
    showTopDivider: Boolean = false,
    valueStyle: TextStyle = DiveHubText.label,
    @DrawableRes valueIcon: Int? = null,
    valueColor: Color = Color.Unspecified,
    valueLeading: (@Composable () -> Unit)? = null,
) {
    ListRowFrame(modifier = modifier, showTopDivider = showTopDivider) {
        if (LocalDensity.current.fontScale >= LargeTextFontScale) {
            Column {
                Text(
                    spokenPpo2(label),
                    style = FactLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.s1))
                FactValue(value, valueStyle, valueColor, valueIcon, leading = valueLeading)
                mark?.let { StackedNoteText(it) }
                notes.forEach { StackedNoteText(it) }
            }
        } else {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val gap = Spacing.s3
                val inner = (maxWidth - gap).coerceAtLeast(0.dp)
                val naturalWidth = with(density) {
                    measurer.measure(
                        text = label,
                        style = FactLabelStyle,
                        softWrap = false,
                        maxLines = 1,
                    ).size.width.toDp()
                }
                val labelWidth = maxOf(
                    inner * FactLabelMinShare,
                    minOf(naturalWidth + FactLabelSlack, inner * FactLabelMaxShare),
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        spokenPpo2(label),
                        modifier = Modifier.width(labelWidth),
                        style = FactLabelStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        FactValue(value, valueStyle, valueColor, valueIcon, endAligned = true, leading = valueLeading)
                        mark?.let { NoteText(it) }
                        notes.forEach { NoteText(it) }
                    }
                }
            }
        }
    }
}

/**
 * A [FactRow] whose value is a grey bar (FAH-995): the real row with the real [label], so its height, label column and
 * stacking at large text are the loaded row's. Decoration only.
 */
@Composable
fun SkeletonFactRow(label: String, modifier: Modifier = Modifier, showTopDivider: Boolean = false) {
    FactRow(
        label = label,
        value = "",
        modifier = modifier,
        showTopDivider = showTopDivider,
        // The empty value text keeps the line height; the offset cancels the gap before it so the bar ends at the edge.
        valueLeading = { SkeletonBar(Modifier.width(SkeletonValueWidth).offset(x = FactIconGap), height = SkeletonValueBar) },
    )
}

@Composable
private fun FactValue(
    value: String,
    style: TextStyle,
    color: Color,
    @DrawableRes icon: Int?,
    endAligned: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    if (icon == null && leading == null) {
        Text(value, style = style, color = color, textAlign = if (endAligned) TextAlign.End else TextAlign.Start)
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(FactIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        if (icon != null) {
            DiveHubIcon(icon = icon, contentDescription = null, tint = color, modifier = Modifier.size(FactIconSize))
        }
        Text(value, style = style, color = color, textAlign = if (endAligned) TextAlign.End else TextAlign.Start)
    }
}

@Composable
private fun NoteText(text: String) {
    Text(
        text,
        style = DiveHubText.meta,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun StackedNoteText(text: String) {
    Text(
        text,
        style = DiveHubText.meta,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(showBackground = true)
@Composable
private fun FactRowPreview() {
    DiveHubTheme {
        FactRow(label = "Max depth", value = "24.3 m")
    }
}
