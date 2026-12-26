package dev.divehub.shared.push

import dev.divehub.shared.ErrorCodes
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The shell classifies a caught failure where it happens; the Debug row only maps the typed kind to words. This table
 * covers the raw codes and FCM messages that decide the kind.
 */
class PushFailureTest {
    @Test
    fun `a raw failure code maps to its plain-language kind`() {
        val cases = listOf(
            ErrorCodes.NO_ANSWER to PushFailureKind.Offline,
            ErrorCodes.SERVER_ERROR to PushFailureKind.ServerError,
            "http_500" to PushFailureKind.ServerError,
            "http_404" to PushFailureKind.ServerError,
            ErrorCodes.SIGN_IN_REQUIRED to PushFailureKind.SignInRequired,
            ErrorCodes.MISSING_TOKEN to PushFailureKind.SignInRequired,
            ErrorCodes.INVALID_CREDENTIALS to PushFailureKind.SignInRequired,
            ErrorCodes.TOO_MANY_ATTEMPTS to PushFailureKind.SignInRequired,
            ErrorCodes.USER_DISABLED to PushFailureKind.SignInRequired,
            PushDiagnostics.FIREBASE_NOT_READY to PushFailureKind.FirebaseUnavailable,
            "SERVICE_NOT_AVAILABLE" to PushFailureKind.ServiceUnavailable,
            "FirebaseMessagingException" to PushFailureKind.FirebaseFailed,
            "FirebaseMessaging" to PushFailureKind.FirebaseFailed,
            "SocketTimeoutException" to PushFailureKind.Unknown,
            "" to PushFailureKind.Unknown,
            null to PushFailureKind.Unknown,
        )

        cases.forEach { (reason, expected) ->
            assertEquals(expected, PushFailure.of(reason).kind, "reason $reason")
            assertEquals(reason.orEmpty(), PushFailure.of(reason).reason, "raw reason $reason")
        }
    }

    @Test
    fun `an FCM service-not-available message maps to the transient service kind`() {
        val failure = PushFailure.of("FirebaseMessagingException", "SERVICE_NOT_AVAILABLE: try later")

        assertEquals(PushFailureKind.ServiceUnavailable, failure.kind)
        assertEquals("FirebaseMessagingException", failure.reason)
    }
}
