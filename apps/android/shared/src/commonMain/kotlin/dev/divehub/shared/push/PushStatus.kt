package dev.divehub.shared.push

import kotlinx.serialization.Serializable

/** Where the push lifecycle stands; Settings → Debug turns it into one sentence. */
@Serializable
enum class PushState {
    Unknown,
    Off,
    ConfigFailed,
    Unsupported,
    ServiceFailed,
    PermissionMissing,
    NotSignedIn,
    TokenFailed,
    RegisterFailed,
    Registered,
}

/**
 * The Debug status row's read model (FAH-557). [failureKind] is the plain-language reason the row words; the raw error
 * stays in the diagnostics buffer, never on the row or in a token. [deviceId] and [lastSeenAt] come from the server's
 * registration answer.
 */
@Serializable
data class PushStatus(
    val state: PushState = PushState.Unknown,
    val deviceId: String? = null,
    val lastSeenAt: String? = null,
    val failureKind: PushFailureKind = PushFailureKind.Unknown,
)
