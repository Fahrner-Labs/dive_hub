package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.spokenPpo2
import dev.divehub.android.ui.spokenPpo2Plain

private val FieldMinHeight = 48.dp
private val FieldHPadding = 14.dp
private val FieldTrailingPadding = 4.dp
private val FieldRingWidth = 2.dp
private val FieldRingOffset = 2.dp
internal val FieldRingSpace = FieldRingWidth + FieldRingOffset
internal val FieldBorderWidth = 1.5.dp
private val FieldMessageGap = 6.dp
internal val FieldLabelGap = FieldMessageGap
private val FieldIconSize = 20.dp
private val FieldErrorIconSize = 18.dp
private val FieldSkeletonHeight = 14.dp
private val FieldPlaceholderMinSize = 10.sp
private val FieldPlaceholderMaxSize = 16.sp
private val DefaultSkeletonWidth = 72.dp
private val TimeFieldWidth = 96.dp
private val TimeFieldHeight = 72.dp
private val TimeDigitsStyle: TextStyle = DiveHubText.body.copy(
    fontSize = 36.sp,
    lineHeight = 72.sp,
    fontWeight = FontWeight.Medium,
)

private val FieldLabelStyle: TextStyle = DiveHubText.label.copy(fontSize = 13.sp, lineHeight = 17.sp)
private val FieldSuffixStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 20.sp)
private val FieldErrorStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 18.sp)

/**
 * The kit text field (components.md row 7): a label above, a 48 dp input with a 1.5 dp `border-strong` outline and
 * 12 dp corners, and optional supporting text. Focus adds the `focus` border and its 2 dp ring; an error draws the
 * `danger` border and its message with the alert icon below. A disabled field uses the `dis-bg` / `dis-fg` pair and
 * shows [disabledReason] as its help text (Q7).
 */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    loading: Boolean = false,
    showLabel: Boolean = true,
    minHeight: Dp = FieldMinHeight,
    skeletonWidth: Dp = DefaultSkeletonWidth,
) {
    KitField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        help = help,
        error = error,
        enabled = enabled,
        disabledReason = disabledReason,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        loading = loading,
        showLabel = showLabel,
        minHeight = minHeight,
        skeletonWidth = skeletonWidth,
    )
}

/** The kit number field: a text field with a decimal keyboard and its unit as a trailing suffix. */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    loading: Boolean = false,
    skeletonWidth: Dp = DefaultSkeletonWidth,
    reserveMessage: String? = null,
) {
    val unitColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    KitField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        help = help,
        error = error,
        enabled = enabled,
        disabledReason = disabledReason,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        interactionSource = interactionSource,
        loading = loading,
        skeletonWidth = skeletonWidth,
        reserveMessage = reserveMessage,
        trailing = if (unit.isNotEmpty()) {
            { Text(unit, style = FieldSuffixStyle, color = unitColor) }
        } else {
            null
        },
    )
}

/** The kit password field: a text field with the eye toggle inside it, a 48 dp target and a full accessible name. */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val toggleLabel = stringResource(R.string.password_show, label)
    val iconColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    KitField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        help = help,
        error = error,
        enabled = enabled,
        disabledReason = disabledReason,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        interactionSource = interactionSource,
        fieldSemantics = Modifier.semantics { contentType = ContentType.Password },
        trailing = {
            Box(
                Modifier
                    .size(FieldMinHeight)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onToggleVisibility,
                    )
                    .semantics {
                        contentDescription = toggleLabel
                        toggleableState = if (visible) ToggleableState.On else ToggleableState.Off
                    },
                contentAlignment = Alignment.Center,
            ) {
                DiveHubIcon(
                    icon = if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(FieldIconSize),
                )
            }
        },
        trailingIsButton = true,
    )
}

/**
 * The kit picker field (F4, row 7): a read-only field that looks like [TextField] and opens a dialog or sheet. The
 * whole control is one button target with the field's focus ring and press overlay; a trailing 20 dp icon names what
 * it opens. A hidden or absent [label] still names the control through [contentDescription], with the shown value
 * read after it. Loading draws the same field with a skeleton bar in place of the value.
 */
