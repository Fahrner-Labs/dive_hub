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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.components.Avatar
import dev.divehub.android.ui.components.AvatarButton
import dev.divehub.android.ui.components.BottomSheet
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.Dialog
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.components.SkeletonBar
import dev.divehub.android.ui.components.SkeletonDelayMs
import dev.divehub.android.ui.components.rememberSkeletonAlpha
import dev.divehub.shared.logbook.initials
import kotlinx.coroutines.delay

/** The bar's height from the kit sheet (components.md row 3). */
private val TopBarHeight = 56.dp

/** A top-bar action's target; the Lucide glyph is 24 dp inside it. */
private val TopBarActionSize = 48.dp

private val AccountAvatarTarget = 48.dp
private val AccountAvatarSize = 34.dp
private val AccountAvatarIcon = 18.dp
private val AccountRowIcon = 22.dp
private val AccountHeaderAvatarGap = 14.dp
private val AccountHeaderBottom = 12.dp
private val AccountHeaderGap = 4.dp
private val AccountRowGap = 16.dp
private val AccountRowPadding = 6.dp
private val AccountPressInsetX = 12.dp
private val AccountPressInsetY = 2.dp
private val AccountFocusWidth = 2.dp
private val AccountFocusOffset = 2.dp
private const val AccountNameLine = 20

private val AccountNameStyle: TextStyle = DiveHubText.body.copy(
    fontSize = 15.sp,
    lineHeight = AccountNameLine.sp,
    fontWeight = FontWeight.Medium,
)

private val AccountRowStyle: TextStyle = DiveHubText.body.copy(fontSize = 15.sp, lineHeight = AccountNameLine.sp)

/** The account menu the signed-in top-level top bars open (F2, A-09), provided by the shell. */
data class AccountMenuModel(
    val name: String? = null,
    val email: String? = null,
    val instanceUrl: String? = null,
    val pendingChanges: Int = 0,
    val onOpenSettings: () -> Unit = {},
    val onSignOut: () -> Unit = {},
)

val LocalAccountMenu = staticCompositionLocalOf<AccountMenuModel?> { null }

