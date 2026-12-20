package dev.divehub.android.ui.writes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.divehub.android.R
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel

/**
 * The queue as a state on the screen, not a toast (client contract, Offline writes; ADR 0084 D4): "2 changes waiting
 * to sync", "1 change needs your decision" with *Review*, or "1 change couldn't be sent" with *Try again*. It sits
 * beside the sync line on the logbook and a Dive; an entry waiting for the User takes the warning tone and a failed
 * replay the danger tone.
 *
 * Nothing is drawn when the queue is empty or when the instance answered that it is pre-feed (`ReadOnly`): there is
 * no write surface to explain then, and D7 says hide it rather than disable it.
 */
@Composable
fun WriteQueueLine(modifier: Modifier = Modifier) {
    val state = LocalWrites.current
    val actions = LocalWritesActions.current
    if (!state.visible) return
    val (text, level) = when {
        state.conflicted > 0 -> pluralStringResource(
            R.plurals.pending_changes_need_decision,
            state.conflicted,
            state.conflicted,
        ) to NoticeLevel.Warning
        state.failed > 0 -> pluralStringResource(
            R.plurals.pending_changes_not_sent,
            state.failed,
            state.failed,
        ) to NoticeLevel.Danger
        state.pending > 0 -> pluralStringResource(
            R.plurals.pending_changes_waiting,
            state.pending,
            state.pending,
        ) to NoticeLevel.Info
        else -> pluralStringResource(
            R.plurals.write_notices,
            state.notices.size,
            state.notices.size,
        ) to NoticeLevel.Warning
    }
    val action = if (state.conflicted > 0) {
        stringResource(R.string.pending_changes_review) to actions.onReview
    } else {
        stringResource(R.string.pending_changes_view) to actions.onReview
    }
    Box(modifier.fillMaxWidth().padding(horizontal = Spacing.s4, vertical = Spacing.s2)) {
        val (label, onClick) = action
        Notice(
            text = text,
            level = level,
            announce = true,
            action = {
                Button(
                    label,
                    onClick = onClick,
                    enabled = !state.busy,
                    variant = ButtonVariant.Quiet,
                )
            },
        )
    }
}
