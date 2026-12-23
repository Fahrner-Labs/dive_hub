package dev.divehub.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.divehub.android.ui.DiveHubColors

private val FocusStroke = 2.dp

/**
 * The press overlay and focus ring geometry shared by the kit's icon, avatar and sheet-row targets: a circle (focus
 * ring outside by [focusOffset], or inset from the edge when [focusInset] is set) or a rounded row.
 */
internal data class PressFocusStyle(
    val circle: Boolean = false,
    val pressInsetX: Dp = 0.dp,
    val pressInsetY: Dp = 0.dp,
    val focusInset: Dp? = null,
    val focusOffset: Dp = 2.dp,
) {
    companion object {
        val Circle = PressFocusStyle(circle = true)
        val InsetCircle = PressFocusStyle(circle = true, focusInset = 4.dp)
        val Row = PressFocusStyle(pressInsetX = 12.dp, pressInsetY = 2.dp)
    }
}

/** The focus observer and the drawing modifier for a target's press overlay and 2 dp focus ring. */
internal class PressFocus(val focus: Modifier, val draw: Modifier)

/**
 * One kit helper for the press overlay and the 2 dp `focus` ring (components.md rows 3, 9 and 14). Apply [PressFocus.focus]
 * before the clickable target (so native focus is observed) and [PressFocus.draw] at the target's draw position.
 * [enabled] false draws neither.
 */
@Composable
internal fun rememberPressFocus(
    interactions: MutableInteractionSource,
    enabled: Boolean = true,
    style: PressFocusStyle = PressFocusStyle.Row,
): PressFocus {
    val pressed = interactions.collectIsPressedAsState()
    val sourceFocused = interactions.collectIsFocusedAsState()
    val nativeFocused = remember { mutableStateOf(false) }
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    return PressFocus(
        focus = Modifier.onFocusChanged { nativeFocused.value = it.isFocused },
        draw = Modifier.drawBehind {
            val activePress = enabled && pressed.value
            val activeFocus = enabled && (sourceFocused.value || nativeFocused.value)
            if (style.circle) {
                val radius = size.minDimension / 2f
                if (activePress) drawCircle(color = pressColor, radius = radius)
                if (activeFocus) {
                    val stroke = FocusStroke.toPx()
                    val ringRadius = style.focusInset?.let { radius - it.toPx() - stroke / 2f }
                        ?: (radius + style.focusOffset.toPx() + stroke / 2f)
                    drawCircle(color = focusColor, radius = ringRadius, style = Stroke(width = stroke))
                }
            } else {
                val corner = Radius.control.toPx()
                if (activePress) {
                    val insetX = style.pressInsetX.toPx()
                    val insetY = style.pressInsetY.toPx()
                    drawRoundRect(
                        color = pressColor,
                        topLeft = Offset(-insetX, insetY),
                        size = Size(size.width + insetX * 2, (size.height - insetY * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                }
                if (activeFocus) {
                    val stroke = FocusStroke.toPx()
                    val center = style.focusOffset.toPx() + stroke / 2f
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-center, -center),
                        size = Size(size.width + center * 2, size.height + center * 2),
                        cornerRadius = CornerRadius(corner + center, corner + center),
                        style = Stroke(width = stroke),
                    )
                }
            }
        },
    )
}