/** The account menu sheet's test tag. */
internal const val AccountMenuSheetTag = "account_menu_sheet"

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
 * own body, never from text buttons in the bar. The title stays left-aligned after the back target and before the
 * trailing slots (owner decision 2026-12-22). [stackedTitle] moves that title to its own full-width row at 150 % and
 * above, left-aligned to the gutter, because a long title such as "Tauchgang 42" no longer fits between the icons at
 * 200 % and would otherwise break inside a word.
 *
 * [onMenu] is the kit's trailing ⋮ action slot (48 dp, `muted`, named "More actions"): the screen opens its bottom
 * sheet there (owner decision 2026-12-19: menus are bottom sheets, not dropdowns). [avatar] is the trailing account
 * slot around the 34 dp avatar; on a top-level bar (no back target) with [LocalAccountMenu] provided, the bar supplies
 * the account avatar and the account menu sheet itself (F2, A-09). [backInteractionSource] and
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
    stackedTitle: Boolean = false,
    loading: Boolean = false,
    titleModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val stacked = stackedTitle && LocalDensity.current.fontScale >= LargeTextFontScale
    val account = LocalAccountMenu.current
    val topLevelAccount = if (avatar == null && onBack == null) account else null
    var accountOpen by rememberSaveable { mutableStateOf(false) }
    var confirmingSignOut by rememberSaveable { mutableStateOf(false) }
    val trailingAvatar: (@Composable () -> Unit)? = avatar ?: topLevelAccount?.let { model ->
        { AccountAvatarButton(account = model, onClick = { accountOpen = true }) }
    }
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
                avatar = trailingAvatar,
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
                avatar = trailingAvatar,
                loading = loading,
                titleModifier = titleModifier,
                actions = actions,
            )
        }
    }
    if (topLevelAccount != null) {
        if (accountOpen) {
            AccountMenuSheet(
                account = topLevelAccount,
                onDismissRequest = { accountOpen = false },
                onOpenSettings = {
                    accountOpen = false
                    topLevelAccount.onOpenSettings()
                },
                onSignOut = {
                    accountOpen = false
                    confirmingSignOut = true
                },
            )
        }
        if (confirmingSignOut) {
            Dialog(
                title = stringResource(R.string.settings_sign_out_title),
                body = stringResource(R.string.settings_sign_out_body),
                onDismissRequest = { confirmingSignOut = false },
                dismissText = stringResource(R.string.settings_cancel),
                confirmText = stringResource(R.string.sign_out),
                onConfirm = {
                    confirmingSignOut = false
                    topLevelAccount.onSignOut()
                },
                confirmVariant = ButtonVariant.Danger,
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
    loading: Boolean,
    titleModifier: Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    val textColor = MaterialTheme.colorScheme.onBackground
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
            TopBarTrailingSlots(
                actions = actions,
                avatar = avatar,
                onMenu = onMenu,
                menuInteractionSource = menuInteractionSource,
            )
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
        val gap = Spacing.s2.roundToPx()
        val leadingEnd = if (leading.width > 0) startPad + leading.width + gap else startPad
        val trailingStart = if (trailing.width > 0) width - endPad - trailing.width - gap else width - endPad
        val bandWidth = (trailingStart - leadingEnd).coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(
            Constraints(minWidth = 0, maxWidth = bandWidth, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val rowHeight = maxOf(TopBarHeight.roundToPx(), leading.height, trailing.height, titlePlaceable.height)
        layout(width, rowHeight) {
            leading.place(startPad, (rowHeight - leading.height) / 2)
            titlePlaceable.place(leadingEnd, (rowHeight - titlePlaceable.height) / 2)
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
            TopBarTrailingSlots(
                actions = actions,
                avatar = avatar,
                onMenu = onMenu,
                menuInteractionSource = menuInteractionSource,
            )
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

/** The trailing action, avatar and ⋮ slots shared by the single-row and stacked bars. */
@Composable
private fun TopBarTrailingSlots(
    actions: @Composable RowScope.() -> Unit,
    avatar: (@Composable () -> Unit)?,
    onMenu: (() -> Unit)?,
    menuInteractionSource: MutableInteractionSource,
) {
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                interactions = menuInteractionSource,
                onClick = onMenu,
            )
        }
    }
}

/**
 * A top-bar icon control: a 48 dp target with a circular ripple, press overlay and the kit's 2 dp focus ring.
 * Disabled keeps the target and names [stateText] as its TalkBack state.
 */
@Composable
internal fun TopBarActionButton(
    @DrawableRes icon: Int,
    label: String,
    tint: Color,
    interactions: MutableInteractionSource,
    onClick: () -> Unit,
    enabled: Boolean = true,
    stateText: String? = null,
) {
    val sourceFocused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = enabled && (sourceFocused || nativeFocused)
    val focusColor = DiveHubColors.focus
    val pressColor = DiveHubColors.press
    val iconTint = if (enabled) tint else DiveHubColors.disabledFg
    Box(
        modifier = Modifier
            .size(TopBarActionSize)
            .onFocusChanged { nativeFocused = it.isFocused }
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                if (stateText != null) stateDescription = stateText
            }
            .drawBehind {
                if (pressed && enabled) {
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
        DiveHubIcon(icon = icon, contentDescription = null, tint = iconTint)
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


/** The F2 avatar target (A-09): the kit AvatarButton, or a `user` icon when the account has no name. */
@Composable
private fun AccountAvatarButton(account: AccountMenuModel, onClick: () -> Unit) {
    val label = stringResource(R.string.account_menu_title)
    val displayName = account.name?.takeIf { it.isNotBlank() }
    val avatarInitials = displayName?.let { initials(it) }
    if (!avatarInitials.isNullOrBlank()) {
        AvatarButton(initials = avatarInitials, contentDescription = label, onClick = onClick)
        return
    }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val sourceFocused by interactions.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    Box(
        modifier = Modifier
            .size(AccountAvatarTarget)
            .onFocusChanged { nativeFocused = it.isFocused }
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = label }
            .drawBehind {
                val radius = size.minDimension / 2f
                if (pressed) drawCircle(color = pressColor, radius = radius)
                if (focused) {
                    val stroke = AccountFocusWidth.toPx()
                    drawCircle(
                        color = focusColor,
                        radius = radius - AccountFocusOffset.toPx() - stroke / 2f,
                        style = Stroke(width = stroke),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(AccountAvatarSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, DiveHubColors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            DiveHubIcon(
                icon = R.drawable.ic_user,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AccountAvatarIcon),
            )
        }
    }
}

/** The account menu inside the kit BottomSheet (A-09): header block, Settings and Sign out. */
@Composable
internal fun AccountMenuSheet(
    account: AccountMenuModel,
    onDismissRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    BottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.testTag(AccountMenuSheetTag),
    ) {
        AccountMenuHeader(account)
        AccountMenuRow(
            icon = R.drawable.ic_settings,
            text = stringResource(R.string.settings_title),
            onClick = onOpenSettings,
        )
        AccountMenuRow(
            icon = R.drawable.ic_log_out,
            text = stringResource(R.string.sign_out),
            onClick = onSignOut,
            subtitle = if (account.pendingChanges > 0) {
                pluralStringResource(
                    R.plurals.account_menu_pending_changes,
                    account.pendingChanges,
                    account.pendingChanges,
                )
            } else {
                null
            },
        )
    }
}

@Composable
private fun AccountMenuHeader(account: AccountMenuModel) {
    val displayName = account.name?.takeIf { it.isNotBlank() }
    val email = account.email?.takeIf { it.isNotBlank() }
    val avatarInitials = displayName?.let { initials(it) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = AccountRowPadding, bottom = AccountHeaderBottom),
            horizontalArrangement = Arrangement.spacedBy(AccountHeaderAvatarGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!avatarInitials.isNullOrBlank()) {
                Avatar(initials = avatarInitials)
            } else {
                AccountAvatarIconCircle()
            }
            Column(Modifier.weight(1f)) {
                val firstLine = displayName ?: email.orEmpty()
                if (firstLine.isNotEmpty()) {
                    Text(
                        firstLine,
                        style = AccountNameStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (displayName != null && email != null) {
                    Text(
                        email,
                        style = DiveHubText.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                account.instanceUrl?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it,
                        style = DiveHubText.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DiveHubColors.border),
        )
        Spacer(Modifier.height(AccountHeaderGap))
    }
}

@Composable
private fun AccountAvatarIconCircle() {
    Box(
        Modifier
            .size(AccountAvatarSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(1.dp, DiveHubColors.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        DiveHubIcon(
            icon = R.drawable.ic_user,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AccountAvatarIcon),
        )
    }
}

@Composable
private fun AccountMenuRow(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val sourceFocused by interactions.collectIsFocusedAsState()
    var nativeFocused by remember { mutableStateOf(false) }
    val focused = sourceFocused || nativeFocused
    val pressColor = DiveHubColors.press
    val focusColor = DiveHubColors.focus
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged { nativeFocused = it.isFocused }
            .clickable(
                interactionSource = interactions,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                val radius = Radius.control.toPx()
                if (pressed) {
                    val insetX = AccountPressInsetX.toPx()
                    val insetY = AccountPressInsetY.toPx()
                    drawRoundRect(
                        color = pressColor,
                        topLeft = Offset(-insetX, insetY),
                        size = Size(size.width + insetX * 2, (size.height - insetY * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
                if (focused) {
                    val stroke = AccountFocusWidth.toPx()
                    val center = AccountFocusOffset.toPx() + stroke / 2f
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-center, -center),
                        size = Size(size.width + center * 2, size.height + center * 2),
                        cornerRadius = CornerRadius(radius + center, radius + center),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .padding(vertical = AccountRowPadding),
        horizontalArrangement = Arrangement.spacedBy(AccountRowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiveHubIcon(
            icon = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AccountRowIcon),
        )
        Column(Modifier.weight(1f)) {
            Text(text, style = AccountRowStyle, color = MaterialTheme.colorScheme.onSurface)
            subtitle?.let {
                Spacer(Modifier.height(2.dp))
                Text(it, style = DiveHubText.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
