package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val SwitchWidth = 52.dp
private val SwitchHeight = 48.dp
private val TrackLeft = 4.dp
private val TrackTop = 11.dp
private val TrackWidth = 44.dp
private val TrackHeight = 26.dp
private val TrackRadius = 13.dp
private val OffThumbLeft = 9.dp
private val OffThumbTop = 16.dp
private val OffThumbSize = 16.dp
private val OnThumbLeft = 25.dp
private val OnThumbTop = 14.dp
private val OnThumbSize = 20.dp
private val SwitchBorder = 2.dp
private val PressHalo = 8.dp
private val FocusInset = 3.dp
private val FocusStroke = 2.dp

/**
 * The kit's switch (components.md row 13) in its 52 × 48 dp target: a 44 × 26 dp track and a thumb whose shape and
 * position differ by state (on = `accent` track with a 20 dp `on-accent` thumb; off = 2 dp `border-strong` outline
 * with a 16 dp thumb), never colour alone. Pressed shows the 8 dp `press` halo around the thumb; focus shows the inset
 * 2 dp `focus` ring; disabled keeps the `dis-fg` outline and thumb and ignores taps (Q7).
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val borderStrong = MaterialTheme.colorScheme.outline
    val disabledFg = DiveHubColors.disabledFg
    val disabledBg = DiveHubColors.disabledBg
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    val pressed by interactionSource.collectIsPressedAsState()
    val sourceFocused by interactionSource.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = enabled && (sourceFocused || nativeFocused)
    val trackFill = when {
        checked && enabled -> accent
        checked -> disabledBg
        else -> Color.Transparent
    }
    val borderColor = when {
        !enabled -> disabledFg
        checked -> accent
        else -> borderStrong
    }
    val thumbColor = when {
        !enabled -> disabledFg
        checked -> onAccent
        else -> borderStrong
    }
    Box(
        modifier = modifier
            .size(SwitchWidth, SwitchHeight)
            .onFocusChanged { nativeFocused = it.isFocused }
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                val trackLeft = TrackLeft.toPx()
                val trackTop = TrackTop.toPx()
                val trackWidth = TrackWidth.toPx()
                val trackHeight = TrackHeight.toPx()
                val trackRadius = TrackRadius.toPx()
                if (trackFill != Color.Transparent) {
                    drawRoundRect(
                        color = trackFill,
                        topLeft = Offset(trackLeft, trackTop),
                        size = Size(trackWidth, trackHeight),
                        cornerRadius = CornerRadius(trackRadius, trackRadius),
                    )
                }
                val stroke = SwitchBorder.toPx()
                val half = stroke / 2f
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(trackLeft + half, trackTop + half),
                    size = Size(trackWidth - stroke, trackHeight - stroke),
                    cornerRadius = CornerRadius(trackRadius - half, trackRadius - half),
                    style = Stroke(width = stroke),
                )
                val thumbLeft = (if (checked) OnThumbLeft else OffThumbLeft).toPx()
                val thumbTop = (if (checked) OnThumbTop else OffThumbTop).toPx()
                val thumbSize = (if (checked) OnThumbSize else OffThumbSize).toPx()
                val thumbRadius = thumbSize / 2f
                val thumbCenter = Offset(thumbLeft + thumbRadius, thumbTop + thumbRadius)
                if (pressed && enabled) {
                    val halo = PressHalo.toPx()
                    drawCircle(
                        color = pressColor,
                        radius = thumbRadius + halo / 2f,
                        center = thumbCenter,
                        style = Stroke(width = halo),
                    )
                }
                drawCircle(color = thumbColor, radius = thumbRadius, center = thumbCenter)
                if (focused) {
                    val focusStroke = FocusStroke.toPx()
                    val inset = FocusInset.toPx()
                    val radius = Radius.control.toPx()
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = focusStroke),
                    )
                }
            },
    )
}

@Preview(showBackground = true)
@Composable
private fun SwitchPreview() {
    DiveHubTheme {
        Column(Modifier.padding(Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                Text("Notify at 80 %", style = DiveHubText.label)
                Switch(checked = true, onCheckedChange = {})
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                Text("Notify at 80 %", style = DiveHubText.label)
                Switch(checked = false, onCheckedChange = {})
            }
        }
    }
}
