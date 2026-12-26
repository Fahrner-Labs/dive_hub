package dev.divehub.shared.push

import dev.divehub.api.models.ApiPushConfigGet200ResponseAndroid
import dev.divehub.shared.ErrorCodes
import kotlinx.serialization.Serializable

/**
 * The whole push lifecycle as data (ADR 0085): the instance's config, the row this install holds, the last token and
 * the persisted pending unregister, plus the read model Settings → Debug shows. [sessionActive] is the K2 guard: a
 * register result that arrives after sign-out must not turn back into `Registered`. [permissionGranted] lets the
 * pending-unregister retry resume a register once it completes, without waiting for another event.
 *
 * This is the reducer's state, not the platform's. Time never enters it here; an event carries any instant it needs.
 * The platform shell keeps a persisted copy through the [PushEffect.SaveState] and [PushEffect.ClearState] effects.
 * [config] is the public Firebase config the instance serves; a non-Android shell maps its own shape into it.
 */
@Serializable
data class PushModel(
    val instanceUrl: String? = null,
    val config: ApiPushConfigGet200ResponseAndroid? = null,
    val deviceId: String? = null,
    val lastSeenAt: String? = null,
    val lastToken: String? = null,
    val permissionAsked: Boolean = false,
    val permissionGranted: Boolean = false,
    val pendingUnregister: String? = null,
    val status: PushStatus = PushStatus(),
    val sessionActive: Boolean = true,
)

/** Everything the platform tells the reducer, platform-neutral so a future iOS shell feeds the same events. */
sealed interface PushEvent {
    /** Process start: the persisted model, the notification permission and whether Android 13+ can prompt at all. */
    data class Start(
        val loaded: PushModel,
        val permissionGranted: Boolean,
        val runtimePrompt: Boolean,
    ) : PushEvent

    /** The instance URL is known (first start or a restored session). */
    data class Configure(val instanceUrl: String) : PushEvent

    /** The first sync of a session finished; [runtimePrompt] is true only where the OS has a runtime permission. */
    data class InitialSyncFinished(val permissionGranted: Boolean, val runtimePrompt: Boolean) : PushEvent

    /** The User answered the notification permission prompt. */
    data class PermissionResult(val granted: Boolean) : PushEvent

    /** FCM rotated the token; [permissionGranted] lets the reducer decide between re-register and unregister. */
    data class TokenRefreshed(val token: String, val permissionGranted: Boolean) : PushEvent

    /** A caller asked to register now (the FCM worker); [token] is the worker's token when it has one. */
    data class RegisterRequested(val token: String?, val permissionGranted: Boolean) : PushEvent

    /** The session is ending; the row must be removed while its token still works. */
    data object SessionEnding : PushEvent

    /** The session has ended; nothing may register afterwards. */
    data object SignedOut : PushEvent

    /** The config request answered with this instance's public Firebase config. */
    data class ConfigFetched(val config: ApiPushConfigGet200ResponseAndroid) : PushEvent

    /** The instance has push off (an empty config or an older server's 404). */
    data object PushOff : PushEvent

    /** The config request failed; [failure] carries the raw reason for diagnostics, never a token. */
    data class ConfigFailed(val failure: PushFailure) : PushEvent

    /** Firebase is initialized for the stored config. */
    data object ServiceStarted : PushEvent

    /** The device has no Play services. */
    data object ServiceUnsupported : PushEvent

    /** Firebase initialization failed; [failure] carries its typed kind and raw reason. */
    data class ServiceFailed(val failure: PushFailure) : PushEvent

    /** FCM returned a token; it is kept in the model and never recorded. */
    data class TokenGot(val token: String) : PushEvent

    /** The token request failed; [failure] carries its typed kind and raw reason. */
    data class TokenFailed(val failure: PushFailure) : PushEvent

    /** The server registered the row and answered with its id and last seen instant. */
    data class Registered(val deviceId: String, val lastSeenAt: String) : PushEvent

    /** The server refused the registration; [failure] carries the raw reason for diagnostics. */
    data class RegisterFailed(val failure: PushFailure) : PushEvent

    /** The server removed the pending row (204, or a 404 the shell treats as done). */
    data object Unregistered : PushEvent

    /** The unregister failed; the HTTP status decides whether the pending row is done (204/404/401) or retried. */
    data class UnregisterFailed(val httpStatus: Int?) : PushEvent
}

