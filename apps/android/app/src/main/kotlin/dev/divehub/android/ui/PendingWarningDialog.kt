package dev.divehub.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import dev.divehub.android.R
import dev.divehub.android.ui.components.Button
import dev.divehub.android.ui.components.ButtonVariant
import dev.divehub.android.ui.components.Dialog
import dev.divehub.android.ui.components.Notice
import dev.divehub.android.ui.components.NoticeLevel

private val PendingBodyStyle: TextStyle = DiveHubText.body.copy(fontSize = 14.sp, lineHeight = 21.sp)

/** A session change that would discard queued writes: it waits for an explicit decision (ADR 0084 D8). */
sealed interface PendingChangeWarning {
    /** Sign-out or *Change instance* with [count] entries waiting; [changeInstance] picks the wording and the target. */
    data class SignOut(
        val count: Long,
        val changeInstance: Boolean,
        val syncing: Boolean = false,
        val stillWaiting: Boolean = false,
    ) : PendingChangeWarning

    /** Signing in as another User would discard the previous User's queued writes. */
    data class SignIn(val count: Long, val email: String) : PendingChangeWarning
}

/**
 * The blocking warning of D8 in the kit `Dialog` (F6): "N changes haven't synced", with *Sync now* as the one loud
 * button, *Discard and sign out* as a secondary button and a quiet *Cancel* stacked under it. Signing in as another
 * account has no safe way forward, so its confirm is the Danger button beside a quiet Cancel.
 */
@Composable
fun PendingWarningDialog(
    warning: PendingChangeWarning,
    onSyncNow: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    when (warning) {
        is PendingChangeWarning.SignOut -> SignOutWarningDialog(warning, onSyncNow, onDiscard, onCancel)
        is PendingChangeWarning.SignIn -> SignInWarningDialog(warning, onDiscard, onCancel)
    }
}

@Composable
private fun SignOutWarningDialog(
    warning: PendingChangeWarning.SignOut,
    onSyncNow: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    val count = warning.count.toInt()
    val syncing = warning.syncing
    Dialog(
        title = pluralStringResource(R.plurals.pending_changes_block_sign_out, count, warning.count),
        body = if (warning.changeInstance) {
            pluralStringResource(R.plurals.pending_change_instance_body, count, warning.count)
        } else {
            pluralStringResource(R.plurals.pending_sign_out_body, count, warning.count)
        },
        onDismissRequest = onCancel,
        confirmPending = syncing,
    ) {
        if (warning.stillWaiting) {
            Notice(
                text = stringResource(R.string.pending_still_waiting),
                level = NoticeLevel.Warning,
                announce = true,
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Button(
                text = stringResource(
                    if (syncing) R.string.settings_syncing else R.string.settings_sync_now,
                ),
                onClick = onSyncNow,
                modifier = Modifier.fillMaxWidth(),
                enabled = !syncing,
                pending = syncing,
            )
            Button(
                text = stringResource(
                    if (warning.changeInstance) {
                        R.string.pending_discard_change_instance
                    } else {
                        R.string.pending_discard_sign_out
                    },
                ),
                onClick = onDiscard,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Secondary,
                enabled = !syncing,
            )
            Button(
                text = stringResource(R.string.settings_cancel),
                onClick = onCancel,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                variant = ButtonVariant.Quiet,
                enabled = !syncing,
            )
            if (syncing) {
                Text(
                    stringResource(R.string.pending_syncing_wait),
                    modifier = Modifier.fillMaxWidth(),
                    style = DiveHubText.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SignInWarningDialog(
    warning: PendingChangeWarning.SignIn,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    val count = warning.count.toInt()
    val context = LocalContext.current
    val emailColor = MaterialTheme.colorScheme.onSurface
    val body = buildAnnotatedString {
        val raw = context.getString(R.string.pending_sign_in_body, warning.email)
        val email = warning.email
        val start = if (email.isEmpty()) -1 else raw.indexOf(email)
        if (start < 0) {
            append(raw)
        } else {
            append(raw.substring(0, start))
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = emailColor)) {
                append(email)
            }
            append(raw.substring(start + email.length))
        }
    }
    Dialog(
        title = pluralStringResource(R.plurals.pending_sign_in_title, count, warning.count),
        onDismissRequest = onCancel,
        dismissText = stringResource(R.string.settings_cancel),
        confirmText = stringResource(R.string.pending_discard_sign_in),
        onConfirm = onDiscard,
        confirmVariant = ButtonVariant.Danger,
    ) {
        Text(
            body,
            style = PendingBodyStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
