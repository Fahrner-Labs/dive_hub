package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Spacing

/**
 * Why a screen is empty and the way on (components.md row 17): an optional title in [DiveHubText.bodyStrong] with
 * heading semantics, the reason in [DiveHubText.body] muted and the action below it, all starting on the same edge as
 * the kit sheet's empty block. The button's visible start edge (its rectangle, or a quiet action's label) shares that
 * edge; its 48 dp target and focus ring extend into the block's gutter. A long action label wraps and grows the
 * button instead of clipping. The action is required because an empty state has no dead end; the caller supplies the
 * one kit [Button] so its role (a primary button or a quiet one) is the caller's choice.
 *
 * The kit sheet draws the block at a compact 17 sp / 500 title over 14 sp body; on the Android scale that maps to
 * [DiveHubText.bodyStrong] and [DiveHubText.body], with [Spacing.s2] between the lines and before the button. A
 * standalone page keeps the spec's [Spacing.s5] horizontal and [Spacing.s7] vertical block padding.
 */
@Composable
fun EmptyState(
    message: String,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s5, vertical = Spacing.s7),
        horizontalAlignment = Alignment.Start,
    ) {
        title?.let {
            Text(
                it,
                modifier = Modifier.semantics { heading() },
                style = DiveHubText.bodyStrong,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(Spacing.s2))
        }
        Text(
            message,
            style = DiveHubText.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(Spacing.s2))
        CompositionLocalProvider(
            LocalButtonStartEdge provides true,
            LocalQuietActionAlignment provides Alignment.CenterStart,
        ) {
            action()
        }
    }
}

/**
 * The compact in-tile empty block (components.md row 17): a title in [DiveHubText.bodyStrong] with heading semantics,
 * a muted message and an optional action. The action may be omitted when the approved frame draws no button and the
 * message names the way on (A-19 `nothing`); otherwise the caller supplies the one kit [Button].
 */
@Composable
fun EmptyTile(title: String, message: String, action: (@Composable () -> Unit)? = null) {
    Tile {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Text(
                title,
                modifier = Modifier.semantics { heading() },
                style = DiveHubText.bodyStrong,
            )
            Text(
                message,
                style = DiveHubText.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (action != null) {
                CompositionLocalProvider(
                    LocalButtonStartEdge provides true,
                    LocalQuietActionAlignment provides Alignment.CenterStart,
                ) {
                    action()
                }
            }
        }
    }
}