/** What the shell must do for the reducer. Effects only describe intent; the platform supplies the execution. */
sealed interface PushEffect {
    /** `GET /api/push/config` for the current instance. */
    data object FetchConfig : PushEffect

    /** Initialize the runtime push service from the stored config. */
    data object InitService : PushEffect

    /** Forget the runtime push service (another instance or a push-off server). */
    data object ResetService : PushEffect

    /** Ask FCM for the current token. */
    data object GetToken : PushEffect

    /** `POST /api/devices` with this token. */
    data class RegisterToken(val token: String) : PushEffect

    /** `DELETE /api/devices/:id` for this row. */
    data class UnregisterDevice(val deviceId: String) : PushEffect

    /** Show the POST_NOTIFICATIONS runtime prompt. */
    data object AskPermission : PushEffect

    /** Persist the current [PushModel]. */
    data object SaveState : PushEffect

    /** Forget the persisted instance config and row (an instance switch). */
    data object ClearState : PushEffect

    /** Remove every local notification (sign-out). */
    data object CancelNotifications : PushEffect

    /** One diagnostics entry; message text and token scrubbing stay in the shell. */
    data class Record(val code: String, val fields: Map<String, String> = emptyMap()) : PushEffect
}

/** The reducer's answer: the next state and the effects, in the order the shell should run them. */
data class PushTransition(val state: PushModel, val effects: List<PushEffect>)

/** The diagnostic codes the reducer records. The shell turns a code into message text (ADR 0080). */
object PushDiagnostics {
    const val CONFIG_OK = "push_config_ok"
    const val CONFIG_OFF = "push_config_off"
    const val CONFIG_FAILED = "push_config_failed"
    const val UNSUPPORTED = "push_unsupported"
    const val SERVICE_OK = "push_service_ok"
    const val SERVICE_FAILED = "push_service_failed"
    const val TOKEN_OK = "push_token_ok"
    const val TOKEN_FAILED = "push_token_failed"
    const val TOKEN_REFRESH = "push_token_refresh"
    const val REGISTER_OK = "push_register_ok"
    const val REGISTER_FAILED = "push_register_failed"
    const val UNREGISTER_FAILED = "push_unregister_failed"

    /** The reason a bare token request carries when the runtime service is not ready. Kept from the old codes. */
    const val FIREBASE_NOT_READY = "firebase_not_ready"
}

/** What a push failure means to the person; Settings → Debug words it, raw codes stay in the diagnostics buffer. */
@Serializable
enum class PushFailureKind {
    Unknown,
    Offline,
    ServerError,
    SignInRequired,
    FirebaseUnavailable,
    ServiceUnavailable,
    FirebaseFailed,
}

/** A caught push failure: the raw [reason] for diagnostics and the [kind] the Debug row shows. */
data class PushFailure(val reason: String, val kind: PushFailureKind) {
    companion object {
        private const val FCM_SERVICE_NOT_AVAILABLE = "SERVICE_NOT_AVAILABLE"
        private val AUTH_CODES = setOf(
            ErrorCodes.INVALID_CREDENTIALS,
            ErrorCodes.TOO_MANY_ATTEMPTS,
            ErrorCodes.USER_DISABLED,
            ErrorCodes.SIGN_IN_REQUIRED,
            ErrorCodes.MISSING_TOKEN,
        )

        /** Classify a caught error where it happens, without leaking the raw code into the Debug row. */
        fun of(reason: String?, message: String? = null): PushFailure {
            val raw = reason.orEmpty()
            val detail = message.orEmpty()
            val kind = when {
                raw == ErrorCodes.NO_ANSWER -> PushFailureKind.Offline
                raw == ErrorCodes.SERVER_ERROR || raw.startsWith("http_") -> PushFailureKind.ServerError
                raw in AUTH_CODES -> PushFailureKind.SignInRequired
                raw == PushDiagnostics.FIREBASE_NOT_READY -> PushFailureKind.FirebaseUnavailable
                raw == FCM_SERVICE_NOT_AVAILABLE || detail.contains(FCM_SERVICE_NOT_AVAILABLE) ->
                    PushFailureKind.ServiceUnavailable
                raw.startsWith("Firebase") -> PushFailureKind.FirebaseFailed
                else -> PushFailureKind.Unknown
            }
            return PushFailure(raw, kind)
        }
    }
}

