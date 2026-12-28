package dev.divehub.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.layout.layout
import androidx.compose.ui.window.DialogProperties
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

internal val DialogMargin = 14.dp
private val DialogNoticeIconSize = 20.dp
private val DialogCloseTarget = 48.dp
private val DialogCloseIcon = 24.dp

private val DialogTitleStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 18.sp, lineHeight = 24.sp)
private val DialogBodyStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 21.sp)
private val DialogErrorStyle: TextStyle = DiveHubText.body.copy(
    fontSize = 13.sp,
    lineHeight = 18.sp,
    lineBreak = LineBreak.Paragraph,
    hyphens = Hyphens.Auto,
)

/**
 * The kit dialog (components.md row 8): 16 dp corners, 24 dp padding, a scrim and the screen behind it blocked, a
 * title, body copy and end-aligned actions — a quiet cancel and the confirming button, which is [ButtonVariant.Danger]
 * for a destructive action. The confirm keeps its label, shows the spinner at the start while it is pending, and the
 * cancel and the scrim are inert until it ends. A failed confirm keeps the error in the dialog as a live danger
 * notice. A dialog that only informs omits [confirmText] and closes through the named close button.
 */
@Composable
fun Dialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmText: String? = null,
    onConfirm: () -> Unit = {},
    modifier: Modifier = Modifier,
    body: String? = null,
    dismissText: String? = null,
    confirmVariant: ButtonVariant = ButtonVariant.Primary,
    confirmEnabled: Boolean = true,
    confirmPending: Boolean = false,
    error: String? = null,
    fullBleedContent: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val dismiss = { if (!confirmPending) onDismissRequest() }
    PlatformDialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = !confirmPending,
            dismissOnClickOutside = !confirmPending,
            usePlatformDefaultWidth = false,
        ),
    ) {
        val shape = RoundedCornerShape(Radius.sheet)
        Box(
            Modifier
                .fillMaxSize()
                .background(DiveHubColors.scrim)
                .pointerInput(confirmPending) {
                    detectTapGestures { if (!confirmPending) onDismissRequest() }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier
                    .fillMaxWidth()
                    .padding(DialogMargin)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .shadow(elevation = 12.dp, shape = shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(Spacing.s5),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = DialogCloseTarget),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            title,
                            modifier = Modifier.semantics { heading() },
                            style = DialogTitleStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    DialogCloseButton(
                        enabled = !confirmPending,
                        onClick = onDismissRequest,
                    )
                }
                if (body != null || content != null) {
                    Spacer(Modifier.height(Spacing.s3))
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .then(if (fullBleedContent) Modifier.bleedIntoDialogPadding() else Modifier)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                    ) {
                        if (body != null) {
                            Text(
                                body,
                                style = DialogBodyStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        content?.invoke(this)
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(Spacing.s3))
                    DialogDangerNotice(error)
                }
                if (confirmText != null) {
                    Spacer(Modifier.height(Spacing.s3))
                    DialogActions(
                        dismissText = dismissText,
                        onDismiss = dismiss,
                        dismissEnabled = !confirmPending,
                        confirmText = confirmText,
                        onConfirm = onConfirm,
                        confirmVariant = confirmVariant,
                        confirmEnabled = confirmEnabled,
                        confirmPending = confirmPending,
                    )
                }
            }
        }
    }
}

/** Gives the content the dialog's full width, over its 24 dp side padding; the content sets its own inset. */
private fun Modifier.bleedIntoDialogPadding(): Modifier = layout { measurable, constraints ->
    val bleed = Spacing.s5.roundToPx()
    val width = constraints.maxWidth + 2 * bleed
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
}

@Composable
private fun DialogCloseButton(enabled: Boolean, onClick: () -> Unit) {
    val closeLabel = stringResource(R.string.dialog_close)
    val tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    Box(
        Modifier
            .size(DialogCloseTarget)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = closeLabel },
        contentAlignment = Alignment.Center,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_x,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(DialogCloseIcon),
        )
    }
}