@Composable
fun PickerField(
    value: String,
    onClick: () -> Unit,
    contentDescription: String,
    @DrawableRes trailingIcon: Int,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    onClickLabel: String? = null,
    loading: Boolean = false,
    skeletonWidth: Dp = DefaultSkeletonWidth,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = MaterialTheme.colorScheme
    val outline = colors.outline
    val muted = colors.onSurfaceVariant
    val focusColor = DiveHubColors.focus
    val pressColor = DiveHubColors.press
    val danger = DiveHubColors.danger
    val disabledBg = DiveHubColors.disabledBg
    val pressed by interactionSource.collectIsPressedAsState()
    val sourceFocused by interactionSource.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = !loading && (sourceFocused || nativeFocused)
    val display = value.ifEmpty { placeholder.orEmpty() }
    val description = if (display.isEmpty()) contentDescription else "$contentDescription. $display"
    Column(modifier) {
        if (label != null) {
            Text(label, style = FieldLabelStyle, color = colors.onSurface)
            Spacer(Modifier.height(FieldMessageGap))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = FieldMinHeight)
                .onFocusChanged { nativeFocused = it.isFocused }
                .then(
                    if (loading) {
                        Modifier
                    } else {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = onClickLabel,
                            onClick = onClick,
                        )
                    },
                )
                .semantics(mergeDescendants = true) { this.contentDescription = description }
                .drawBehind {
                    drawFieldFrame(
                        focused = focused,
                        error = false,
                        enabled = true,
                        outline = outline,
                        focusColor = focusColor,
                        danger = danger,
                        disabledBg = disabledBg,
                        pressed = pressed && !loading,
                        pressColor = pressColor,
                    )
                }
                .padding(horizontal = FieldHPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Box(Modifier.weight(1f)) {
                if (loading) {
                    SkeletonBar(Modifier.width(skeletonWidth), height = FieldSkeletonHeight)
                } else {
                    Text(
                        display,
                        style = DiveHubText.body,
                        color = if (value.isEmpty()) muted else colors.onSurface,
                    )
                }
            }
            DiveHubIcon(
                icon = trailingIcon,
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(FieldIconSize),
            )
        }
    }
}

/** The kit search field: a leading search icon, a clear button in the field, and a spinner with a status line while searching. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    showLabel: Boolean = true,
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    searching: Boolean = false,
    clearContentDescription: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val loadingLabel = stringResource(R.string.loading)
    val clearLabel = clearContentDescription ?: stringResource(R.string.search_clear)
    val iconColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    val status = if (searching) help ?: loadingLabel else help
    KitField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        help = status,
        helpLiveRegion = searching,
        error = error,
        enabled = enabled,
        disabledReason = disabledReason,
        interactionSource = interactionSource,
        showLabel = showLabel,
        leading = {
            DiveHubIcon(
                icon = R.drawable.ic_search,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(FieldIconSize),
            )
        },
        trailing = when {
            !enabled -> null
            searching -> {
                { KitSpinner(color = MaterialTheme.colorScheme.onSurface, contentDescription = loadingLabel) }
            }
            value.isNotEmpty() -> {
                {
                    Box(
                        Modifier
                            .size(FieldMinHeight)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onValueChange("") },
                            )
                            .semantics { contentDescription = clearLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        DiveHubIcon(
                            icon = R.drawable.ic_x,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(FieldIconSize),
                        )
                    }
                }
            }
            else -> null
        },
        trailingIsButton = !searching && enabled && value.isNotEmpty(),
        placeholderAutoSize = true,
    )
}

/**
 * The time dialog's 96 × 72 dp number field (F4, row 7/8): the kit field chrome, focus ring, error border and
 * TalkBack state, with large centred figures. [error] marks the border and the field's error state; the caller shows
 * the shared [FieldError] message row under the pair.
 */
