package dev.divehub.android.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.divehub.android.R
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.SkeletonDelayMs
import dev.divehub.android.ui.components.rememberSkeletonAlpha
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** The bar's height from the kit sheet (components.md row 3). */
private val TopBarHeight = 56.dp

/** A top-bar action's target; the Lucide glyph is 24 dp inside it. */
private val TopBarActionSize = 48.dp

/** Focus ring: 2 dp `focus` at a 2 dp offset around a target, as on the kit sheet and the bottom bar. */
private val TopBarFocusInset = 2.dp
private val TopBarFocusWidth = 2.dp

/** A title's skeleton bar, sized in the final title's line box so the bar never changes the bar's height. */
private val TitleSkeletonWidth = 120.dp

/** The bar's test tag. */
internal const val TopBarTag = "top_bar"

/**
 * The stacked title reserves two lines at 150 % and above. A Dive's title is either "Dive 42" or its start date, and the
 * date wraps to two lines at 200 % on every phone width (the German one too at 150 % on a narrow phone). Reserving the
 * wrapped height while the data is still arriving keeps the bar from growing when the title lands; a one-line title
 * simply has room for a line under it (FAH-415).
 */
private const val StackedTitleLines = 2

/** The skeleton's handle for the arrival test; the bar itself stays decorative for TalkBack. */
internal const val TopBarTitleSkeletonTag = "top_bar_title_skeleton"

/** The stacked bar's icon row, so a test can check that an empty state's bar ends with it. */
internal const val TopBarStackedIconsTag = "top_bar_stacked_icons"

/**
 * The one app bar every screen draws (components.md row 3, K4): 56 dp on the frame background, no shadow, a 48 dp
 * back target with the Lucide chevron, the title in the kit's 20 sp / 500 style, and its trailing slots.
 *
 * A top-level place passes no [onBack] because the bottom bar is where it leaves; its subscreens are reached from its
 * own body, never from text buttons in the bar. [centerTitle] is for a screen whose title is the subject of the page
 * rather than a section label; the Dive page centres it between its leading back arrow and its trailing actions
 * (ADR 0018, 2026-11-20 amendment). [stackedTitle] moves that title to its own full-width row at 150 % and above,
 * left-aligned to the gutter, because a long title such as "Tauchgang 42" no longer fits between the icons at 200 %
 * and would otherwise break inside a word.
 *
 * [onMenu] is the kit's trailing ⋮ action slot (48 dp, `muted`, named "More actions"): the screen opens its bottom
 * sheet there (owner decision 2026-12-19: menus are bottom sheets, not dropdowns). [avatar] is the trailing account
 * slot around the 34 dp avatar; the sheet content for both belongs to the screen tickets. [backInteractionSource] and
 * [menuInteractionSource] carry the two actions' pressed and focus state. [titleModifier] carries a screen's own
 * semantics on the title, such as the heading role.
 *
 * [loading] keeps the title's slot in the final layout while the data is still arriving: a skeleton bar in the title's
 * measured line box, after ADR 0064's 150 ms, so neither the bar's height nor its arrival moves the page (FAH-366
 * critique).
 */
@Composable
fun DiveHubTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    backInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onMenu: (() -> Unit)? = null,
    menuInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    avatar: (@Composable () -> Unit)? = null,
    centerTitle: Boolean = false,
    stackedTitle: Boolean = false,
    loading: Boolean = false,
    titleModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val stacked = stackedTitle && LocalDensity.current.fontScale >= LargeTextFontScale
    Box(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        if (stacked) {
            StackedTopBar(
                title = title,
                onBack = onBack,
                backInteractionSource = backInteractionSource,
                onMenu = onMenu,
                menuInteractionSource = menuInteractionSource,
                avatar = avatar,
                loading = loading,
                titleModifier = titleModifier,
                actions = actions,
            )
        } else {
            SingleRowTopBar(
                title = title,
                onBack = onBack,
                backInteractionSource = backInteractionSource,
                onMenu = onMenu,
                menuInteractionSource = menuInteractionSource,
                avatar = avatar,
                centerTitle = centerTitle,
                loading = loading,
                titleModifier = titleModifier,
                actions = actions,
            )
        }
    }
}

