package dev.divehub.android.notifications

import android.content.Context
import android.os.Build
import dev.divehub.shared.DiveHubException
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.NoAnswerException
import dev.divehub.shared.SessionRepository
import dev.divehub.shared.diagnostics.DiagnosticCapture
import dev.divehub.shared.diagnostics.DiagnosticLevel
import dev.divehub.shared.push.PushDiagnostics
import dev.divehub.shared.push.PushEffect
import dev.divehub.shared.push.PushEffectRunner
import dev.divehub.shared.push.PushEvent
import dev.divehub.shared.push.PushEventLoop
import dev.divehub.shared.push.PushFailure
import dev.divehub.shared.push.PushModel
import dev.divehub.shared.push.PushRegistration
import dev.divehub.shared.push.PushStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow

/**
 * The thin Android shell around the shared push event loop (ADR 0085, ADR 0073). It only reads the platform
 * (notification permission, SDK level, Firebase answers, SharedPreferences, the HTTP registration) and runs the
 * [PushEffect]s the reducer asks for; every lifecycle decision and every status write is the loop's.
 *
 * Callers keep their old entry points. The ones that must wait for their whole effect tree (session end before the
 * token is cleared, configure-before-sync, the FCM token worker) go through [PushEventLoop.handle]; everything else is
 * fire-and-forget through [PushEventLoop.post].
 */