@Composable
private fun DialogActions(
    dismissText: String?,
    onDismiss: () -> Unit,
    dismissEnabled: Boolean,
    confirmText: String,
    onConfirm: () -> Unit,
    confirmVariant: ButtonVariant,
    confirmEnabled: Boolean,
    confirmPending: Boolean,
) {
    val measurer = rememberTextMeasurer()
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val gap = Spacing.s2.roundToPx()
        val rowWidth = (dismissText?.let { buttonNaturalWidth(measurer, this, it, ButtonVariant.Quiet) } ?: 0) +
            (if (dismissText != null) gap else 0) +
            buttonNaturalWidth(measurer, this, confirmText, confirmVariant, confirmPending)
        val stacked = rowWidth > constraints.maxWidth
        val itemConstraints = constraints.copy(minWidth = 0)
        val stackConstraints = constraints.copy(minWidth = constraints.maxWidth)
        val dismiss = if (dismissText != null) {
            subcompose(if (stacked) "dismiss-stacked" else "dismiss") {
                if (stacked) {
                    CompositionLocalProvider(
                        LocalButtonStartEdge provides false,
                        LocalQuietActionAlignment provides Alignment.Center,
                    ) {
                        Button(
                            text = dismissText,
                            onClick = onDismiss,
                            variant = ButtonVariant.Quiet,
                            enabled = dismissEnabled,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Button(
                        text = dismissText,
                        onClick = onDismiss,
                        variant = ButtonVariant.Quiet,
                        enabled = dismissEnabled,
                    )
                }
            }.first().measure(if (stacked) stackConstraints else itemConstraints)
        } else {
            null
        }
        val confirm = subcompose(if (stacked) "confirm-stacked" else "confirm") {
            if (stacked) {
                CompositionLocalProvider(LocalButtonStartEdge provides false) {
                    Button(
                        text = confirmText,
                        onClick = onConfirm,
                        variant = confirmVariant,
                        enabled = confirmEnabled,
                        pending = confirmPending,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Button(
                    text = confirmText,
                    onClick = onConfirm,
                    variant = confirmVariant,
                    enabled = confirmEnabled,
                    pending = confirmPending,
                )
            }
        }.first().measure(if (stacked) stackConstraints else itemConstraints)
        if (!stacked) {
            val height = maxOf(dismiss?.height ?: 0, confirm.height)
            val measuredWidth = (dismiss?.width ?: 0) + (if (dismiss != null) gap else 0) + confirm.width
            layout(constraints.maxWidth, height) {
                var x = (constraints.maxWidth - measuredWidth).coerceAtLeast(0)
                if (dismiss != null) {
                    dismiss.placeRelative(x, (height - dismiss.height) / 2)
                    x += dismiss.width + gap
                }
                confirm.placeRelative(x, (height - confirm.height) / 2)
            }
        } else {
            val dismissHeight = dismiss?.height ?: 0
            val stackedHeight = dismissHeight + (if (dismiss != null) gap else 0) + confirm.height
            layout(constraints.maxWidth, stackedHeight) {
                if (dismiss != null) {
                    dismiss.placeRelative(0, 0)
                    confirm.placeRelative(0, dismissHeight + gap)
                } else {
                    confirm.placeRelative(0, 0)
                }
            }
        }
    }
}

@Composable
private fun DialogDangerNotice(message: String) {
    val shape = RoundedCornerShape(Radius.box)
    val fontScale = LocalDensity.current.fontScale
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DiveHubColors.dangerBg)
            .padding(horizontal = Spacing.s3, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.Top,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_octagon_alert,
            contentDescription = null,
            tint = DiveHubColors.danger,
            modifier = Modifier
                .padding(top = 1.dp * fontScale)
                .size(DialogNoticeIconSize * fontScale),
        )
        Text(
            message,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Assertive },
            style = DialogErrorStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DialogPreview() {
    DiveHubTheme(darkTheme = false) {
        Dialog(
            title = "Delete this dive?",
            body = "The dive and its profile are removed from this device and from your account. This cannot be undone.",
            onDismissRequest = {},
            dismissText = "Cancel",
            confirmText = "Delete dive",
            onConfirm = {},
            confirmVariant = ButtonVariant.Danger,
        )
    }
}
