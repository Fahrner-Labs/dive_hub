package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

private val RowMinHeight = 48.dp

private val LeadIconSize = 22.dp
private val ChevronSize = 18.dp
private val PressInsetX = 6.dp
private val PressInsetY = 2.dp
private val FocusStroke = 2.dp
private val FocusOffset = 2.dp
private val SkeletonSecondLine = 8.dp
private val SkeletonLineBarHeight = 10.dp
private val SkeletonFigureWidth = 48.dp
private const val CentredLineLimit = 2

/** A row title breaks at a hyphenation point (a soft hyphen in the string) rather than mid-word at large text. */
private val RowTitleStyle: TextStyle = DiveHubText.label.copy(hyphens = Hyphens.Auto)
// German supporting text breaks at a syllable with a hyphen, as in Notice and Dialog.
private val RowSupportingStyle: TextStyle = DiveHubText.meta.copy(lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto)

internal const val SettingsRowLeadIconTag = "settings_row_lead_icon"
internal const val SettingsRowSkeletonIconTag = "settings_row_skeleton_icon"

/**
 * The shared list-row frame (components.md row 12): 12 dp vertical padding, a 48 dp minimum target, the optional 1 px
 * `line` above it for rows after the first inside a [Tile], and the press and focus states. A row with [onClick] is
 * one button target; [enabled] false keeps the disabled semantics and ignores taps. [FactRow] and [ListRowError] use
 * the same frame without a row-wide click.
 */
@Composable
internal fun ListRowFrame(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    showTopDivider: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val sourceFocused by interactionSource.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = enabled && (sourceFocused || nativeFocused)
    val clickAction = onClick
    val active = clickAction != null && enabled
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    val lineColor = DiveHubColors.border
    val clickableModifier = if (clickAction != null) {
        Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = clickAction,
            )
            .semantics(mergeDescendants = true) {}
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    Box(
        modifier
            .fillMaxWidth()
            .onFocusChanged { nativeFocused = it.isFocused }
            .then(clickableModifier)
            .drawBehind {
                if (showTopDivider) {
                    val y = 0.5.dp.toPx()
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                if (pressed && active) {
                    val insetX = PressInsetX.toPx()
                    val insetY = PressInsetY.toPx()
                    drawRoundRect(
                        color = pressColor,
                        topLeft = Offset(-insetX, insetY),
                        size = Size(size.width + insetX * 2, (size.height - insetY * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(Radius.control.toPx(), Radius.control.toPx()),
                    )
                }
                if (focused) {
                    // The ring sits outside the row, like Button's: it never paints over the first or last glyph.
                    val stroke = FocusStroke.toPx()
                    val center = FocusOffset.toPx() + stroke / 2f
                    val radius = Radius.control.toPx() + center
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-center, -center),
                        size = Size(size.width + center * 2, size.height + center * 2),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .defaultMinSize(minHeight = RowMinHeight)
            .padding(vertical = Spacing.s3),
    ) {
        content()
    }
}

/**
 * A settings row (components.md row 12): a 22 dp muted leading icon, the title and its subtitle, an optional 18 dp
 * muted chevron that opens the next place, an optional [content] status slot under the subtitle (the connection
 * state or a syncing spinner) and an optional [trailing] action at the end of the row. A group is one [SettingsTile]
 * with a heading above it. Disabled rows keep the `dis-fg` tone at 4.5:1 and show [disabledReason] as their
 * supporting text instead of an action (Q7); [dimmed] dims the row independently of [enabled] for a busy target. A
 * row without [onClick] is plain content, not a button. When the text column reaches three lines, the lead icon
 * moves beside the title, centred on the title's first line; rows of one or two lines keep it centred.
 */
@Composable
fun SettingsRow(
    title: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    dimmed: Boolean = !enabled,
    disabledReason: String? = null,
    showChevron: Boolean = enabled,
    showTopDivider: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    trailing: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val titleColor = if (dimmed) DiveHubColors.disabledFg else MaterialTheme.colorScheme.onSurface
    val iconTint = if (dimmed) DiveHubColors.disabledFg else MaterialTheme.colorScheme.onSurfaceVariant
    val supporting = if (enabled) subtitle else disabledReason ?: subtitle
    val density = LocalDensity.current
    val roundingMarginPx = with(density) { 1.dp.toPx() }
    var titleLineHeightPx by remember { mutableStateOf(0f) }
    var titleFirstLineCentrePx by remember { mutableStateOf(0f) }
    var textHeightPx by remember { mutableStateOf(0) }
    val iconBesideTitle = titleLineHeightPx > 0f &&
        textHeightPx > titleLineHeightPx * CentredLineLimit + roundingMarginPx
    val titleFirstLineHeight = with(density) { (titleFirstLineCentrePx * 2f).toDp() }
    ListRowFrame(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        showTopDivider = showTopDivider,
        interactionSource = interactionSource,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                if (iconBesideTitle) {
                    Box(
                        Modifier
                            .align(Alignment.Top)
                            .width(LeadIconSize)
                            .height(titleFirstLineHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        DiveHubIcon(
                            it,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier
                                .requiredSize(LeadIconSize)
                                .testTag(SettingsRowLeadIconTag),
                        )
                    }
                } else {
                    DiveHubIcon(
                        it,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .size(LeadIconSize)
                            .testTag(SettingsRowLeadIconTag)
                            .align(Alignment.CenterVertically),
                    )
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .onSizeChanged { textHeightPx = it.height },
            ) {
                Text(
                    title,
                    style = RowTitleStyle,
                    color = titleColor,
                    onTextLayout = { layout ->
                        if (layout.lineCount > 0) {
                            titleLineHeightPx = layout.getLineBottom(0) - layout.getLineTop(0)
                            titleFirstLineCentrePx = (layout.getLineTop(0) + layout.getLineBottom(0)) / 2f
                        }
                    },
                )
                supporting?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        it,
                        style = RowSupportingStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content?.invoke(this)
            }
            trailing?.invoke()
            if (showChevron) {
                DiveHubIcon(
                    R.drawable.ic_chevron_right,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(ChevronSize),
                )
            }
        }
    }
}

/**
 * The grouped settings tile (components.md row 5 and 12): the [Tile] look with the F2 frames' compact 2 dp top and
 * bottom inset around its [SettingsRow]s, which draw their own 1 px hairlines. It carries the surface so screens do
 * not repeat the shadow, radius and inset.
 */
@Composable
fun SettingsTile(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    TileSurface(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Spacing.s4, vertical = 2.dp),
        verticalArrangement = Arrangement.Top,
        content = content,
    )
}

/** One skeleton row in a list tile: a title and supporting line, and a short figure at the end. Decoration only. */
@Composable
fun ListRowSkeleton(
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = false,
    alpha: Float = 1f,
) {
    ListRowFrame(modifier = modifier, showTopDivider = showTopDivider) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                SkeletonBar(Modifier.fillMaxWidth(0.6f), alpha = alpha)
                Spacer(Modifier.height(Spacing.s1))
                SkeletonBar(Modifier.fillMaxWidth(0.38f), height = SkeletonSecondLine, alpha = alpha)
            }
            SkeletonBar(Modifier.width(SkeletonFigureWidth), alpha = alpha)
        }
    }
}

