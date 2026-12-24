package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.LargeTextFontScale
import dev.divehub.android.ui.Spacing

private val FactLabelStyle = DiveHubText.label.copy(fontWeight = FontWeight.Normal, lineHeight = 19.sp)
private val FactIconSize = 16.dp
private val FactIconGap = 4.dp

/**
 * A label–value line (components.md row 12, [ListRow]): the label in 14 sp regular and muted, the value in 14 sp
 * medium and end-aligned so figures line up down the column. An edited mark and its notes sit under the value in
 * [DiveHubText.meta]. It keeps [Spacing.s3] above and below, the one comfortable density; rows after the first inside
 * a [Tile] pass `showTopDivider = true` for the 1 px hairline. [notes] is for a value explained over several lines,
 * such as a water mismatch or a set of pressures, so each line stays its own readable text; a mark is one note too.
 * `valueStyle` is the figure role for callers whose table uses Plex ([DiveHubText.figure] in the profile table).
 *
 * At large text the label takes the full width above the value, so "Duration" or "Water temperature" wraps at its
 * words instead of breaking inside one; the row grows, it is never squeezed to fit.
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
) {
    ListRowFrame(modifier = modifier, showTopDivider = showTopDivider) {
        if (LocalDensity.current.fontScale >= LargeTextFontScale) {
            Column {
                Text(
                    label,
                    style = FactLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.s1))
                FactValue(value, valueStyle, valueColor, valueIcon)
                mark?.let { StackedNoteText(it) }
                notes.forEach { StackedNoteText(it) }
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    label,
                    modifier = Modifier.weight(0.4f),
                    style = FactLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(0.6f), horizontalAlignment = Alignment.End) {
                    FactValue(value, valueStyle, valueColor, valueIcon, endAligned = true)
                    mark?.let { NoteText(it) }
                    notes.forEach { NoteText(it) }
                }
            }
        }
    }
}

@Composable
private fun FactValue(
    value: String,
    style: TextStyle,
    color: Color,
    @DrawableRes icon: Int?,
    endAligned: Boolean = false,
) {
    if (icon == null) {
        Text(value, style = style, color = color, textAlign = if (endAligned) TextAlign.End else TextAlign.Start)
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(FactIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(icon = icon, contentDescription = null, tint = color, modifier = Modifier.size(FactIconSize))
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
