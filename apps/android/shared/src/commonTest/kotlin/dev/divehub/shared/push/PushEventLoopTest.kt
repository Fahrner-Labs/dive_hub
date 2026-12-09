package dev.divehub.shared.push

import dev.divehub.api.models.ApiPushConfigGet200ResponseAndroid
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Seam 2 of the push lifecycle (ADR 0073, ADR 0085): the serial event loop. A fake runner stands in for the platform, so
 * every test runs on the test dispatcher with no real delays and the races are deterministic.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PushEventLoopTest {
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

    private fun name(effect: PushEffect): String = when (effect) {
        is PushEffect.FetchConfig -> "FetchConfig"
        is PushEffect.InitService -> "InitService"
        is PushEffect.ResetService -> "ResetService"
        is PushEffect.GetToken -> "GetToken"
        is PushEffect.RegisterToken -> "RegisterToken"
        is PushEffect.UnregisterDevice -> "UnregisterDevice"
        is PushEffect.AskPermission -> "AskPermission"
        is PushEffect.SaveState -> "SaveState"
        is PushEffect.ClearState -> "ClearState"
        is PushEffect.CancelNotifications -> "CancelNotifications"
        is PushEffect.Record -> "Record"
    }

    // -- handle awaits the whole subtree; post does not ------------------------------------------------------------

    @Test
    fun `handle returns only after the event's effects and their follow-ups are done`() = runTest {
        val fetched = CompletableDeferred<Unit>()
        val ran = mutableListOf<String>()
        val runner = PushEffectRunner { effect, _ ->
            ran += name(effect)
            when (effect) {
                is PushEffect.FetchConfig -> {
                    fetched.await()
                    PushEvent.ConfigFetched(config())
                }
                is PushEffect.InitService -> PushEvent.ServiceStarted
                else -> null
            }
        }
        val loop = PushEventLoop(runner, backgroundScope, model(config = null))

        var returned = false
        val handling = launch {
            loop.handle(PushEvent.Configure(INSTANCE))
            returned = true
        }
        runCurrent()

        // The config fetch is still in flight, and its InitService follow-up has not run yet.
        assertFalse(returned)
        assertEquals(listOf("FetchConfig"), ran)

        fetched.complete(Unit)
        handling.join()

        // Every effect the fetch triggered ran before handle returned.
        assertTrue(returned)
        assertTrue(ran.contains("FetchConfig"))
        assertTrue(ran.contains("InitService"))
        assertEquals(PushState.Unknown, loop.status.value.state)
    }

    @Test
    fun `post returns without waiting for the event's effects`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val ran = mutableListOf<String>()
        val runner = PushEffectRunner { effect, _ ->
            ran += name(effect)
            when (effect) {
                is PushEffect.RegisterToken -> {
                    gate.await()
                    PushEvent.Registered("device-1", "seen")
                }
                else -> null
            }
        }
        val loop = PushEventLoop(runner, backgroundScope, model(lastToken = token))

        loop.post(PushEvent.RegisterRequested(token = token, permissionGranted = true))
        runCurrent()

        // post returned while the register is still in flight; the loop, not the caller, is waiting on it.
        assertTrue(ran.contains("RegisterToken"))
        assertFalse(gate.isCompleted)

        gate.complete(Unit)
        runCurrent()

        assertEquals(PushState.Registered, loop.status.value.state)
        assertEquals("device-1", loop.status.value.deviceId)
    }

    @Test
    fun `a loop cancelled before it starts fails a queued handle instead of hanging`() = runTest {
        val loopJob = Job()
        val loopScope = CoroutineScope(coroutineContext + loopJob)
        val loop = PushEventLoop(PushEffectRunner { _, _ -> null }, loopScope, model())
        val handling = async { runCatching { loop.handle(PushEvent.SignedOut) } }

        // The consumer has not been dispatched yet; the completion handler must still drain and close the inbox.
        loopJob.cancel()
        runCurrent()

        assertTrue(handling.isCompleted)
        assertTrue(handling.getCompleted().isFailure)
    }

    @Test
    fun `a loop on an already-cancelled scope fails a handle instead of hanging`() = runTest {
        val loopJob = Job().apply { cancel() }
        val loop = PushEventLoop(
            PushEffectRunner { _, _ -> null },
            CoroutineScope(coroutineContext + loopJob),
            model(),
        )
        val handling = async { runCatching { loop.handle(PushEvent.SignedOut) } }

        runCurrent()

        assertTrue(handling.isCompleted)
        assertTrue(handling.getCompleted().isFailure)
    }

    // -- ordering and serialisation ------------------------------------------------------------------------------
    @Test
    fun `cancelling the loop fails every pending handle instead of hanging`() = runTest {
        val loopJob = Job()
        val loopScope = CoroutineScope(coroutineContext + loopJob)
        val loop = PushEventLoop(
            PushEffectRunner { _, _ -> awaitCancellation() },
            loopScope,
            model(),
        )
        // The first event is mid-effect; the second is queued behind it and never gets processed.
        val inFlight = async { runCatching { loop.handle(PushEvent.SignedOut) } }
        runCurrent()
        val queued = async { runCatching { loop.handle(PushEvent.SignedOut) } }
        runCurrent()
        assertFalse(inFlight.isCompleted)
        assertFalse(queued.isCompleted)

        loopJob.cancel()
        runCurrent()

        assertTrue(inFlight.isCompleted)
        assertTrue(queued.isCompleted)
        assertTrue(inFlight.getCompleted().isFailure)
        assertTrue(queued.getCompleted().isFailure)
    }


    @Test
    fun `effect results come back as events in order`() = runTest {
        val ran = mutableListOf<String>()
        fun label(effect: PushEffect): String =
            if (effect is PushEffect.Record) "Record:${effect.code}" else name(effect)
        val runner = PushEffectRunner { effect, _ ->
            ran += label(effect)
            when (effect) {
                is PushEffect.InitService -> PushEvent.ServiceStarted
                is PushEffect.UnregisterDevice -> PushEvent.Unregistered
                is PushEffect.RegisterToken -> PushEvent.Registered("device-2", "seen")
                else -> null
            }
        }
        val loaded = model(deviceId = null, pendingUnregister = "device-1", lastToken = token)
        val loop = PushEventLoop(runner, backgroundScope, PushModel())

        loop.handle(PushEvent.Start(loaded, permissionGranted = true, runtimePrompt = true))

        // Start asks for InitService then UnregisterDevice; the Unregistered result resumes the register.
        assertEquals(
            listOf("InitService", "UnregisterDevice", "RegisterToken"),
            ran.filter { it == "InitService" || it == "UnregisterDevice" || it == "RegisterToken" },
        )
        // The ServiceStarted result (which records service-ok) is reduced before the Unregistered result. If the loop
        // reduced the queued results in reverse order, RegisterToken would be invoked first and this fails.
        assertEquals(
            listOf("Record:${PushDiagnostics.SERVICE_OK}", "RegisterToken"),
            ran.filter { it == "Record:${PushDiagnostics.SERVICE_OK}" || it == "RegisterToken" },
        )
        assertEquals(PushState.Registered, loop.status.value.state)
        assertEquals("device-2", loop.status.value.deviceId)
        assertNull(loop.status.value.reason)
    }

    @Test
    fun `events are processed one at a time without interleaving`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val ran = mutableListOf<String>()
        val runner = PushEffectRunner { effect, _ ->
            ran += name(effect)
            when (effect) {
                is PushEffect.FetchConfig -> {
                    gate.await()
                    PushEvent.ConfigFetched(config())
                }
                else -> null
            }
        }
        val loop = PushEventLoop(runner, backgroundScope, model(config = null))

        loop.post(PushEvent.Configure(INSTANCE))
        runCurrent()
        assertEquals(listOf("FetchConfig"), ran)

        // The second event is queued while the first is still in flight; it must not start.
        loop.post(PushEvent.SignedOut)
        runCurrent()
        assertEquals(listOf("FetchConfig"), ran)

        gate.complete(Unit)
        runCurrent()

        // The queued sign-out ran, but only after the fetch it was waiting behind.
        assertTrue(ran.contains("CancelNotifications"))
        assertTrue(ran.indexOf("CancelNotifications") > ran.indexOf("FetchConfig"))
    }

    // -- K2: a register in flight when sign-out arrives ----------------------------------------------------------

    @Test
    fun `a register in flight when signed out arrives does not end Registered`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val runner = PushEffectRunner { effect, _ ->
            when (effect) {
                is PushEffect.RegisterToken -> {
                    gate.await()
                    PushEvent.Registered("device-1", "seen")
                }
                else -> null
            }
        }
        val loop = PushEventLoop(runner, backgroundScope, model(lastToken = token))
        val emitted = mutableListOf<PushStatus>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            loop.status.collect { emitted += it }
        }

        loop.post(PushEvent.RegisterRequested(token = token, permissionGranted = true))
        runCurrent()
        // Sign-out arrives while the register effect is still suspended.
        loop.post(PushEvent.SignedOut)
        runCurrent()

        gate.complete(Unit)
        runCurrent()

        // The late Registered result is ignored before it can change the status: it is never emitted.
        assertEquals(PushState.NotSignedIn, loop.status.value.state)
        assertNull(loop.status.value.deviceId)
        assertTrue(emitted.none { it.state == PushState.Registered }, "emitted $emitted")
        assertEquals(PushState.NotSignedIn, emitted.last().state)
    }

    // -- the read-only flows -------------------------------------------------------------------------------------

    @Test
    fun `the runner is given the model a SaveState effect should persist`() = runTest {
        var saved: PushModel? = null
        val runner = PushEffectRunner { effect, state ->
            if (effect is PushEffect.SaveState) saved = state
            null
        }
        val loop = PushEventLoop(runner, backgroundScope, model(lastToken = null))

        loop.handle(PushEvent.TokenGot(token))

        // TokenGot saves after setting the token, so the shell persists the post-transition model.
        assertEquals(token, saved?.lastToken)
    }

    @Test
    fun `the status flow shows what the reducer decides`() = runTest {
        val loop = PushEventLoop(PushEffectRunner { _, _ -> null }, backgroundScope, PushModel())
        val restored = model(deviceId = "device-1", lastSeenAt = "2026-12-09T10:00:00Z")

        loop.handle(PushEvent.Start(restored, permissionGranted = true, runtimePrompt = true))

        assertEquals(PushState.Registered, loop.status.value.state)
        assertEquals("device-1", loop.status.value.deviceId)
        assertEquals("2026-12-09T10:00:00Z", loop.status.value.lastSeenAt)
    }

    @Test
    fun `the permission-request flow follows the reducer's ask and the answer`() = runTest {
        val loop = PushEventLoop(
            PushEffectRunner { _, _ -> null },
            backgroundScope,
            model(permissionGranted = false, permissionAsked = false),
        )
        assertFalse(loop.permissionRequest.value)

        loop.handle(PushEvent.InitialSyncFinished(permissionGranted = false, runtimePrompt = true))
        assertTrue(loop.permissionRequest.value)
        assertEquals(PushState.PermissionMissing, loop.status.value.state)

        loop.handle(PushEvent.PermissionResult(granted = true))
        assertFalse(loop.permissionRequest.value)
    }

    private companion object {
        const val INSTANCE = "https://dive.example"
    }
}