/**
 * The skeleton of a three-line [SettingsRow] (title, subtitle, content line): the lead [icon] top-aligned and centred
 * on the title's first line, and each bar as tall as its text line, so the loaded row takes the same space and nothing
 * shifts when it arrives (FAH-988). [contentGap] is the loaded row's gap above its content line. Decoration only.
 */
@Composable
fun SettingsRowSkeleton(
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = false,
    contentGap: Dp = 0.dp,
) {
    val density = LocalDensity.current
    var titleLinePx by remember { mutableStateOf(0) }
    ListRowFrame(modifier = modifier, showTopDivider = showTopDivider) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.Top,
        ) {
            icon?.let {
                Box(
                    Modifier.width(LeadIconSize).height(with(density) { titleLinePx.toDp() }),
                    contentAlignment = Alignment.Center,
                ) {
                    DiveHubIcon(
                        it,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.requiredSize(LeadIconSize).testTag(SettingsRowSkeletonIconTag),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                SkeletonTextLine(DiveHubText.label, 0.62f, Modifier.onSizeChanged { titleLinePx = it.height })
                Spacer(Modifier.height(2.dp))
                SkeletonTextLine(DiveHubText.meta, 0.38f)
                Spacer(Modifier.height(contentGap))
                SkeletonTextLine(DiveHubText.meta, 0.28f)
            }
        }
    }
}

/** One bar standing in for a line of [style] text; an invisible line of that style gives it the real line's height. */
@Composable
internal fun SkeletonTextLine(
    style: TextStyle,
    fraction: Float,
    modifier: Modifier = Modifier,
    barHeight: Dp = SkeletonLineBarHeight,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Text("\u00A0", style = style, modifier = Modifier.alpha(0f).clearAndSetSemantics {})
        SkeletonBar(Modifier.fillMaxWidth(fraction), height = barHeight)
    }
}

/**
 * A paragraph of [style] text as grey bars, one per line (FAH-995): an invisible [sample] of the real text at the real
 * width says how many lines it wraps to, so the placeholder is as tall as the loaded paragraph at any font scale and
 * in any language. The last line's bar is short. Decoration only.
 */
@Composable
internal fun SkeletonTextBlock(style: TextStyle, sample: String, modifier: Modifier = Modifier) {
    var lines by remember { mutableStateOf(1) }
    Box(modifier.fillMaxWidth()) {
        Text(
            sample,
            style = style,
            modifier = Modifier.alpha(0f).clearAndSetSemantics {},
            onTextLayout = { lines = it.lineCount },
        )
        Column(Modifier.matchParentSize()) {
            repeat(lines) { line ->
                SkeletonTextLine(style, if (line == lines - 1 && lines > 1) 0.4f else 1f)
            }
        }
    }
}

/**
 * The inline error row of a list tile: a danger icon, what failed, and the quiet retry button. It is announced when it
 * appears (role alert) and never replaces the whole tile.
 */
@Composable
fun ListRowError(
    message: String,
    retry: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = false,
) {
    ListRowFrame(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive },
        showTopDivider = showTopDivider,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiveHubIcon(
                R.drawable.ic_circle_alert,
                contentDescription = null,
                tint = DiveHubColors.danger,
                modifier = Modifier.size(LeadIconSize),
            )
            Text(
                message,
                modifier = Modifier.weight(1f),
                style = DiveHubText.label,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Button(retry, onRetry, variant = ButtonVariant.Quiet)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsRowPreview() {
    DiveHubTheme {
        SettingsTile {
            SettingsRow(
                title = "Language",
                subtitle = "English",
                icon = R.drawable.ic_globe,
                onClick = {},
            )
        }
    }
}