/**
 * The pure push lifecycle (ADR 0073): `(state, event) → (state, effects)`. No Android types, no I/O, no clock reads.
 * The serial event loop (a later ticket) holds the state, runs the effects and feeds the results back as events.
 *
 * The behaviour that changes from the old controller is K1–K4: a failed unregister is kept as a pending row and
 * retried on every handled event, a register result after sign-out cannot set `Registered`, every initial sync
 * re-registers, and push-off unregisters the row before forgetting it.
 */
object PushReducer {
    fun reduce(state: PushModel, event: PushEvent): PushTransition = when (event) {
        is PushEvent.Start -> start(event)
        is PushEvent.Configure -> configure(state, event.instanceUrl)
        is PushEvent.InitialSyncFinished -> afterInitialSync(state, event)
        is PushEvent.PermissionResult -> afterPermissionResult(state, event.granted)
        is PushEvent.TokenRefreshed -> afterTokenRefreshed(state, event)
        is PushEvent.RegisterRequested -> afterRegisterRequested(state, event)
        PushEvent.SessionEnding -> sessionEnding(state)
        PushEvent.SignedOut -> signedOut(state)
        is PushEvent.ConfigFetched -> configFetched(state, event.config)
        PushEvent.PushOff -> pushOff(state)
        is PushEvent.ConfigFailed -> configFailed(state, event.failure)
        PushEvent.ServiceStarted -> serviceStarted(state)
        // K2: a service result that lands after sign-out must not hide NotSignedIn.
        PushEvent.ServiceUnsupported -> if (!state.sessionActive) {
            PushTransition(state, emptyList())
        } else {
            PushTransition(
                state.copy(status = PushStatus(PushState.Unsupported)),
                listOf(record(PushDiagnostics.UNSUPPORTED)),
            )
        }
        is PushEvent.ServiceFailed -> if (!state.sessionActive) {
            PushTransition(state, emptyList())
        } else {
            PushTransition(
                state.copy(status = PushStatus(PushState.ServiceFailed, failureKind = event.failure.kind)),
                listOf(record(PushDiagnostics.SERVICE_FAILED, "error" to event.failure.reason)),
            )
        }
        is PushEvent.TokenGot -> tokenGot(state, event.token)
        is PushEvent.TokenFailed -> tokenFailed(state, event.failure)
        is PushEvent.Registered -> registered(state, event)
        is PushEvent.RegisterFailed -> registerFailed(state, event.failure)
        PushEvent.Unregistered -> unregistered(state)
        is PushEvent.UnregisterFailed -> unregisterFailed(state, event.httpStatus)
    }

    private fun start(event: PushEvent.Start): PushTransition {
        val loaded = event.loaded
        // The Debug row restores the last known registration; a signed-out model never restores Registered (K2).
        val restored = if (loaded.sessionActive && loaded.deviceId != null) {
            PushStatus(PushState.Registered, deviceId = loaded.deviceId, lastSeenAt = loaded.lastSeenAt)
        } else {
            loaded.status
        }
        // A stored config starts the service; clear a stale state from the last process while it initialises. This
        // happens here, not on the late ServiceStarted result: a sync that lands first keeps the status it decided.
        val status = if (loaded.config != null && loaded.sessionActive && loaded.deviceId == null && restored.state != PushState.Off) {
            PushStatus()
        } else {
            restored
        }
        val effects = mutableListOf<PushEffect>()
        // A push wake at process start initialises the service from the stored config.
        if (loaded.config != null) effects += PushEffect.InitService
        // K1: retry a pending row, then let the sync register once it is gone.
        loaded.pendingUnregister?.let { effects += PushEffect.UnregisterDevice(it) }
        return PushTransition(
            loaded.copy(status = status, permissionGranted = event.permissionGranted),
            effects,
        )
    }

    private fun configure(state: PushModel, instanceUrl: String): PushTransition {
        val switching = state.instanceUrl != null && state.instanceUrl != instanceUrl
        if (switching) {
            // Another server: its config and row must not survive, and its old session cannot be reached to unregister.
            val next = PushModel(instanceUrl = instanceUrl, permissionAsked = state.permissionAsked)
            return PushTransition(
                next,
                listOf(PushEffect.ResetService, PushEffect.ClearState, PushEffect.FetchConfig),
            )
        }
        return PushTransition(
            state.copy(instanceUrl = instanceUrl, sessionActive = true),
            listOf(PushEffect.FetchConfig),
        )
    }