internal class PushController(
    private val context: Context,
    private val session: SessionRepository,
    private val registration: PushRegistration,
    private val firebase: PushFirebase,
    private val preferences: PushPreferences,
    private val notifications: DiveNotifications,
    private val diagnostics: DiagnosticCapture,
    private val enabled: Boolean,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val loaded = preferences.load()
    private val loop = PushEventLoop(
        PushEffectRunner { effect, state -> runEffect(effect, state) },
        scope,
        initial = loaded,
    )

    /** What Settings → Debug shows; only the loop writes it (K2). */
    val status: StateFlow<PushStatus> = loop.status

    /** True while the shell should show POST_NOTIFICATIONS; the loop raises and clears it. */
    val permissionRequest: StateFlow<Boolean> = loop.permissionRequest

    init {
        if (enabled) {
            // Restore the persisted model (including a pending unregister) and let the reducer decide what to retry.
            loop.post(PushEvent.Start(loaded, permissionGranted = notificationsAllowed(context), runtimePrompt = runtimePrompt()))
        }
    }

    /** The instance URL is known but nothing waits on it: queue the config fetch. */
    fun onInstanceKnown(instanceUrl: String) {
        if (enabled) loop.post(PushEvent.Configure(instanceUrl))
    }

    /** The starting sync's configure: wait until the config fetch and everything it starts are done. */
    suspend fun configure(instanceUrl: String) {
        if (enabled) loop.handle(PushEvent.Configure(instanceUrl))
    }

    /** The first sync of a session finished; queue the permission/registration decision. */
    fun onInitialSyncFinished() {
        if (enabled) {
            loop.post(
                PushEvent.InitialSyncFinished(permissionGranted = notificationsAllowed(context), runtimePrompt = runtimePrompt()),
            )
        }
    }

    /** The User answered the runtime prompt. */
    fun onPermissionResult(granted: Boolean) {
        if (enabled) loop.post(PushEvent.PermissionResult(granted))
    }

    /** Session end: finish the unregister before the caller clears the session token. */
    suspend fun unregister() {
        if (enabled) loop.handle(PushEvent.SessionEnding)
    }

    /** The session has ended; nothing may register afterwards. */
    fun onSignedOut() {
        if (enabled) loop.post(PushEvent.SignedOut)
    }

    /** FCM rotated the token: record the refresh and re-register (or retire the row without the permission). */
    fun onNewToken(token: String) {
        if (enabled) loop.post(PushEvent.TokenRefreshed(token, permissionGranted = notificationsAllowed(context)))
    }

    /** The FCM worker's register-now: wait until the registration attempt is done. */
    suspend fun registerNow(token: String? = null) {
        if (enabled) {
            loop.handle(
                PushEvent.RegisterRequested(token, permissionGranted = notificationsAllowed(context)),
            )
        }
    }

    /** Run one reducer effect on the platform and turn its answer into the event the reducer expects. */
    private suspend fun runEffect(effect: PushEffect, state: PushModel): PushEvent? = when (effect) {
        PushEffect.FetchConfig -> fetchConfig(state)
        PushEffect.InitService -> startService()
        PushEffect.ResetService -> {
            firebase.reset()
            null
        }
        PushEffect.GetToken -> token()
        is PushEffect.RegisterToken -> register(effect.token, state)
        is PushEffect.UnregisterDevice -> unregisterDevice(effect.deviceId, state)
        PushEffect.AskPermission -> null
        PushEffect.SaveState -> {
            preferences.save(state)
            null
        }
        PushEffect.ClearState -> {
            preferences.clear()
            null
        }
        PushEffect.CancelNotifications -> {
            notifications.cancelAll()
            null
        }
        is PushEffect.Record -> {
            record(effect.code, effect.fields)
            null
        }
    }

    private suspend fun fetchConfig(state: PushModel): PushEvent {
        pointAt(state)
        return try {
            val config = registration.androidConfig()
            if (config == null) PushEvent.PushOff else PushEvent.ConfigFetched(config)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            PushEvent.ConfigFailed(failureOf(error))
        }
    }

    private fun startService(): PushEvent? = when (val start = firebase.initialize()) {
        FirebaseStart.Ready -> PushEvent.ServiceStarted
        FirebaseStart.NoPlayServices -> PushEvent.ServiceUnsupported
        FirebaseStart.NoConfig -> null
        is FirebaseStart.Failed -> PushEvent.ServiceFailed(PushFailure.of(start.errorClass, start.message))
    }

    private suspend fun token(): PushEvent = when (val result = firebase.token()) {
        is TokenResult.Acquired -> PushEvent.TokenGot(result.token)
        TokenResult.NotReady -> PushEvent.TokenFailed(PushFailure.of(PushDiagnostics.FIREBASE_NOT_READY))
        is TokenResult.Failed -> PushEvent.TokenFailed(PushFailure.of(result.errorClass, result.message))
    }

    private suspend fun register(token: String, state: PushModel): PushEvent {
        pointAt(state)
        return try {
            val device = registration.register(token)
            PushEvent.Registered(device.id, device.lastSeenAt)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            PushEvent.RegisterFailed(failureOf(error))
        }
    }

    private suspend fun unregisterDevice(deviceId: String, state: PushModel): PushEvent {
        pointAt(state)
        return try {
            // The shared registration already treats a 404 as done; anything else carries its HTTP status.
            registration.unregister(deviceId)
            PushEvent.Unregistered
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            PushEvent.UnregisterFailed((error as? DiveHubException)?.status)
        }
    }

    private fun pointAt(state: PushModel) {
        state.instanceUrl?.let { session.client.baseUrl = it }
    }

    /** Turn a reducer diagnostic into the buffer entry: the code stays, the shell owns message text and scrubbing. */
    private fun record(code: String, fields: Map<String, String>) {
        diagnostics.record(
            DiagnosticLevel.WARN,
            code,
            diagnosticMessage(code, fields),
            fields.mapValues { (_, value) -> scrub(value) },
        )
    }

    /** The message for a reducer code; every token-shaped run is masked before the buffer sees it. */
    private fun diagnosticMessage(code: String, fields: Map<String, String>): String = scrub(
        when (code) {
            PushDiagnostics.CONFIG_OK -> "Push config fetched"
            PushDiagnostics.CONFIG_OFF -> "This Dive Hub has push off"
            PushDiagnostics.CONFIG_FAILED -> "Push config request failed" + reasonSuffix(fields)
            PushDiagnostics.UNSUPPORTED -> "Google Play services is missing"
            PushDiagnostics.SERVICE_OK -> "Firebase initialized"
            PushDiagnostics.SERVICE_FAILED -> "Firebase initialization failed" + reasonSuffix(fields)
            PushDiagnostics.TOKEN_OK -> "FCM token acquired"
            PushDiagnostics.TOKEN_FAILED -> "FCM token request failed" + reasonSuffix(fields)
            PushDiagnostics.TOKEN_REFRESH -> "FCM token refreshed"
            PushDiagnostics.REGISTER_OK -> "Push device registered"
            PushDiagnostics.REGISTER_FAILED -> "Push registration failed" + reasonSuffix(fields)
            PushDiagnostics.UNREGISTER_FAILED -> "Push unregister failed" + statusSuffix(fields)
            else -> code
        },
    )

    private fun reasonSuffix(fields: Map<String, String>): String =
        fields["error"]?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()

    private fun statusSuffix(fields: Map<String, String>): String =
        fields["status"]?.takeIf { it.isNotBlank() }?.let { " (HTTP $it)" }.orEmpty()

    /** The raw reason for diagnostics and its typed kind for the status row; never a server message and never a token. */
    private fun failureOf(error: Exception): PushFailure {
        val reason = when (error) {
            is DiveHubException -> error.code
            is NoAnswerException -> ErrorCodes.NO_ANSWER
            else -> error.javaClass.simpleName
        }
        return PushFailure.of(reason)
    }

    /** A token-shaped run in an error text is evidence of a leak, not information: mask it before the buffer sees it. */
    private fun scrub(text: String): String = LONG_VALUE.replace(text, REDACTED)

    private fun runtimePrompt(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    private companion object {
        const val REDACTED = "***"
        val LONG_VALUE = Regex("""[A-Za-z0-9_\-:.]{60,}""")
    }
}