@Composable
fun TimeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    KitField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(2)) },
        label = label,
        modifier = modifier.padding(FieldRingSpace).size(TimeFieldWidth, TimeFieldHeight),
        error = error,
        enabled = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        interactionSource = interactionSource,
        showLabel = false,
        showErrorText = false,
        minHeight = TimeFieldHeight,
        textStyle = TimeDigitsStyle.copy(textAlign = TextAlign.Center),
    )
}

/** The kit field error row: `circle-alert` icon and the message below the field, announced assertively. */
@Composable
fun FieldError(
    message: String,
    modifier: Modifier = Modifier,
    color: Color = DiveHubColors.danger,
) {
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(FieldMessageGap),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_circle_alert,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(top = 1.dp * fontScale)
                .size(FieldErrorIconSize * fontScale),
        )
        Text(
            message,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            style = FieldErrorStyle,
            color = color,
        )
    }
}

/** The shared field look: outline or disabled fill, optional press overlay, error/focus border and the focus ring. */
private fun DrawScope.drawFieldFrame(
    focused: Boolean,
    error: Boolean,
    enabled: Boolean,
    outline: Color,
    focusColor: Color,
    danger: Color,
    disabledBg: Color,
    pressed: Boolean = false,
    pressColor: Color = Color.Transparent,
) {
    val corner = Radius.control.toPx()
    if (!enabled) {
        drawRoundRect(color = disabledBg, cornerRadius = CornerRadius(corner, corner))
    } else {
        if (pressed) {
            drawRoundRect(color = pressColor, cornerRadius = CornerRadius(corner, corner))
        }
        val border = FieldBorderWidth.toPx()
        val borderColor = when {
            error -> danger
            focused -> focusColor
            else -> outline
        }
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(border / 2f, border / 2f),
            size = Size(size.width - border, size.height - border),
            cornerRadius = CornerRadius(corner - border / 2f, corner - border / 2f),
            style = Stroke(width = border),
        )
    }
    if (focused && enabled) {
        val ring = FieldRingWidth.toPx()
        val expand = FieldRingOffset.toPx() + ring
        drawRoundRect(
            color = focusColor,
            topLeft = Offset(-expand, -expand),
            size = Size(size.width + expand * 2, size.height + expand * 2),
            cornerRadius = CornerRadius(corner + expand, corner + expand),
            style = Stroke(width = ring),
        )
    }
}

