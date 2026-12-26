package dev.divehub.shared.push

import dev.divehub.api.models.ApiPushConfigGet200ResponseAndroid
import dev.divehub.shared.ErrorCodes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Seam 1 of the push reducer (ADR 0073, ADR 0085): one row per `(state, event) → (state, effects)` case. The tests
 * read like a table of the lifecycle's decisions; they never touch a platform, an I/O boundary or a clock.
 */
class PushReducerTest {
    private val token = "fcm-secret-token-" + "a".repeat(80)

    private fun config() = ApiPushConfigGet200ResponseAndroid(
        projectId = "dive-hub-test",
        applicationId = "1:2:android:abc",
        apiKey = "public-key",
        gcmSenderId = "42",
    )

    private fun model(
        instanceUrl: String? = INSTANCE,
        config: ApiPushConfigGet200ResponseAndroid? = config(),
        deviceId: String? = null,
        lastSeenAt: String? = null,
        lastToken: String? = null,
        permissionAsked: Boolean = false,
        permissionGranted: Boolean = true,
        pendingUnregister: String? = null,
        status: PushStatus = PushStatus(),
        sessionActive: Boolean = true,
    ) = PushModel(
        instanceUrl = instanceUrl,
        config = config,
        deviceId = deviceId,
        lastSeenAt = lastSeenAt,
        lastToken = lastToken,
        permissionAsked = permissionAsked,
        permissionGranted = permissionGranted,
        pendingUnregister = pendingUnregister,
        status = status,
        sessionActive = sessionActive,
    )

    private fun reduce(state: PushModel, event: PushEvent) = PushReducer.reduce(state, event)

    private fun PushTransition.codes(): List<String> =
        records().map { it.code }

    private fun PushTransition.records(): List<PushEffect.Record> =
        effects.filterIsInstance<PushEffect.Record>()

    // -- first register -------------------------------------------------------------------------------------------

    @Test
    fun `the first register asks for a token when none is stored`() {
        val next = reduce(model(lastToken = null), PushEvent.InitialSyncFinished(permissionGranted = true, runtimePrompt = true))

        assertEquals(listOf(PushEffect.GetToken), next.effects)
    }

    @Test
    fun `a got token is saved and then registered`() {
        val got = reduce(model(lastToken = null), PushEvent.TokenGot(token))

        assertTrue(got.effects.contains(PushEffect.SaveState))
        assertTrue(got.effects.contains(PushEffect.RegisterToken(token)))
        assertTrue(got.codes().contains(PushDiagnostics.TOKEN_OK))
    }

    @Test
    fun `a successful register sets the registered status and saves the row`() {
        val next = reduce(model(), PushEvent.Registered("device-1", "2026-11-28T10:00:00Z"))

        assertEquals(PushState.Registered, next.state.status.state)
        assertEquals("device-1", next.state.deviceId)
        assertEquals("2026-11-28T10:00:00Z", next.state.lastSeenAt)
        assertEquals("device-1", next.state.status.deviceId)
        assertTrue(next.effects.contains(PushEffect.SaveState))
        assertTrue(next.codes().contains(PushDiagnostics.REGISTER_OK))
    }

    // -- the permission is asked once, Android 13+ only -----------------------------------------------------------

    @Test
    fun `the permission is asked after the first sync when a runtime prompt exists`() {
        val next = reduce(model(), PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = true))