    private fun afterInitialSync(state: PushModel, event: PushEvent.InitialSyncFinished): PushTransition {
        // K2: a sync that finishes after sign-out (or a queued one) must not revive the session and register.
        if (!state.sessionActive) return PushTransition(state, emptyList())
        var next = state.copy(sessionActive = true, permissionGranted = event.permissionGranted)
        val effects = mutableListOf<PushEffect>()
        // K1: every handled event retries the pending row alongside the normal flow.
        next.pendingUnregister?.let { effects += PushEffect.UnregisterDevice(it) }
        if (next.config == null) return PushTransition(next, effects)

        if (!event.permissionGranted) {
            next = next.copy(status = PushStatus(PushState.PermissionMissing))
            // A row registered before the User switched notifications off must stop receiving hints (K1).
            next = next.retiringDevice(effects)
            // Only Android 13+ has the runtime grant; below it the system setting is the User's own, asked once.
            if (event.runtimePrompt && !next.permissionAsked) {
                next = next.copy(permissionAsked = true)
                effects += PushEffect.AskPermission
                effects += PushEffect.SaveState
            }
            return PushTransition(next, effects)
        }
        // K3: every initial sync re-registers, even when a device id is already stored.
        return registerFlow(next, effects)
    }

    private fun afterPermissionResult(state: PushModel, granted: Boolean): PushTransition {
        // K2: an answer to a prompt that outlived the session must not revive the session and register.
        if (!state.sessionActive) return PushTransition(state, emptyList())
        var next = state.copy(permissionAsked = true, permissionGranted = granted, sessionActive = true)
        val effects = mutableListOf<PushEffect>(PushEffect.SaveState)
        // K1: retry the pending row alongside the normal flow; the register resumes when it is gone.
        next.pendingUnregister?.let { effects += PushEffect.UnregisterDevice(it) }
        if (granted) return registerFlow(next, effects)

        next = next.copy(status = PushStatus(PushState.PermissionMissing))
        // K1: a denied permission removes any existing row.
        next = next.retiringDevice(effects)
        return PushTransition(next, effects)
    }

    private fun afterTokenRefreshed(state: PushModel, event: PushEvent.TokenRefreshed): PushTransition {
        // K2: FCM rotates tokens whatever the session; a refresh after sign-out keeps the token for the next sign-in but
        // must not revive the session or register with the cleared one.
        if (!state.sessionActive) {
            return PushTransition(
                state.copy(lastToken = event.token),
                listOf(record(PushDiagnostics.TOKEN_REFRESH), PushEffect.SaveState),
            )
        }
        var next = state.copy(
            sessionActive = true,
            lastToken = event.token,
            permissionGranted = event.permissionGranted,
        )
        val effects = mutableListOf<PushEffect>(
            record(PushDiagnostics.TOKEN_REFRESH),
            PushEffect.SaveState,
        )
        // K1: retry the pending row alongside the normal flow; the register resumes when it is gone.
        next.pendingUnregister?.let { effects += PushEffect.UnregisterDevice(it) }
        if (!event.permissionGranted) {
            next = next.copy(status = PushStatus(PushState.PermissionMissing))
            // A token refresh is a register attempt: without the permission it retires the row (K1).
            next = next.retiringDevice(effects)
            return PushTransition(next, effects)
        }
        return registerFlow(next, effects)
    }

    private fun afterRegisterRequested(state: PushModel, event: PushEvent.RegisterRequested): PushTransition {
        // K2: a worker's register that lands after sign-out keeps its token but must not revive the session.
        if (!state.sessionActive) {
            val token = event.token
            return if (token == null) {
                PushTransition(state, emptyList())
            } else {
                PushTransition(state.copy(lastToken = token), listOf(PushEffect.SaveState))
            }
        }
        var next = state.copy(sessionActive = true, permissionGranted = event.permissionGranted)
        val effects = mutableListOf<PushEffect>()
        event.token?.let {
            next = next.copy(lastToken = it)
            effects += PushEffect.SaveState
        }
        // K1: retry the pending row alongside the normal flow; the register resumes when it is gone.
        next.pendingUnregister?.let { effects += PushEffect.UnregisterDevice(it) }
        if (next.config == null) return PushTransition(next, effects)

        if (!event.permissionGranted) {
            next = next.copy(status = PushStatus(PushState.PermissionMissing))
            // K1: a register attempt without the permission removes an existing row.
            next = next.retiringDevice(effects)
            return PushTransition(next, effects)
        }
        return registerFlow(next, effects)
    }

