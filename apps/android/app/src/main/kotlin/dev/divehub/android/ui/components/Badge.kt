package dev.divehub.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.divehub.android.ui.DiveHubColors
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.DiveHubTheme
import dev.divehub.android.ui.Spacing

/** The badge tones from the kit (components.md row 14): a short state, never the accent. */
enum class BadgeTone { Neutral, Success, Danger }

private val BadgeIcon = 12.dp
private val BadgeIconGap = 4.dp
private val BadgeText = DiveHubText.metaStrong.copy(fontSize = 11.sp, lineHeight = 16.sp)

/**
 * The kit's badge (components.md row 14): a short state in a pill, 1 px `line` and `muted` text when neutral, or a
 * calm success/danger tint; never the accent. 11 sp / 500 with an optional 12 dp Lucide icon before the text (the kit
 * sheet's "OK" check). Decoration only: the text is the state.
 */
@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.Neutral,
    @DrawableRes icon: Int? = null,
) {
    val line = DiveHubColors.border
    val container = when (tone) {
        BadgeTone.Neutral -> Color.Transparent
        BadgeTone.Success -> DiveHubColors.successSoft
        BadgeTone.Danger -> DiveHubColors.dangerBg
    }
    val content = when (tone) {
        BadgeTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        BadgeTone.Success -> DiveHubColors.good
        BadgeTone.Danger -> DiveHubColors.danger
    }
    val shape = CircleShape
    Row(
        modifier = modifier
            .background(container, shape)
            .then(if (tone == BadgeTone.Neutral) Modifier.border(1.dp, line, shape) else Modifier)
            .padding(horizontal = Spacing.s2, vertical = 1.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(BadgeIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            DiveHubIcon(
                icon = it,
                contentDescription = null,
                modifier = Modifier.size(BadgeIcon),
                tint = content,
            )
        }
        Text(text, style = BadgeText, color = content)
    }
}

@Preview(showBackground = true)
@Composable
private fun BadgePreview() {
    DiveHubTheme {
        Row(
            Modifier.padding(Spacing.s4),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Badge("New")
            Badge("Saved", tone = BadgeTone.Success)
            Badge("Failed", tone = BadgeTone.Danger)
        }
    }
}
