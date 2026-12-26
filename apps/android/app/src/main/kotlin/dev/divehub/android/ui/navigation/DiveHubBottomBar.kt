package dev.divehub.android.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.Radius

/** The bar's fixed height, including its top hairline (components.md row 4: 72 dp). */
private val BottomBarHeight = 72.dp
private val BottomBarLine = 1.dp
private val BottomBarTopPadding = 8.dp
private val BottomBarBottomPadding = 10.dp
private val BottomBarSidePadding = 4.dp
private val BottomBarItemSidePadding = 2.dp
private val BottomBarIconLabelGap = 3.dp
private val BottomBarIconSize = 22.dp
private val BottomBarFocusInset = 6.dp
private val BottomBarFocusVerticalInset = 3.dp
private val BottomBarFocusWidth = 2.dp
private const val BottomBarLabelMaxScale = 1.2f
private val BottomBarCountHeight = 18.dp
private val BottomBarCountMinWidth = 18.dp
private val BottomBarCountSidePadding = 5.dp
private val BottomBarCountLeft = 14.dp
private val BottomBarCountTop = (-5).dp
private const val BottomBarCountMax = 9

/** The bar's 11 sp label; the system font scales it only up to 1.2× so a long name never breaks the bar. */
private val BottomBarLabel = DiveHubText.meta.copy(
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.Normal,
)

private val BottomBarLabelSelected = BottomBarLabel.copy(fontWeight = FontWeight.SemiBold)

/** The bar's count text: `metaStrong` at 11 sp / 500, tabular figures; the scale cap is applied around it. */
private val BottomBarCountStyle = DiveHubText.metaStrong.copy(
    fontSize = 11.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
)

/** The signed-in shell's bottom-bar places (ADR 0079 D2); dive detail is not one of them. */
internal enum class AppTab(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    /** A shorter label for the bar when the full [title] does not fit at 320 dp and 2.0×; [title] stays for TalkBack. */
    @param:StringRes val barLabel: Int? = null,
) {
    Home(R.string.home_title, R.drawable.ic_house),
    Logbook(R.string.logbook_title, R.drawable.ic_book),
    Plan(R.string.tools_title, R.drawable.ic_wrench),
    Places(R.string.places_title, R.drawable.ic_map_pin),
    Gear(R.string.gear_title, R.drawable.ic_backpack, R.string.gear_bar_label),
}

/** One destination in [DiveHubBottomBar]; the bar is built for five and ships only the places that exist (Q10). */
internal data class BottomBarItem(
    @param:DrawableRes val icon: Int,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
    val interactionSource: MutableInteractionSource? = null,
    val contentDescription: String? = null,
    val count: Int? = null,
)

/**
 * The custom bottom bar for the signed-in top-level places (components.md row 4): flat at the bottom edge on `card`
 * with a 1 dp `line` on top, no pill. The current item carries `text` and weight 600; the others `muted`. It pads for
 * the system navigation bars itself so the app draws edge-to-edge.
 */
@Composable
internal fun DiveHubBottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    gearDueCount: Int? = null,
) {
    val items = AppTab.entries.map { tab ->
        val title = stringResource(tab.title)
        val count = if (tab == AppTab.Gear) gearDueCount?.takeIf { it > 0 } else null
        BottomBarItem(
            icon = tab.icon,
            label = stringResource(tab.barLabel ?: tab.title),
            selected = tab == selected,
            onClick = { onSelect(tab) },
            contentDescription = when {
                count != null -> pluralStringResource(R.plurals.gear_bar_due_description, count, title, count)
                tab.barLabel != null -> title
                else -> null
            },
            count = count,
        )
    }
    DiveHubBottomBar(items = items, modifier = modifier)
}

@Composable
internal fun DiveHubBottomBar(
    items: List<BottomBarItem>,
    modifier: Modifier = Modifier,
) {
    val labelScale = LocalDensity.current.fontScale.coerceAtMost(BottomBarLabelMaxScale)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = BottomBarLine, color = DiveHubColors.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BottomBarHeight - BottomBarLine)
                .padding(
                    start = BottomBarSidePadding,
                    end = BottomBarSidePadding,
                    top = BottomBarTopPadding,
                    bottom = BottomBarBottomPadding,
                ),
        ) {
            items.forEach { item ->
                BottomBarDestination(item = item, labelScale = labelScale)
            }
        }
    }
}

@Composable
private fun RowScope.BottomBarDestination(item: BottomBarItem, labelScale: Float) {
    val contentColor = if (item.selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val focusColor = DiveHubColors.focus
    val shape = RoundedCornerShape(Radius.control)
    val defaultInteractions = remember { MutableInteractionSource() }
    val interactions = item.interactionSource ?: defaultInteractions
    val sourceFocused by interactions.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    val density = LocalDensity.current
    val description = item.contentDescription
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(shape)
            .onFocusChanged { nativeFocused = it.isFocused }
            .selectable(
                selected = item.selected,
                interactionSource = interactions,
                role = Role.Tab,
                onClick = item.onClick,
            )
            .then(
                if (description != null) {
                    Modifier.semantics(mergeDescendants = true) { this.contentDescription = description }
                } else {
                    Modifier
                },
            )
            .drawBehind {
                if (focused) {
                    val insetX = BottomBarFocusInset.toPx()
                    val insetY = BottomBarFocusVerticalInset.toPx()
                    val stroke = BottomBarFocusWidth.toPx()
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(insetX, insetY),
                        size = Size(size.width - insetX * 2, size.height - insetY * 2),
                        cornerRadius = CornerRadius(Radius.control.toPx()),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .padding(horizontal = BottomBarItemSidePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(BottomBarIconSize)) {
            DiveHubIcon(
                icon = item.icon,
                modifier = Modifier.size(BottomBarIconSize),
                tint = contentColor,
            )
            val count = item.count?.takeIf { it > 0 }
            if (count != null) {
                BottomBarCount(
                    text = if (count > BottomBarCountMax) "$BottomBarCountMax+" else count.toString(),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = BottomBarCountLeft, y = BottomBarCountTop),
                )
            }
        }
        Spacer(Modifier.height(BottomBarIconLabelGap))
        CompositionLocalProvider(LocalDensity provides Density(density.density, labelScale)) {
            Text(
                text = item.label,
                style = if (item.selected) BottomBarLabelSelected else BottomBarLabel,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The Gear item's decorative due count (A-07, FAH-959): 18 dp tall, at least 18 dp wide, ink fill, text capped at 1.2×. */
@Composable
private fun BottomBarCount(text: String, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val scale = density.fontScale.coerceAtMost(BottomBarLabelMaxScale)
    val style = BottomBarCountStyle.copy(lineHeight = (BottomBarCountHeight.value / scale).sp)
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
        Box(
            modifier = modifier
                .height(BottomBarCountHeight)
                .widthIn(min = BottomBarCountMinWidth)
                .clip(CircleShape)
                .background(DiveHubColors.ink)
                .padding(horizontal = BottomBarCountSidePadding)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = style,
                color = DiveHubColors.onInk,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
        }
    }
}
