package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val BottomSheetRowHeight = 48.dp
private val BottomSheetRowGap = 14.dp
private val BottomSheetRowIcon = 22.dp
private val BottomSheetRowSubtitleGap = 2.dp
private val BottomSheetHandleWidth = 36.dp
private val BottomSheetHandleHeight = 4.dp
private val BottomSheetHandleBottomGap = 10.dp
private val SheetSearchAvatar = 34.dp
private val SheetSearchRowMinHeight = 56.dp

private val BottomSheetRowStyle: TextStyle = DiveHubText.body.copy(fontSize = 15.sp, lineHeight = 20.sp)

/** The loading skeleton's node, so tests can tell the shown rows from the hidden waiting slot. */
internal const val BottomSheetSkeletonTag = "bottom_sheet_skeleton"

/**
 * The kit bottom sheet (components.md row 9): 16 dp top corners on the sheet tone, a 36 × 4 dp drag handle, 24 dp
 * side padding and 48 dp rows, over a scrim. [loading] replaces the content with two skeleton rows and names the
 * busy state for TalkBack; the sheet never flashes placeholder digits or "Loading…" text on screen. The rows wait
 * 150 ms and stay at least 400 ms once shown, like [Skeleton]. The content slot carries either action rows, the
 * search field's status line and way on, or the account menu's header and rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet)
    val skeletonVisible = rememberSkeletonVisible(loading)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = DiveHubColors.scrim,
        dragHandle = { BottomSheetHandle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.s5, end = Spacing.s5, bottom = Spacing.s5),
        ) {
            when {
                skeletonVisible -> BottomSheetSkeleton()
                loading -> BottomSheetSkeletonWaiting()
                else -> content()
            }
        }
    }
}

/**
 * One 48 dp row of a sheet: an optional 22 dp leading icon, a label and an optional [subtitle] supporting line under
 * it, the whole row one button target with the kit press overlay and 2 dp focus ring. [iconGap] and [verticalPadding]
 * keep the account menu's 16 dp gap and 6 dp row padding while the default action rows stay at 14 dp and no padding.
 */
@Composable
fun BottomSheetRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    subtitle: String? = null,
    iconGap: Dp = BottomSheetRowGap,
    verticalPadding: Dp = 0.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else DiveHubColors.disabledFg
    val iconColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else DiveHubColors.disabledFg
    val pressFocus = rememberPressFocus(interactionSource, enabled, PressFocusStyle.Row)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = BottomSheetRowHeight)
            .then(pressFocus.focus)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .then(pressFocus.draw)
            .padding(vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(iconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            DiveHubIcon(
                icon = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(BottomSheetRowIcon),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(text, style = BottomSheetRowStyle, color = contentColor)
            subtitle?.let {
                Spacer(Modifier.height(BottomSheetRowSubtitleGap))
                Text(
                    it,
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The search sheet's loading rows (F4): two 34 dp avatar circles and lines, with a hidden busy label for TalkBack.
 * The search sheet shows these after the 150 ms delay and for the 400 ms minimum once shown, like [Skeleton].
 */
@Composable
fun SheetSearchSkeleton(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading)
    val alpha = rememberSkeletonAlpha("sheet search")
    Column(
        modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        listOf(0.55f, 0.40f).forEach { fraction ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = SheetSearchRowMinHeight),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(SheetSearchAvatar)
                        .alpha(alpha)
                        .clip(CircleShape)
                        .background(DiveHubColors.skeleton),
                )
                Column(Modifier.weight(1f)) {
                    SkeletonBar(Modifier.fillMaxWidth(fraction), alpha = alpha)
                }
            }
        }
    }
}

@Composable
private fun BottomSheetHandle() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = Spacing.s2, bottom = BottomSheetHandleBottomGap),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(BottomSheetHandleWidth, BottomSheetHandleHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.outline),
        )
    }
}

@Composable
private fun BottomSheetSkeleton() {
    BottomSheetSkeletonRows(
        alpha = rememberSkeletonAlpha("bottom sheet"),
        modifier = Modifier.testTag(BottomSheetSkeletonTag),
    )
}

@Composable
private fun BottomSheetSkeletonWaiting() {
    BottomSheetSkeletonRows(alpha = 0f, modifier = Modifier)
}

@Composable
private fun BottomSheetSkeletonRows(alpha: Float, modifier: Modifier) {
    val label = stringResource(R.string.loading)
    val barHeight = with(LocalDensity.current) { BottomSheetRowStyle.fontSize.toDp() }
    Column(
        modifier.semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
    ) {
        listOf(0.6f, 0.45f).forEach { fraction ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = BottomSheetRowHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                SkeletonBar(
                    Modifier.fillMaxWidth(fraction),
                    height = barHeight,
                    alpha = alpha,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomSheetPreview() {
    DiveHubTheme(darkTheme = false) {
        BottomSheet(onDismissRequest = {}) {
            BottomSheetRow("Add photo", onClick = {}, icon = R.drawable.ic_plus)
            BottomSheetRow("Edit dive", onClick = {}, icon = R.drawable.ic_pencil)
            BottomSheetRow("Export profile", onClick = {}, icon = R.drawable.ic_download)
            SheetSearchSkeleton()
        }
    }
}