        assertTrue(next.effects.contains(PushEffect.AskPermission))
        assertTrue(next.state.permissionAsked)
        assertEquals(PushState.PermissionMissing, next.state.status.state)
    }

    @Test
    fun `the permission is not asked again once it was asked`() {
        val next = reduce(
            model(permissionAsked = true),
            PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = true),
        )

        assertFalse(next.effects.contains(PushEffect.AskPermission))
        assertEquals(PushState.PermissionMissing, next.state.status.state)
    }

    @Test
    fun `below Android 13 no runtime prompt is shown`() {
        val next = reduce(model(), PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = false))

        assertFalse(next.effects.contains(PushEffect.AskPermission))
        assertEquals(PushState.PermissionMissing, next.state.status.state)
    }

    // -- K1: a failed unregister is persisted and retried ---------------------------------------------------------

    @Test
    fun `a failed unregister keeps the pending row`() {
        val next = reduce(model(pendingUnregister = "device-1"), PushEvent.UnregisterFailed(500))

        assertEquals("device-1", next.state.pendingUnregister)
        assertTrue(next.codes().contains(PushDiagnostics.UNREGISTER_FAILED))
    }

    @Test
    fun `a pending unregister is done on 204 404 and 401`() {
        listOf(204, 404, 401).forEach { status ->
            val next = reduce(model(pendingUnregister = "device-1"), PushEvent.UnregisterFailed(status))

            assertNull(next.state.pendingUnregister, "status $status")
        }
    }

    @Test
    fun `an unregister that counts as done records no failure`() {
        listOf(204, 404, 401).forEach { status ->
            val next = reduce(
                model(pendingUnregister = "device-1", permissionGranted = false),
                PushEvent.UnregisterFailed(status),
            )

            assertFalse(next.codes().contains(PushDiagnostics.UNREGISTER_FAILED), "status $status")
        }
    }

    @Test
    fun `another unregister failure keeps the pending row`() {
        listOf<Int?>(500, null).forEach { status ->
            val next = reduce(model(pendingUnregister = "device-1"), PushEvent.UnregisterFailed(status))

            assertEquals("device-1", next.state.pendingUnregister, "status $status")
        }
    }

    @Test
    fun `a successful unregister clears the pending row`() {
        val next = reduce(model(pendingUnregister = "device-1"), PushEvent.Unregistered)

        assertNull(next.state.pendingUnregister)
    }

    @Test
    fun `session end drops a pending unregister`() {
        val next = reduce(model(pendingUnregister = "device-1"), PushEvent.SessionEnding)

        assertNull(next.state.pendingUnregister)
    }

    @Test
    fun `every handled event retries a pending unregister`() {
        val events = listOf(
            PushEvent.Start(model(pendingUnregister = "device-1"), permissionGranted = true, runtimePrompt = true),
            PushEvent.InitialSyncFinished(permissionGranted = true, runtimePrompt = true),
            PushEvent.TokenRefreshed(token, permissionGranted = true),
            PushEvent.PermissionResult(granted = true),
            PushEvent.RegisterRequested(token = null, permissionGranted = true),
        )

        events.forEach { event ->
            val next = reduce(model(pendingUnregister = "device-1"), event)

            assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")), "event $event")
        }
    }

    @Test
    fun `a granted result while a row is pending retries the unregister and defers the register`() {
        val denied = reduce(
            model(deviceId = "device-1", lastToken = token),
            PushEvent.PermissionResult(granted = false),
        )
        assertEquals("device-1", denied.state.pendingUnregister)
        assertFalse(denied.state.permissionGranted)

        val granted = reduce(denied.state, PushEvent.PermissionResult(granted = true))

        assertTrue(granted.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertFalse(granted.effects.any { it is PushEffect.RegisterToken || it == PushEffect.GetToken })
        assertTrue(granted.state.permissionGranted)
        assertEquals("device-1", granted.state.pendingUnregister)
    }

    @Test
    fun `a pending row does not block the permission prompt`() {
        val next = reduce(
            model(pendingUnregister = "device-1", permissionGranted = false),
            PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = true),
        )

        assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertTrue(next.effects.contains(PushEffect.AskPermission))
        assertTrue(next.state.permissionAsked)
    }

    @Test
    fun `registration resumes once the pending unregister completes`() {
        val pending = model(pendingUnregister = "device-1", lastToken = token)

        val done = reduce(pending, PushEvent.Unregistered)

        assertNull(done.state.pendingUnregister)
        assertTrue(done.effects.contains(PushEffect.RegisterToken(token)))
    }

    @Test
    fun `an unregistered row while the permission is missing does not register`() {
        val pending = model(pendingUnregister = "device-1", lastToken = token, permissionGranted = false)

        val done = reduce(pending, PushEvent.Unregistered)

        assertNull(done.state.pendingUnregister)
        assertFalse(done.effects.any { it is PushEffect.RegisterToken || it == PushEffect.GetToken })
    }

    @Test
    fun `a sync without the permission unregisters a stored device`() {
        val next = reduce(
            model(deviceId = "device-1", lastSeenAt = "seen"),
            PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = true),
        )

        assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertNull(next.state.deviceId)
        assertEquals("device-1", next.state.pendingUnregister)
        assertEquals(PushState.PermissionMissing, next.state.status.state)
    }

    @Test
    fun `a denied permission result unregisters a stored device`() {
        val next = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.PermissionResult(granted = false))

        assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertNull(next.state.deviceId)
        assertEquals("device-1", next.state.pendingUnregister)
        assertEquals(PushState.PermissionMissing, next.state.status.state)
    }

    @Test
    fun `a register attempt without the permission unregisters a stored device`() {
        val next = reduce(
            model(deviceId = "device-1", lastSeenAt = "seen"),
            PushEvent.RegisterRequested(token = null, permissionGranted = false),
        )

        assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertNull(next.state.deviceId)
        assertEquals("device-1", next.state.pendingUnregister)
    }

    // -- K2: a register result after sign-out cannot set Registered -----------------------------------------------

    @Test
    fun `a register result after signed out cannot set Registered`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)
        assertEquals(PushState.NotSignedIn, signedOut.state.status.state)
        assertNull(signedOut.state.deviceId)

        val late = reduce(signedOut.state, PushEvent.Registered("device-2", "seen"))

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertNull(late.state.deviceId)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a late register result for the pending row does not revive it`() {
        val revoked = reduce(
            model(deviceId = "device-1", lastSeenAt = "seen", lastToken = token),
            PushEvent.PermissionResult(granted = false),
        )
        assertEquals("device-1", revoked.state.pendingUnregister)

        val late = reduce(revoked.state, PushEvent.Registered("device-1", "seen"))

        assertEquals(PushState.PermissionMissing, late.state.status.state)
        assertNull(late.state.deviceId)
        assertEquals("device-1", late.state.pendingUnregister)
        assertFalse(late.codes().contains(PushDiagnostics.REGISTER_OK))
    }

    @Test
    fun `a register result while a row is pending is ignored`() {
        val pending = model(pendingUnregister = "device-1", lastToken = token)

        val late = reduce(pending, PushEvent.Registered("device-2", "seen"))

        assertNull(late.state.deviceId)
        assertEquals("device-1", late.state.pendingUnregister)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a signed-out model does not restore Registered at start`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)
        val next = reduce(PushModel(), PushEvent.Start(signedOut.state, permissionGranted = true, runtimePrompt = true))

        assertEquals(PushState.NotSignedIn, next.state.status.state)
        assertNull(next.state.status.deviceId)
    }

    @Test
    fun `a config fetch after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.ConfigFetched(config()))

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertNull(late.state.status.deviceId)
        assertFalse(late.effects.contains(PushEffect.InitService))
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a push-off answer after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.PushOff)

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a config failure after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.ConfigFailed(PushFailure.of("server_error")))

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a service start after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.ServiceStarted)

        assertEquals(PushState.NotSignedIn, late.state.status.state)
    }

    @Test
    fun `a register failure after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.RegisterFailed(PushFailure.of("server_error")))

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a token failure after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.TokenFailed(PushFailure.of("IllegalStateException")))

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a token that arrives after signed out is kept but not registered`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.TokenGot(token))

        assertEquals(token, late.state.lastToken)
        assertFalse(late.state.sessionActive)
        assertFalse(late.effects.contains(PushEffect.RegisterToken(token)))
        assertEquals(PushState.NotSignedIn, late.state.status.state)
    }

    @Test
    fun `a token refresh after signed out keeps NotSignedIn and does not register`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.TokenRefreshed(token, permissionGranted = true))

        assertEquals(token, late.state.lastToken)
        assertFalse(late.state.sessionActive)
        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertFalse(late.effects.contains(PushEffect.RegisterToken(token)))
        assertTrue(late.effects.contains(PushEffect.SaveState))
    }

    @Test
    fun `a register request after signed out saves the token but does not revive the session`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.RegisterRequested(token = token, permissionGranted = true))

        assertEquals(token, late.state.lastToken)
        assertFalse(late.state.sessionActive)
        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertFalse(late.effects.contains(PushEffect.RegisterToken(token)))
    }

    @Test
    fun `a late initial sync after signed out is ignored`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.InitialSyncFinished(permissionGranted = true, runtimePrompt = true))

        assertFalse(late.state.sessionActive)
        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a late permission result after signed out is ignored`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.PermissionResult(granted = true))

        assertFalse(late.state.sessionActive)
        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a service failure after signed out keeps NotSignedIn`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)

        val late = reduce(signedOut.state, PushEvent.ServiceFailed(PushFailure.of("boom")))

        assertEquals(PushState.NotSignedIn, late.state.status.state)
        assertTrue(late.effects.isEmpty())
    }

    @Test
    fun `a signed-out cold start keeps NotSignedIn when the stored config initialises the service`() {
        val signedOut = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SignedOut)
        val start = reduce(PushModel(), PushEvent.Start(signedOut.state, permissionGranted = true, runtimePrompt = true))

        // The stored config still asks for InitService, but its result must not turn NotSignedIn into Unknown.
        assertTrue(start.effects.contains(PushEffect.InitService))
        assertEquals(PushState.NotSignedIn, start.state.status.state)
        val started = reduce(start.state, PushEvent.ServiceStarted)
        assertEquals(PushState.NotSignedIn, started.state.status.state)
    }

    // -- K3: every initial sync re-registers ----------------------------------------------------------------------

    @Test
    fun `every initial sync re-registers even with a stored device`() {
        val next = reduce(
            model(deviceId = "device-1", lastSeenAt = "seen", lastToken = token),
            PushEvent.InitialSyncFinished(permissionGranted = true, runtimePrompt = true),
        )

        assertTrue(next.effects.contains(PushEffect.RegisterToken(token)))
    }

    // -- K4: push off unregisters before forgetting; an instance switch does not ----------------------------------

    @Test
    fun `push off unregisters the stored device before forgetting it`() {
        val next = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.PushOff)

        assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertTrue(next.effects.contains(PushEffect.ResetService))
        assertNull(next.state.config)
        assertNull(next.state.deviceId)
        assertEquals("device-1", next.state.pendingUnregister)
        assertEquals(PushState.Off, next.state.status.state)
        assertTrue(next.codes().contains(PushDiagnostics.CONFIG_OFF))
    }

    @Test
    fun `push off without a stored device just clears the config`() {
        val next = reduce(model(), PushEvent.PushOff)

        assertFalse(next.effects.any { it is PushEffect.UnregisterDevice })
        assertNull(next.state.config)
        assertEquals(PushState.Off, next.state.status.state)
    }

    @Test
    fun `an instance switch forgets the old state but does not unregister`() {
        val next = reduce(
            model(instanceUrl = "https://old.example", deviceId = "device-1", pendingUnregister = "device-1"),
            PushEvent.Configure("https://new.example"),
        )

        assertFalse(next.effects.any { it is PushEffect.UnregisterDevice })
        assertTrue(next.effects.contains(PushEffect.ResetService))
        assertTrue(next.effects.contains(PushEffect.ClearState))
        assertTrue(next.effects.contains(PushEffect.FetchConfig))
        assertNull(next.state.config)
        assertNull(next.state.deviceId)
        assertNull(next.state.pendingUnregister)
        assertEquals("https://new.example", next.state.instanceUrl)
    }

    @Test
    fun `the first configure fetches the config without resetting`() {
        val next = reduce(PushModel(), PushEvent.Configure(INSTANCE))

        assertEquals(listOf(PushEffect.FetchConfig), next.effects)
        assertEquals(INSTANCE, next.state.instanceUrl)
    }

    // -- K5: a config failure keeps the stored config and a later register replaces it ---------------------------

    @Test
    fun `a config failure keeps the stored config and registers on the next sync`() {
        val failed = reduce(model(), PushEvent.ConfigFailed(PushFailure.of("server_error")))

        assertEquals(PushState.ConfigFailed, failed.state.status.state)
        assertEquals(PushFailureKind.Unknown, failed.state.status.failureKind)
        assertNotNull(failed.state.config)
        assertTrue(failed.codes().contains(PushDiagnostics.CONFIG_FAILED))

        val registering = reduce(failed.state.copy(lastToken = token), PushEvent.InitialSyncFinished(permissionGranted = true, runtimePrompt = true))
        assertTrue(registering.effects.contains(PushEffect.RegisterToken(token)))

        val registered = reduce(registering.state, PushEvent.Registered("device-1", "seen"))
        assertEquals(PushState.Registered, registered.state.status.state)
    }

    @Test
    fun `a fetched config initialises the service and saves the state`() {
        val next = reduce(model(config = null), PushEvent.ConfigFetched(config()))

        assertTrue(next.effects.contains(PushEffect.InitService))
        assertTrue(next.effects.contains(PushEffect.SaveState))
        assertTrue(next.codes().contains(PushDiagnostics.CONFIG_OK))
        assertNotNull(next.state.config)
    }

    // -- Unsupported / ServiceFailed -----------------------------------------------------------------------------

    @Test
    fun `no Play services is Unsupported with its code`() {
        val next = reduce(model(), PushEvent.ServiceUnsupported)

        assertEquals(PushState.Unsupported, next.state.status.state)
        assertEquals(listOf(PushDiagnostics.UNSUPPORTED), next.codes())
    }

    @Test
    fun `a service failure names the reason`() {
        val next = reduce(model(), PushEvent.ServiceFailed(PushFailure.of("FirebaseMessagingException")))

        assertEquals(PushState.ServiceFailed, next.state.status.state)
        assertEquals(PushFailureKind.FirebaseFailed, next.state.status.failureKind)
        assertTrue(next.codes().contains(PushDiagnostics.SERVICE_FAILED))
        assertEquals("FirebaseMessagingException", next.records().single().fields["error"])
    }

    @Test
    fun `a service start records success`() {
        val next = reduce(model(), PushEvent.ServiceStarted)

        assertTrue(next.codes().contains(PushDiagnostics.SERVICE_OK))
    }

    @Test
    fun `a token failure is its own status`() {
        val next = reduce(model(), PushEvent.TokenFailed(PushFailure.of("IllegalStateException")))

        assertEquals(PushState.TokenFailed, next.state.status.state)
        assertEquals(PushFailureKind.Unknown, next.state.status.failureKind)
        assertTrue(next.codes().contains(PushDiagnostics.TOKEN_FAILED))
        assertEquals("IllegalStateException", next.records().single().fields["error"])
    }

    @Test
    fun `an FCM service-not-available token failure is the transient service kind`() {
        val next = reduce(
            model(),
            PushEvent.TokenFailed(PushFailure.of("FirebaseMessagingException", "SERVICE_NOT_AVAILABLE")),
        )

        assertEquals(PushState.TokenFailed, next.state.status.state)
        assertEquals(PushFailureKind.ServiceUnavailable, next.state.status.failureKind)
    }

    @Test
    fun `a register failure keeps the stored device and its typed kind`() {
        val next = reduce(
            model(deviceId = "device-1", lastSeenAt = "seen"),
            PushEvent.RegisterFailed(PushFailure.of(ErrorCodes.SIGN_IN_REQUIRED)),
        )

        assertEquals(PushState.RegisterFailed, next.state.status.state)
        assertEquals(PushFailureKind.SignInRequired, next.state.status.failureKind)
        assertEquals("device-1", next.state.deviceId)
        assertTrue(next.codes().contains(PushDiagnostics.REGISTER_FAILED))
        assertEquals(ErrorCodes.SIGN_IN_REQUIRED, next.records().single().fields["error"])
    }

    // -- the diagnostics codes ----------------------------------------------------------------------------------

    @Test
    fun `the reducer records every diagnostic code`() {
        val cases = listOf(
            PushEvent.ConfigFetched(config()) to PushDiagnostics.CONFIG_OK,
            PushEvent.PushOff to PushDiagnostics.CONFIG_OFF,
            PushEvent.ConfigFailed(PushFailure.of("server_error")) to PushDiagnostics.CONFIG_FAILED,
            PushEvent.ServiceUnsupported to PushDiagnostics.UNSUPPORTED,
            PushEvent.ServiceStarted to PushDiagnostics.SERVICE_OK,
            PushEvent.ServiceFailed(PushFailure.of("boom")) to PushDiagnostics.SERVICE_FAILED,
            PushEvent.TokenGot(token) to PushDiagnostics.TOKEN_OK,
            PushEvent.TokenFailed(PushFailure.of("boom")) to PushDiagnostics.TOKEN_FAILED,
            PushEvent.TokenRefreshed(token, permissionGranted = true) to PushDiagnostics.TOKEN_REFRESH,
            PushEvent.Registered("device-1", "seen") to PushDiagnostics.REGISTER_OK,
            PushEvent.RegisterFailed(PushFailure.of("boom")) to PushDiagnostics.REGISTER_FAILED,
            PushEvent.UnregisterFailed(500) to PushDiagnostics.UNREGISTER_FAILED,
        )

        cases.forEach { (event, code) ->
            val next = reduce(model(lastToken = "old"), event)

            assertTrue(next.codes().contains(code), "expected $code for $event, got ${next.codes()}")
        }
    }

    // -- start and sign-out --------------------------------------------------------------------------------------

    @Test
    fun `start initialises the service from the stored config and restores the registration`() {
        val loaded = model(deviceId = "device-1", lastSeenAt = "seen")
        val next = reduce(PushModel(), PushEvent.Start(loaded, permissionGranted = true, runtimePrompt = true))

        assertTrue(next.effects.contains(PushEffect.InitService))
        assertEquals(PushState.Registered, next.state.status.state)
        assertEquals("device-1", next.state.status.deviceId)
    }

    @Test
    fun `start without a stored config stays out of the service`() {
        val next = reduce(PushModel(), PushEvent.Start(model(config = null), permissionGranted = true, runtimePrompt = true))

        assertFalse(next.effects.contains(PushEffect.InitService))
    }

    @Test
    fun `a cold start with a stored config clears the last process's failure state`() {
        val next = reduce(
            PushModel(),
            PushEvent.Start(
                model(status = PushStatus(PushState.ConfigFailed, failureKind = PushFailureKind.ServerError)),
                permissionGranted = true,
                runtimePrompt = true,
            ),
        )

        assertEquals(PushState.Unknown, next.state.status.state)
        assertTrue(next.effects.contains(PushEffect.InitService))
    }

    @Test
    fun `a cold start without a stored config keeps the last process's state`() {
        val next = reduce(
            PushModel(),
            PushEvent.Start(
                model(config = null, status = PushStatus(PushState.ConfigFailed, failureKind = PushFailureKind.ServerError)),
                permissionGranted = true,
                runtimePrompt = true,
            ),
        )

        assertEquals(PushState.ConfigFailed, next.state.status.state)
        assertFalse(next.effects.contains(PushEffect.InitService))
    }

    @Test
    fun `a late service start keeps the permission-missing a sync decided`() {
        val sync = reduce(model(), PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = true))

        val started = reduce(sync.state, PushEvent.ServiceStarted)

        // The start event already cleared the stale state; the late result may only record service-ok.
        assertEquals(PushState.PermissionMissing, started.state.status.state)
        assertTrue(started.codes().contains(PushDiagnostics.SERVICE_OK))
    }

    @Test
    fun `session ending unregisters the current row and stops the session`() {
        val next = reduce(model(deviceId = "device-1", lastSeenAt = "seen"), PushEvent.SessionEnding)

        assertTrue(next.effects.contains(PushEffect.UnregisterDevice("device-1")))
        assertNull(next.state.deviceId)
        assertEquals(PushState.NotSignedIn, next.state.status.state)
        assertFalse(next.state.sessionActive)
    }

    @Test
    fun `signed out cancels notifications and shows not signed in`() {
        val next = reduce(model(deviceId = "device-1"), PushEvent.SignedOut)

        assertTrue(next.effects.contains(PushEffect.CancelNotifications))
        assertEquals(PushState.NotSignedIn, next.state.status.state)
        assertFalse(next.state.sessionActive)
    }

    // -- no token ever leaks -------------------------------------------------------------------------------------

    @Test
    fun `no token ever reaches a status or a record field`() {
        val transitions = mutableListOf<PushTransition>()
        var current = reduce(model(lastToken = null), PushEvent.InitialSyncFinished(permissionGranted = true, runtimePrompt = true))
        transitions += current
        current = reduce(current.state, PushEvent.TokenGot(token)); transitions += current
        current = reduce(current.state, PushEvent.Registered("device-1", "seen")); transitions += current
        current = reduce(current.state, PushEvent.TokenRefreshed(token, permissionGranted = true)); transitions += current
        current = reduce(current.state, PushEvent.TokenFailed(PushFailure.of("IllegalStateException"))); transitions += current
        current = reduce(current.state, PushEvent.RegisterFailed(PushFailure.of("invalid_push_token"))); transitions += current
        current = reduce(current.state, PushEvent.UnregisterFailed(500)); transitions += current

        transitions.forEach { transition ->
            val status = transition.state.status
            listOfNotNull(status.state.name, status.deviceId, status.lastSeenAt, status.failureKind.name).forEach { value ->
                assertFalse(value.contains(token), "status leaked the token: $value")
            }
            transition.effects.filterIsInstance<PushEffect.Record>().forEach { record ->
                assertFalse(record.code.contains(token), "record code leaked the token")
                record.fields.forEach { (key, value) ->
                    assertFalse(key.contains(token), "record key leaked the token")
                    assertFalse(value.contains(token), "record value leaked the token")
                }
            }
        }
    }

    private companion object {
        const val INSTANCE = "https://dive.example"
    }
}