    private fun sessionEnding(state: PushModel): PushTransition {
        var next = state.copy(
            pendingUnregister = null,
            status = PushStatus(PushState.NotSignedIn),
            sessionActive = false,
        )
        val effects = mutableListOf<PushEffect>()
        state.deviceId?.let {
            effects += PushEffect.UnregisterDevice(it)
            next = next.copy(deviceId = null, lastSeenAt = null)
        }
        effects += PushEffect.SaveState
        return PushTransition(next, effects)
    }

    private fun signedOut(state: PushModel): PushTransition = PushTransition(
        state.copy(
            deviceId = null,
            lastSeenAt = null,
            pendingUnregister = null,
            status = PushStatus(PushState.NotSignedIn),
            sessionActive = false,
        ),
        listOf(PushEffect.CancelNotifications, PushEffect.SaveState),
    )

    private fun configFetched(state: PushModel, config: ApiPushConfigGet200ResponseAndroid): PushTransition {
        // K2: a config fetch that lands after the session ended must not revive the row or leave NotSignedIn.
        if (!state.sessionActive) return PushTransition(state, emptyList())
        // A stored row keeps its status; otherwise the next sync will register and replace the placeholder.
        val status = if (state.deviceId == null) PushStatus(PushState.Unknown) else state.status
        return PushTransition(
            state.copy(config = config, status = status),
            listOf(
                record(PushDiagnostics.CONFIG_OK, "status" to "200"),
                PushEffect.InitService,
                PushEffect.SaveState,
            ),
        )
    }

    private fun pushOff(state: PushModel): PushTransition {
        // K2: push-off is another config-fetch answer that can land after the session ended.
        if (!state.sessionActive) return PushTransition(state, emptyList())
        val effects = mutableListOf<PushEffect>()
        // K4: unregister a stored row before forgetting it; a failure becomes a pending unregister (K1).
        val pending = state.deviceId ?: state.pendingUnregister
        if (pending != null) effects += PushEffect.UnregisterDevice(pending)
        effects += PushEffect.ResetService
        effects += record(PushDiagnostics.CONFIG_OFF)
        effects += PushEffect.SaveState
        return PushTransition(
            state.copy(
                instanceUrl = null,
                config = null,
                deviceId = null,
                lastSeenAt = null,
                pendingUnregister = pending,
                status = PushStatus(PushState.Off),
            ),
            effects,
        )
    }

    private fun configFailed(state: PushModel, failure: PushFailure): PushTransition =
        // K2: a config failure that lands after the session ended says nothing about this signed-out device.
        if (!state.sessionActive) {
            PushTransition(state, emptyList())
        } else {
            PushTransition(
                // K5: a transient failure keeps the stored config, so the next sync still registers.
                state.copy(status = PushStatus(PushState.ConfigFailed, failureKind = failure.kind)),
                listOf(record(PushDiagnostics.CONFIG_FAILED, "error" to failure.reason)),
            )
        }

    private fun serviceStarted(state: PushModel): PushTransition =
        // Record-only: the start event already cleared a stale Debug state, so a late result never hides a status a
        // sync decided in the meantime (for example PermissionMissing).
        PushTransition(state, listOf(record(PushDiagnostics.SERVICE_OK)))

    private fun tokenGot(state: PushModel, token: String): PushTransition {
        val effects = mutableListOf<PushEffect>(record(PushDiagnostics.TOKEN_OK), PushEffect.SaveState)
        // K2: a token that arrives after sign-out is kept for the next session, never registered with the cleared one.
        if (state.sessionActive) effects += PushEffect.RegisterToken(token)
        return PushTransition(state.copy(lastToken = token), effects)
    }

    private fun tokenFailed(state: PushModel, failure: PushFailure): PushTransition {
        // K2: a token failure from a register attempt that outlived the session says nothing about this device.
        if (!state.sessionActive) return PushTransition(state, emptyList())
        val status = when {
            failure.kind != PushFailureKind.FirebaseUnavailable ->
                PushStatus(PushState.TokenFailed, failureKind = failure.kind)
            state.status.state != PushState.Unknown -> state.status
            // The service is not ready rather than the token request failing; keep its failure kind.
            else -> PushStatus(PushState.ServiceFailed, failureKind = failure.kind)
        }
        return PushTransition(
            state.copy(status = status),
            listOf(record(PushDiagnostics.TOKEN_FAILED, "error" to failure.reason)),
        )
    }

