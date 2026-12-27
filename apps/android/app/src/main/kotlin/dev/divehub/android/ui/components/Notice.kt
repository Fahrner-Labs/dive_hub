package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.spokenPpo2

/** The four notice levels of DESIGN.md, "Status colours and notices". */
enum class NoticeLevel {
    Info,
    Good,
    Warning,
    Danger,
}

private val NoticeIcon = 20.dp
private val NoticeIconMax = 28.dp
private val NoticeVerticalPadding = 10.dp
private val NoticeTitleGap = 2.dp
private val NoticeFooterGap = 6.dp
private val NoticeActionTopGap = Spacing.s1
// The frame's ~24 dp between labels is 16 dp between the flush targets plus the quiet action's 4 dp ring either side.
private val NoticeActionGap = Spacing.s4
private val NoticeBodyStyle: TextStyle = DiveHubText.body.copy(
    lineBreak = LineBreak.Paragraph,
    hyphens = Hyphens.Auto,
)

/** The kit notice's icon size: 20 dp, scaling with the font scale up to 28 dp at large text. */
@Composable
internal fun noticeIconSize(): Dp {
    val fontScale = LocalDensity.current.fontScale
    return NoticeIcon * fontScale.coerceIn(1f, NoticeIconMax.value / NoticeIcon.value)
}

/**
 * The kit's notice (components.md row 10): a 12 dp box with padding 10 × 12, a 20 dp icon whose shape differs per
 * level (circle-i, circle-check, triangle, octagon-!) and scales with the font scale up to 28 dp, a tone colour and
 * its matching background. The text stays in
 * the body colour, so the content is never colour alone. Warning and danger take their stronger loud fill when
 * [loud] marks the screen's one loud element.
 *
 * The live role belongs only to notices that appear or change while the User is on the page, after a user action or a
 * data change: pass [announce] for a planner result, a form error or a changed sync state, and leave it off for a
 * notice that was already there when the page loaded. Danger is an assertive alert; the other levels are polite status
 * messages. [title] and [action] follow the approved frames:
 * a short tone-coloured lead line and a quiet action at the end of the row; the icon scales with the font scale up to
 * 28 dp so it stays beside a large first line. [footer] sits under the text inside the notice's filled column, for a
 * quiet sentence or a small retry below the body (Home's Next step and refresh notices, F3). [actions] sits under
 * the body as one row of quiet actions, flush on the text column edge with the frame's gap between labels, wrapping to
 * a second line only when they do not fit the width (the blocked-camera notice, F7). [noHyphenation] lists user-entered
 * names inside [text] (gear names, places) that must not be hyphenated; they may still wrap at their spaces.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Notice(
    text: String,
    level: NoticeLevel = NoticeLevel.Info,
    modifier: Modifier = Modifier,
    title: String? = null,
    loud: Boolean = false,
    announce: Boolean = false,
    action: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    @DrawableRes icon: Int? = null,
    noHyphenation: List<String> = emptyList(),
) {
    val background = when (level) {
        NoticeLevel.Info -> DiveHubColors.infoBg
        NoticeLevel.Good -> DiveHubColors.goodBg
        NoticeLevel.Warning -> if (loud) DiveHubColors.warnBgLoud else DiveHubColors.warnBg
        NoticeLevel.Danger -> if (loud) DiveHubColors.dangerBgLoud else DiveHubColors.dangerBg
    }
    val tone = when (level) {
        NoticeLevel.Info -> DiveHubColors.info
        NoticeLevel.Good -> DiveHubColors.good
        NoticeLevel.Warning -> DiveHubColors.warn
        NoticeLevel.Danger -> DiveHubColors.danger
    }
    val iconRes = icon ?: when (level) {
        NoticeLevel.Info -> R.drawable.ic_info
        NoticeLevel.Good -> R.drawable.ic_circle_check
        NoticeLevel.Warning -> R.drawable.ic_triangle_alert
        NoticeLevel.Danger -> R.drawable.ic_octagon_alert
    }
    val iconSize = noticeIconSize()
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.box))
            .background(background)
            .padding(horizontal = Spacing.s3, vertical = NoticeVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = if (action != null) Alignment.CenterVertically else Alignment.Top,
    ) {
        DiveHubIcon(
            icon = iconRes,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = tone,
        )
        Column(Modifier.weight(1f)) {
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    if (announce) setLiveRegion(level)
                },
            ) {
                title?.let {
                    Text(spokenPpo2(it), style = DiveHubText.bodyStrong, color = tone)
                    if (text.isNotEmpty()) Spacer(Modifier.height(NoticeTitleGap))
                }
                if (text.isNotEmpty()) {
                    Text(
                        spokenPpo2(withoutHyphenation(text, noHyphenation)),
                        modifier = if (noHyphenation.isEmpty()) {
                            Modifier
                        } else {
                            // The soft hyphens are invisible; the node's text stays the plain sentence.
                            Modifier.semantics { this.text = spokenPpo2(text) }
                        },
                        style = NoticeBodyStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                    )
                }
            }
            footer?.let {
                Spacer(Modifier.height(NoticeFooterGap))
                it()
            }
            actions?.let {
                Spacer(Modifier.height(NoticeActionTopGap))
                CompositionLocalProvider(
                    LocalQuietActionAlignment provides Alignment.CenterStart,
                    LocalButtonStartEdge provides true,
                    LocalQuietActionFlush provides true,
                ) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NoticeActionGap),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
                    ) {
                        it()
                    }
                }
            }
        }
        action?.invoke()
    }
}

/**
 * [text] with a soft hyphen (U+00AD) after each word of each of [names]. A word that carries its own soft hyphen is
 * hyphenated only there, never by the language's patterns, so the body's `Hyphens.Auto` cannot break inside a
 * user-entered name (a brand like "Scubapro"); the name still wraps at its spaces. The soft hyphen ends the word, so a
 * break there would be a break at the word's end. Our own words around it keep their hyphenation points.
 */
internal fun withoutHyphenation(text: String, names: List<String>): String =
    names.filter { it.isNotBlank() }.fold(text) { acc, name ->
        acc.replace(name, name.split(" ").joinToString(" ") { it + "\u00AD" })
    }

internal fun SemanticsPropertyReceiver.setLiveRegion(level: NoticeLevel) {
    liveRegion = if (level == NoticeLevel.Danger) LiveRegionMode.Assertive else LiveRegionMode.Polite
}