@Composable
private fun SingleRowTopBar(
    title: String,
    onBack: (() -> Unit)?,
    backInteractionSource: MutableInteractionSource,
    onMenu: (() -> Unit)?,
    menuInteractionSource: MutableInteractionSource,
    avatar: (@Composable () -> Unit)?,
    centerTitle: Boolean,
    loading: Boolean,
    titleModifier: Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val lineBox = titleLineHeight()
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TopBarHeight)
            .testTag(TopBarTag),
        content = {
            Box {
                if (onBack != null) {
                    TopBarActionButton(
                        icon = R.drawable.ic_chevron_left,
                        label = stringResource(R.string.back),
                        tint = textColor,
                        interactions = backInteractionSource,
                        onClick = onBack,
                    )
                }
            }
            Box {
                if (loading) {
                    TitleSkeleton(lineBox = lineBox, lines = 1)
                } else {
                    Text(
                        title,
                        modifier = titleModifier,
                        style = DiveHubText.topBarTitle,
                        color = textColor,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
                if (avatar != null) {
                    Spacer(Modifier.width(Spacing.s1))
                    avatar()
                }
                if (onMenu != null) {
                    Spacer(Modifier.width(Spacing.s1))
                    TopBarActionButton(
                        icon = R.drawable.ic_ellipsis_vertical,
                        label = stringResource(R.string.more_actions),
                        tint = muted,
                        interactions = menuInteractionSource,
                        onClick = onMenu,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val leading = measurables[0].measure(
            constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val trailing = measurables[2].measure(
            constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val width = constraints.maxWidth
        val startPad = if (leading.width > 0) Spacing.s1.roundToPx() else Spacing.s4.roundToPx()
        val endPad = if (trailing.width > 0) Spacing.s1.roundToPx() else Spacing.s4.roundToPx()
        val gap = Spacing.s1.roundToPx()
        val leadingEnd = if (leading.width > 0) startPad + leading.width + gap else startPad
        val trailingStart = if (trailing.width > 0) width - endPad - trailing.width - gap else width - endPad
        val bandWidth = (trailingStart - leadingEnd).coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(
            Constraints(minWidth = 0, maxWidth = bandWidth, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val rowHeight = maxOf(TopBarHeight.roundToPx(), leading.height, trailing.height, titlePlaceable.height)
        val titleX = if (centerTitle) {
            val centered = ((width - titlePlaceable.width) / 2f).roundToInt()
            centered.coerceIn(leadingEnd, maxOf(leadingEnd, trailingStart - titlePlaceable.width))
        } else {
            leadingEnd
        }
        layout(width, rowHeight) {
            leading.place(startPad, (rowHeight - leading.height) / 2)
            titlePlaceable.place(titleX, (rowHeight - titlePlaceable.height) / 2)
            trailing.place(width - endPad - trailing.width, (rowHeight - trailing.height) / 2)
        }
    }
}

@Composable
private fun StackedTopBar(
    title: String,
    onBack: (() -> Unit)?,
    backInteractionSource: MutableInteractionSource,
    onMenu: (() -> Unit)?,
    menuInteractionSource: MutableInteractionSource,
    avatar: (@Composable () -> Unit)?,
    loading: Boolean,
    titleModifier: Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val lineBox = titleLineHeight()
    Column(Modifier.fillMaxWidth().testTag(TopBarTag)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = TopBarHeight)
                .testTag(TopBarStackedIconsTag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(if (onBack != null) Spacing.s1 else Spacing.s4))
            if (onBack != null) {
                TopBarActionButton(
                    icon = R.drawable.ic_chevron_left,
                    label = stringResource(R.string.back),
                    tint = textColor,
                    interactions = backInteractionSource,
                    onClick = onBack,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
                if (avatar != null) {
                    Spacer(Modifier.width(Spacing.s1))
                    avatar()
                }
                if (onMenu != null) {
                    Spacer(Modifier.width(Spacing.s1))
                    TopBarActionButton(
                        icon = R.drawable.ic_ellipsis_vertical,
                        label = stringResource(R.string.more_actions),
                        tint = muted,
                        interactions = menuInteractionSource,
                        onClick = onMenu,
                    )
                }
            }
            // Match the single-row bar's inset so the stacked icons are not edge-to-edge against the guttered title
            // below (FAH-506 critique).
            Spacer(Modifier.width(Spacing.s1))
        }
        // An error or offline empty state has no title to reserve: the bar ends with its icon row instead of
        // standing on a blank two-line slot (FAH-427).
        if (loading || title.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.s4, vertical = Spacing.s2)) {
                if (loading) {
                    TitleSkeleton(lineBox = lineBox, lines = StackedTitleLines)
                } else {
                    // The slot keeps the wrapped height while the title settles, so a one-line title never shrinks
                    // the bar and a wrapped one never grows it (FAH-415). Centre the title and the skeleton in that
                    // slot so an unused line reads as padding (FAH-427).
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = lineBox * StackedTitleLines),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            title,
                            modifier = titleModifier.fillMaxWidth(),
                            style = DiveHubText.topBarTitle,
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}

/** A top-bar icon control: a 48 dp target with a circular ripple and the kit's 2 dp focus ring. */
@Composable
private fun TopBarActionButton(
    @DrawableRes icon: Int,
    label: String,
    tint: Color,
    interactions: MutableInteractionSource,
    onClick: () -> Unit,
) {
    val sourceFocused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    val focusColor = DiveHubColors.focus
    val pressColor = DiveHubColors.press
    Box(
        modifier = Modifier
            .size(TopBarActionSize)
            .onFocusChanged { nativeFocused = it.isFocused }
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label }
            .drawBehind {
                if (pressed) {
                    drawCircle(color = pressColor)
                }
                if (focused) {
                    val stroke = TopBarFocusWidth.toPx()
                    val inset = TopBarFocusInset.toPx()
                    drawCircle(
                        color = focusColor,
                        radius = size.minDimension / 2f + inset + stroke / 2f,
                        style = Stroke(width = stroke),
                    )
                }
            }
            .clip(CircleShape)
            .indication(interactions, ripple()),
        contentAlignment = Alignment.Center,
    ) {
        DiveHubIcon(icon = icon, contentDescription = null, tint = tint)
    }
}

/** The title style's measured line box (font padding included), the unit a title's slot is reserved in. */
@Composable
private fun titleLineHeight(): Dp {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    return remember(measurer, density) {
        with(density) { measurer.measure(" ", style = DiveHubText.topBarTitle).size.height.toDp() }
    }
}

/**
 * The title's placeholder: it holds [lines] of the final title's measured line box, stays blank for ADR 0064's
 * 150 ms, then shows the skeleton bar in the first line. Measuring the box rather than using the type scale's line
 * height keeps the stacked top bar from growing when the real title arrives (FAH-403, FAH-415).
 */
@Composable
private fun TitleSkeleton(lineBox: Dp, lines: Int) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SkeletonDelayMs)
        visible = true
    }
    Box(
        Modifier.width(TitleSkeletonWidth).heightIn(min = lineBox * lines),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (visible) {
            SkeletonBar(
                Modifier
                    .fillMaxWidth()
                    .testTag(TopBarTitleSkeletonTag),
                height = lineBox,
                alpha = rememberSkeletonAlpha("top bar title"),
            )
        }
    }
}