    /** The row is gone: clear the pending unregister and resume a register if the permission allows it. */
    private fun unregistered(state: PushModel): PushTransition {
        val next = state.copy(pendingUnregister = null)
        val effects = mutableListOf<PushEffect>(PushEffect.SaveState)
        // Nothing else arrives to restart the register once the delete completes, so do it here (K1).
        val canRegister = next.config != null && next.permissionGranted && next.sessionActive && next.deviceId == null
        return if (canRegister) registerFlow(next, effects) else PushTransition(next, effects)
    }

    private fun registered(state: PushModel, event: PushEvent.Registered): PushTransition {
        // K2: only a live session may show Registered; a result that lands after sign-out is ignored.
        if (!state.sessionActive) return PushTransition(state, emptyList())
        // While a row is pending deletion, ignore any register result from a superseded attempt: adopting it would let
        // deviceId and pendingUnregister coexist, and the token-keyed row is re-registered once the delete completes.
        if (state.pendingUnregister != null) return PushTransition(state, emptyList())
        val next = state.copy(
            deviceId = event.deviceId,
            lastSeenAt = event.lastSeenAt,
            status = PushStatus(
                PushState.Registered,
                deviceId = event.deviceId,
                lastSeenAt = event.lastSeenAt,
            ),
        )
        return PushTransition(
            next,
            listOf(
                record(
                    PushDiagnostics.REGISTER_OK,
                    "device_id" to event.deviceId,
                    "last_seen_at" to event.lastSeenAt,
                ),
                PushEffect.SaveState,
            ),
        )
    }

    private fun registerFailed(state: PushModel, failure: PushFailure): PushTransition =
        // K2: a registration that fails after sign-out must not turn NotSignedIn into RegisterFailed.
        if (!state.sessionActive) {
            PushTransition(state, emptyList())
        } else {
            PushTransition(
                state.copy(
                    status = PushStatus(
                        PushState.RegisterFailed,
                        deviceId = state.deviceId,
                        lastSeenAt = state.lastSeenAt,
                        failureKind = failure.kind,
                    ),
                ),
                listOf(record(PushDiagnostics.REGISTER_FAILED, "error" to failure.reason)),
            )
        }

    private fun unregisterFailed(state: PushModel, httpStatus: Int?): PushTransition = when (httpStatus) {
        // The row is already gone (204/404): clear it and resume a register if the permission allows it.
        204, 404 -> unregistered(state)
        // The session is gone (401), so the row is done but registering again would only answer 401.
        401 -> PushTransition(state.copy(pendingUnregister = null), listOf(PushEffect.SaveState))
        // Any other failure keeps the pending row and records the failure (K1).
        else -> {
            val fields = buildMap { httpStatus?.let { put("status", it.toString()) } }
            PushTransition(
                state,
                listOf(PushEffect.Record(PushDiagnostics.UNREGISTER_FAILED, fields), PushEffect.SaveState),
            )
        }
    }

    /** If a row is stored, move it to the pending unregister and emit the removal (K1). */
    private fun PushModel.retiringDevice(effects: MutableList<PushEffect>): PushModel {
        val id = deviceId ?: return this
        effects += PushEffect.UnregisterDevice(id)
        effects += PushEffect.SaveState
        return copy(pendingUnregister = id, deviceId = null, lastSeenAt = null)
    }

    /**
     * Register with the stored token, or ask for one. A pending unregister defers the register: the caller has already
     * queued its retry and [unregistered] resumes the register once the row is gone.
     */
    private fun registerFlow(state: PushModel, effects: MutableList<PushEffect>): PushTransition {
        // K2: nothing may register once the session ended; only Configure brings a session back.
        if (!state.sessionActive) return PushTransition(state, effects)
        if (state.pendingUnregister != null) return PushTransition(state, effects)
        if (state.config == null) return PushTransition(state, effects)
        val token = state.lastToken
        effects += if (token != null) PushEffect.RegisterToken(token) else PushEffect.GetToken
        return PushTransition(state, effects)
    }

    private fun record(code: String, vararg fields: Pair<String, String>) =
        PushEffect.Record(code, mapOf(*fields))
}
