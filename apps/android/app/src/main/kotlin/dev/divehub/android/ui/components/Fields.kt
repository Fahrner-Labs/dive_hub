package dev.divehub.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val FieldMinHeight = 48.dp
private val FieldHPadding = 14.dp
private val FieldTrailingPadding = 4.dp
private val FieldRingWidth = 2.dp
private val FieldRingOffset = 2.dp
private val FieldBorderWidth = 1.5.dp
private val FieldMessageGap = 6.dp
private val FieldIconSize = 20.dp
private val FieldErrorIconSize = 18.dp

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
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val unitColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    KitField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        help = help,
        error = error,
        enabled = enabled,
        disabledReason = disabledReason,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        interactionSource = interactionSource,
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
    val toggleLabel = stringResource(if (visible) R.string.password_hide else R.string.password_show, label)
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

/** The kit search field: a leading search icon, a clear button in the field, and a spinner with a status line while searching. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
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
                { SearchSpinner(color = MaterialTheme.colorScheme.onSurface, contentDescription = loadingLabel) }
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
    )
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
    val textColor = if (enabled) colors.onSurface else disabledFg
    val placeholderColor = if (enabled) muted else disabledFg

    Column(modifier) {
        Text(label, style = FieldLabelStyle, color = colors.onSurface)
        Spacer(Modifier.height(FieldMessageGap))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldSemantics
                .fillMaxWidth()
                .semantics { if (error != null) error(error) },
            enabled = enabled,
            textStyle = DiveHubText.body.copy(color = textColor),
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
                        .heightIn(min = FieldMinHeight)
                        .drawBehind {
                            val corner = Radius.control.toPx()
                            if (!enabled) {
                                drawRoundRect(
                                    color = disabledBg,
                                    cornerRadius = CornerRadius(corner, corner),
                                )
                            } else {
                                val border = FieldBorderWidth.toPx()
                                val borderColor = when {
                                    error != null -> danger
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
                        .padding(
                            start = FieldHPadding,
                            end = if (trailingIsButton) FieldTrailingPadding else FieldHPadding,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    leading?.invoke()
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(vertical = if (singleLine) 0.dp else Spacing.s3),
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = DiveHubText.body, color = placeholderColor)
                        }
                        innerTextField()
                    }
                    trailing?.invoke()
                }
            },
        )
        val message = error ?: supporting
        if (message != null) {
            Spacer(Modifier.height(FieldMessageGap))
            if (error != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(FieldMessageGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    DiveHubIcon(
                        icon = R.drawable.ic_circle_alert,
                        contentDescription = null,
                        tint = errorColor,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(FieldErrorIconSize),
                    )
                    Text(
                        error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                        style = FieldErrorStyle,
                        color = errorColor,
                    )
                }
            } else {
                Text(
                    message,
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
}

@Composable
private fun SearchSpinner(color: Color, contentDescription: String) {
    val transition = rememberInfiniteTransition(label = "searchSpinner")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "searchSpinnerRotation",
    )
    Canvas(
        Modifier
            .size(18.dp)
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

@Preview(showBackground = true)
@Composable
private fun TextFieldPreview() {
    DiveHubTheme(darkTheme = false) {
        Column(Modifier.padding(Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            TextField("Blue Hole", {}, "Dive site")
            NumberField("42", {}, "Max depth", "m", help = "Metres, 0 to 100.")
            PasswordField("secret", {}, "Password", visible = false, onToggleVisibility = {})
            SearchField("", {}, "Search field", placeholder = "Search a site", searching = true)
        }
    }
}