@Composable
private fun KitField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String? = null,
    help: String? = null,
    error: String? = null,
    enabled: Boolean,
    disabledReason: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    fieldSemantics: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    trailingIsButton: Boolean = false,
    helpLiveRegion: Boolean = false,
    loading: Boolean = false,
    showLabel: Boolean = true,
    showErrorText: Boolean = true,
    textStyle: TextStyle = DiveHubText.body,
    minHeight: Dp = FieldMinHeight,
    skeletonWidth: Dp = DefaultSkeletonWidth,
    placeholderAutoSize: Boolean = false,
    reserveMessage: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val outline = colors.outline
    val muted = colors.onSurfaceVariant
    val danger = DiveHubColors.danger
    val focusColor = DiveHubColors.focus
    val disabledBg = DiveHubColors.disabledBg
    val disabledFg = DiveHubColors.disabledFg
    val focused by interactionSource.collectIsFocusedAsState()
    val errorColor = if (enabled) danger else disabledFg
    val supporting = if (!enabled && disabledReason != null) disabledReason else help
    val fieldDescription = spokenPpo2Plain(if (supporting != null) "$label. $supporting" else label)
    val textColor = if (enabled) colors.onSurface else disabledFg
    val placeholderColor = if (enabled) muted else disabledFg

    Column(modifier) {
        if (showLabel && label.isNotEmpty()) {
            Text(spokenPpo2(label), style = FieldLabelStyle, color = colors.onSurface)
            Spacer(Modifier.height(FieldMessageGap))
        }
        if (loading) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .drawBehind {
                        drawFieldFrame(
                            focused = false,
                            error = false,
                            enabled = true,
                            outline = outline,
                            focusColor = focusColor,
                            danger = danger,
                            disabledBg = disabledBg,
                        )
                    }
                    .padding(
                        start = FieldHPadding,
                        end = if (trailingIsButton) FieldTrailingPadding else FieldHPadding,
                    ),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                leading?.invoke()
                Box(
                    Modifier
                        .weight(1f)
                        .padding(vertical = if (singleLine) 0.dp else Spacing.s3),
                ) {
                    SkeletonBar(
                        if (singleLine) Modifier.width(skeletonWidth) else Modifier.fillMaxWidth(0.9f),
                        height = FieldSkeletonHeight,
                    )
                }
                trailing?.invoke()
            }
        } else {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldSemantics
                .fillMaxWidth()
                .semantics {
                    contentDescription = fieldDescription
                    if (error != null) error(error)
                },
            enabled = enabled,
            textStyle = textStyle.copy(color = textColor),
            cursorBrush = SolidColor(if (enabled) accent else disabledFg),
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .drawBehind {
                            drawFieldFrame(
                                focused = focused,
                                error = error != null,
                                enabled = enabled,
                                outline = outline,
                                focusColor = focusColor,
                                danger = danger,
                                disabledBg = disabledBg,
                            )
                        }
                        .padding(
                            start = FieldHPadding,
                            end = if (trailingIsButton) FieldTrailingPadding else FieldHPadding,
                        ),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    leading?.invoke()
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(vertical = if (singleLine) 0.dp else Spacing.s3),
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                placeholder,
                                style = DiveHubText.body,
                                color = placeholderColor,
                                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                                overflow = if (singleLine) TextOverflow.Ellipsis else TextOverflow.Clip,
                                autoSize = if (singleLine && placeholderAutoSize) {
                                    TextAutoSize.StepBased(
                                        minFontSize = FieldPlaceholderMinSize,
                                        maxFontSize = FieldPlaceholderMaxSize,
                                        stepSize = 0.5.sp,
                                    )
                                } else {
                                    null
                                },
                            )
                        }
                        innerTextField()
                    }
                    trailing?.invoke()
                }
            },
        )
        }
        if (reserveMessage != null) {
            // FAH-997: the message line is always there, as tall as [reserveMessage] set as an error, so showing or
            // clearing the error moves nothing below the field. The hidden copy only sizes the line.
            Spacer(Modifier.height(FieldMessageGap))
            Box {
                FieldError(
                    reserveMessage,
                    modifier = Modifier.alpha(0f).clearAndSetSemantics { },
                )
                if (error != null && showErrorText) {
                    FieldError(error, color = errorColor)
                } else if (error == null && supporting != null) {
                    Text(supporting, style = DiveHubText.meta, color = muted)
                }
            }
        } else if (error != null) {
            if (showErrorText) {
                Spacer(Modifier.height(FieldMessageGap))
                FieldError(error, color = errorColor)
            }
        } else if (supporting != null) {
            Spacer(Modifier.height(FieldMessageGap))
            Text(
                supporting,
                modifier = if (helpLiveRegion) {
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                } else {
                    Modifier
                },
                style = DiveHubText.meta,
                color = muted,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TextFieldPreview() {
    DiveHubTheme(darkTheme = false) {
        Column(Modifier.padding(Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            TextField("Blue Hole", {}, "Dive site")
            NumberField("42", {}, "Max depth", "m", help = "Metres, 0 to 100.")
            PasswordField("secret", {}, "Password", visible = false, onToggleVisibility = {})
            SearchField("", {}, "Search field", placeholder = "Search a site", searching = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimeField("10", {}, "Hour")
                    Spacer(Modifier.height(FieldMessageGap))
                    Text("Hour", style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimeField("75", {}, "Minute", error = "Enter a minute from 00 to 59.")
                    Spacer(Modifier.height(FieldMessageGap))
                    Text("Minute", style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FieldError("Enter a minute from 00 to 59.")
        }
    }
}
