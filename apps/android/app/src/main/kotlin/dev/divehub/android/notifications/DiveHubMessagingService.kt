package dev.divehub.android.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dev.divehub.android.DiveHubApplication

/**
 * FCM's entry point when the app is in the background (ADR 0085). Data messages are hints only; the work that fetches
 * and decides whether to notify runs in [PushWorker], because the OS may stop this service as soon as the callback
 * returns. A refreshed token goes to the shell at once and to the worker for a durable retry.
 */
class DiveHubMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val hint = PushHint.from(message.data) ?: return
        PushWorker.enqueueHint(this, hint.id)
    }

    override fun onNewToken(token: String) {
        // The immediate event records the refresh and tries the register; the worker repeats it if the process dies
        // before the loop finishes (the server upserts by token, so the second attempt is harmless).
        container()?.push?.onNewToken(token)
        PushWorker.enqueueRegister(this, token)
    }

    private fun container() = (application as? DiveHubApplication)?.container
}
