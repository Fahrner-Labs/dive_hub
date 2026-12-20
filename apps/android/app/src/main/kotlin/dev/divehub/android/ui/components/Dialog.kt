package dev.divehub.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog as PlatformDialog
import androidx.compose.ui.window.DialogProperties
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val DialogHorizontalMargin = 14.dp
private val DialogNoticeIconSize = 20.dp

private val DialogTitleStyle: TextStyle = DiveHubText.bodyStrong.copy(fontSize = 18.sp, lineHeight = 24.sp)
private val DialogBodyStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 21.sp)
private val DialogErrorStyle: TextStyle = DiveHubText.body.copy(fontSize = 13.sp, lineHeight = 18.sp)

/**
 * The kit dialog (components.md row 8): 16 dp corners, 24 dp padding, a scrim and the screen behind it blocked, a
 * title, body copy and end-aligned actions — a quiet cancel and the confirming button, which is [ButtonVariant.Danger]
 * for a destructive action. The confirm keeps its label and size while it is pending, shows the spinner at the start,
 * and the cancel and the scrim are inert until it ends. A failed confirm keeps the error in the dialog as a live
 * danger notice.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Dialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    body: String? = null,
    dismissText: String? = null,
    confirmVariant: ButtonVariant = ButtonVariant.Primary,
    confirmEnabled: Boolean = true,
    confirmPending: Boolean = false,
    confirmPendingText: String? = null,
    error: String? = null,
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
                    .padding(horizontal = DialogHorizontalMargin)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .shadow(elevation = 12.dp, shape = shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(Spacing.s5),
                verticalArrangement = Arrangement.spacedBy(Spacing.s3),
            ) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    style = DialogTitleStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (body != null) {
                    Text(
                        body,
                        style = DialogBodyStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content?.invoke(this)
                if (error != null) {
                    DialogDangerNotice(error)
                }
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.s1),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    if (dismissText != null) {
                        Button(
                            text = dismissText,
                            onClick = dismiss,
                            variant = ButtonVariant.Quiet,
                            enabled = !confirmPending,
                        )
                    }
                    val label = if (confirmPending) confirmPendingText ?: confirmText else confirmText
                    Button(
                        text = label,
                        onClick = onConfirm,
                        variant = confirmVariant,
                        enabled = confirmEnabled,
                        pending = confirmPending,
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogDangerNotice(message: String) {
    val shape = RoundedCornerShape(Radius.box)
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
                .padding(top = 1.dp)
                .size(DialogNoticeIconSize),
        )
        Text(
            message,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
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
