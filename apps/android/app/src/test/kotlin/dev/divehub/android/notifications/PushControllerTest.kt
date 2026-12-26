package dev.divehub.android.notifications

import android.Manifest
import android.app.Application
import android.content.Context
import dev.divehub.api.models.ApiPushConfigGet200ResponseAndroid
import dev.divehub.shared.CachedMeStore
import dev.divehub.shared.ErrorCodes
import dev.divehub.shared.InstanceUrlStore
import dev.divehub.shared.SessionRepository
import dev.divehub.shared.TokenStore
import dev.divehub.shared.UserScopedStore
import dev.divehub.shared.diagnostics.DiagnosticCapture
import dev.divehub.shared.diagnostics.DiagnosticEntry
import dev.divehub.shared.diagnostics.DiagnosticLevel
import dev.divehub.shared.push.PushDiagnostics
import dev.divehub.shared.push.PushFailureKind
import dev.divehub.shared.push.PushModel
import dev.divehub.shared.push.PushRegistration
import dev.divehub.shared.push.PushState
import dev.divehub.shared.push.PushStatus
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Collections

/**
 * Seam 3 of the push lifecycle (ADR 0073, ADR 0085): the thin Android shell. These tests only check the wiring the
 * reducer's table tests cannot: SharedPreferences load/save, the permission and SDK reads becoming the right events,
 * the permission-request flow, and the diagnostics text with token scrubbing. The lifecycle itself lives in the
 * reducer's table tests.
 *
 * The shell runs its loop on a real dispatcher like the app does, so the `post`-based cases wait for the effect to
 * finish instead of peeking at a half-run transition.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PushControllerTest {
    private lateinit var context: Context
    private lateinit var preferences: PushPreferences

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        preferences = PushPreferences(context)
        preferences.clear()
    }

    @After
    fun tearDown() {
        preferences.clear()
    }

    @Test
    fun `the whole push model round-trips through SharedPreferences including a pending unregister`() {
        val model = PushModel(
            instanceUrl = INSTANCE,
            config = config(),
            deviceId = "device-1",
            lastSeenAt = "2026-11-28T10:00:00Z",
            lastToken = TOKEN_VALUE,
            permissionAsked = true,
            permissionGranted = true,
            pendingUnregister = "device-9",
            status = PushStatus(PushState.Registered, deviceId = "device-1", lastSeenAt = "2026-11-28T10:00:00Z"),
            sessionActive = true,
        )

        preferences.save(model)

        assertEquals(model, PushPreferences(context).load())
    }

    @Test
    fun `start restores the registered row and initialises Firebase from the stored config`() = runBlocking {
        preferences.save(
            PushModel(
                instanceUrl = INSTANCE,
                config = config(),
                deviceId = "device-9",
                lastSeenAt = "2026-11-27T10:00:00Z",
                status = PushStatus(PushState.Registered, deviceId = "device-9", lastSeenAt = "2026-11-27T10:00:00Z"),
            ),
        )
        val firebase = FakeFirebase()
        val controller = controller(firebase = firebase) { error("no request expected") }

        await("the restored registration") { controller.status.value.takeIf { it.state == PushState.Registered } }

        assertEquals("device-9", controller.status.value.deviceId)
        assertEquals("2026-11-27T10:00:00Z", controller.status.value.lastSeenAt)
        assertEquals(1, await("the service start") { firebase.initializations.takeIf { it == 1 } })
    }

    @Test
    fun `a pending unregister from the last process is retried at start`() = runBlocking {
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        preferences.save(
            PushModel(
                instanceUrl = INSTANCE,
                config = config(),
                lastToken = TOKEN_VALUE,
                pendingUnregister = "device-1",
                permissionGranted = false,
            ),
        )
        val paths = Collections.synchronizedList(mutableListOf<String>())
        val controller = controller { request ->
            paths += request.url.encodedPath
            respond("", HttpStatusCode.NoContent)
        }

        await("the retried delete") { paths.takeIf { it.contains("/api/devices/device-1") } }
        await("the pending row to clear") { preferences.load().takeIf { it.pendingUnregister == null } }

        assertEquals(PushState.Unknown, controller.status.value.state)
    }

    @Test
    fun `a granted permission registers after the first sync`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config(), lastToken = TOKEN_VALUE))
        val paths = Collections.synchronizedList(mutableListOf<Pair<HttpMethod, String>>())
        val controller = controller { request ->
            paths += request.method to request.url.encodedPath
            respondJson(DEVICE_JSON)
        }

        controller.onInitialSyncFinished()
        await("the registration") { controller.status.value.takeIf { it.state == PushState.Registered } }

        assertEquals(listOf(HttpMethod.Post to "/api/devices"), paths)
    }

    @Test
    fun `a denied permission is a status, not a registration attempt`() = runBlocking {
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config(), lastToken = TOKEN_VALUE))
        val paths = Collections.synchronizedList(mutableListOf<String>())
        val controller = controller { request ->
            paths += request.url.encodedPath
            respondJson(DEVICE_JSON)
        }

        controller.onInitialSyncFinished()
        await("the missing permission") { controller.status.value.takeIf { it.state == PushState.PermissionMissing } }

        assertTrue(paths.isEmpty())
    }

    @Test
    fun `the permission-request flow asks once and registers on a grant`() = runBlocking {
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config(), lastToken = TOKEN_VALUE))
        val controller = controller { respondJson(DEVICE_JSON) }

        controller.onInitialSyncFinished()
        // Android 13+ has a runtime grant, so the first sync asks for it once.
        await("the permission request") { controller.permissionRequest.value.takeIf { it } }
        assertEquals(PushState.PermissionMissing, controller.status.value.state)

        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        controller.onPermissionResult(granted = true)
        await("the registration") { controller.status.value.takeIf { it.state == PushState.Registered } }

        assertFalse(controller.permissionRequest.value)
    }

    @Test
    fun `an FCM token refresh is recorded and re-registers without the token in any entry`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config()))
        val diagnostics = RecordingDiagnostics()
        val controller = controller(diagnostics = diagnostics) { respondJson(DEVICE_JSON) }

        controller.onNewToken(TOKEN_VALUE)
        await("the registration") { controller.status.value.takeIf { it.state == PushState.Registered } }

        assertTrue(diagnostics.entries.any { it.code == PushDiagnostics.TOKEN_REFRESH })
        assertTrue(diagnostics.entries.any { it.code == PushDiagnostics.REGISTER_OK })
        assertTrue(diagnostics.entries.none { entry -> entry.values().any { it.contains(TOKEN_VALUE) } })
    }

    @Test
    fun `a broken config names the failing step in the diagnostic message`() = runBlocking {
        val diagnostics = RecordingDiagnostics()
        val controller = controller(diagnostics = diagnostics) { respond("", HttpStatusCode.InternalServerError) }

        controller.configure(INSTANCE)

        assertEquals(PushState.ConfigFailed, controller.status.value.state)
        val entry = diagnostics.entry(PushDiagnostics.CONFIG_FAILED)
        assertEquals("Push config request failed: ${ErrorCodes.SERVER_ERROR}", entry.message)
        assertEquals(ErrorCodes.SERVER_ERROR, entry.context["error"])
    }

    @Test
    fun `a token-shaped reason is masked in the diagnostic message`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config(), lastToken = TOKEN_VALUE))
        val diagnostics = RecordingDiagnostics()
        val controller = controller(diagnostics = diagnostics) {
            respondJson("""{"code":"$TOKEN_VALUE","message":"refused"}""", HttpStatusCode.BadRequest)
        }

        controller.registerNow()

        val entry = diagnostics.entry(PushDiagnostics.REGISTER_FAILED)
        assertEquals("Push registration failed: ***", entry.message)
        assertFalse(entry.message.orEmpty().contains(TOKEN_VALUE))
    }

    @Test
    fun `missing Play services is the Unsupported Debug state, not a crash`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE))
        val diagnostics = RecordingDiagnostics()
        val controller = controller(
            diagnostics = diagnostics,
            firebase = FakeFirebase(start = FirebaseStart.NoPlayServices, token = TokenResult.NotReady),
        ) { respondJson(CONFIG_JSON) }

        controller.configure(INSTANCE)

        assertEquals(PushState.Unsupported, controller.status.value.state)
        assertEquals(PushDiagnostics.UNSUPPORTED, diagnostics.entry(PushDiagnostics.UNSUPPORTED).code)
    }

    @Test
    fun `a failed Firebase start is the ServiceFailed Debug state with the error class`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE))
        val diagnostics = RecordingDiagnostics()
        val controller = controller(
            diagnostics = diagnostics,
            firebase = FakeFirebase(start = FirebaseStart.Failed("IllegalArgumentException", "bad project")),
        ) { respondJson(CONFIG_JSON) }

        controller.configure(INSTANCE)

        assertEquals(PushState.ServiceFailed, controller.status.value.state)
        assertEquals(PushFailureKind.Unknown, controller.status.value.failureKind)
        val entry = diagnostics.entry(PushDiagnostics.SERVICE_FAILED)
        assertEquals("Firebase initialization failed: IllegalArgumentException", entry.message)
        assertEquals("IllegalArgumentException", entry.context["error"])
    }

    @Test
    fun `a registration refused as sign-in required carries the typed sign-in kind`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config(), lastToken = TOKEN_VALUE))
        val diagnostics = RecordingDiagnostics()
        val controller = controller(diagnostics = diagnostics) {
            respondJson("""{"code":"${ErrorCodes.SIGN_IN_REQUIRED}","message":"Sign in required"}""", HttpStatusCode.Unauthorized)
        }

        controller.registerNow()
        await("the refused registration") { controller.status.value.takeIf { it.state == PushState.RegisterFailed } }

        assertEquals(PushFailureKind.SignInRequired, controller.status.value.failureKind)
        val entry = diagnostics.entry(PushDiagnostics.REGISTER_FAILED)
        assertEquals("Push registration failed: ${ErrorCodes.SIGN_IN_REQUIRED}", entry.message)
        assertEquals(ErrorCodes.SIGN_IN_REQUIRED, entry.context["error"])
    }

    @Test
    fun `an FCM service-not-available token failure carries the transient service kind`() = runBlocking {
        preferences.save(PushModel(instanceUrl = INSTANCE, config = config()))
        val diagnostics = RecordingDiagnostics()
        val controller = controller(
            diagnostics = diagnostics,
            firebase = FakeFirebase(
                token = TokenResult.Failed("FirebaseMessagingException", "SERVICE_NOT_AVAILABLE"),
            ),
        ) { respondJson(DEVICE_JSON) }

        controller.onInitialSyncFinished()
        await("the token failure") { controller.status.value.takeIf { it.state == PushState.TokenFailed } }

        assertEquals(PushFailureKind.ServiceUnavailable, controller.status.value.failureKind)
        val entry = diagnostics.entry(PushDiagnostics.TOKEN_FAILED)
        assertEquals("FCM token request failed: FirebaseMessagingException", entry.message)
        assertEquals("FirebaseMessagingException", entry.context["error"])
    }

    @Test
    fun `the debug build config disables push`() {
        assertFalse(dev.divehub.android.BuildConfig.PUSH_ENABLED)
    }

    @Test
    fun `a build without push never contacts the server or starts Firebase`() = runBlocking {
        val paths = Collections.synchronizedList(mutableListOf<String>())
        val firebase = FakeFirebase()
        val controller = controller(enabled = false, firebase = firebase) { request ->
            paths += request.url.encodedPath
            respondJson(DEVICE_JSON)
        }

        controller.onInstanceKnown(INSTANCE)
        controller.configure(INSTANCE)
        controller.onInitialSyncFinished()
        controller.onNewToken(TOKEN_VALUE)
        controller.registerNow(TOKEN_VALUE)
        controller.unregister()
        controller.onSignedOut()

        assertTrue("expected no push request, got $paths", paths.isEmpty())
        assertEquals(0, firebase.initializations)
        assertEquals(PushState.Unknown, controller.status.value.state)
        assertFalse(controller.permissionRequest.value)
    }

    private fun controller(
        diagnostics: DiagnosticCapture = RecordingDiagnostics(),
        firebase: FakeFirebase = FakeFirebase(),
        sessionToken: String? = "session-token",
        enabled: Boolean = true,
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): PushController {
        val session = SessionRepository(
            engine = MockEngine(handler),
            tokens = FakeTokenStore(sessionToken),
            instances = FakeInstanceStore(),
            userData = object : UserScopedStore {
                override suspend fun forget() = Unit
            },
            cachedMe = object : CachedMeStore {
                override suspend fun load(): String? = null
                override suspend fun save(meJson: String) = Unit
                override suspend fun clear() = Unit
            },
            versionName = "0.1.0-test",
        )
        return PushController(
            context = context,
            session = session,
            registration = PushRegistration(session.client),
            firebase = firebase,
            preferences = preferences,
            notifications = DiveNotifications(context),
            diagnostics = diagnostics,
            enabled = enabled,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }

    private fun MockRequestHandleScope.respondJson(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    /** Wait for the shell's background loop to reach [describe]; the loop runs on a real dispatcher like the app's. */
    private fun <T : Any> await(describe: String, block: () -> T?): T {
        val deadline = System.currentTimeMillis() + AWAIT_TIMEOUT_MILLIS
        while (System.currentTimeMillis() < deadline) {
            block()?.let { return it }
            Thread.sleep(AWAIT_POLL_MILLIS)
        }
        throw AssertionError("timed out waiting for $describe")
    }

    private fun config() = ApiPushConfigGet200ResponseAndroid(
        projectId = "dive-hub-test",
        applicationId = "1:2:android:abc",
        apiKey = "public-key",
        gcmSenderId = "42",
    )

    private class RecordingDiagnostics : DiagnosticCapture {
        val entries = Collections.synchronizedList(mutableListOf<DiagnosticEntry>())

        fun entry(code: String): DiagnosticEntry =
            entries.singleOrNull { it.code == code } ?: error("no single $code entry in ${entries.map { it.code }}")

        override fun record(
            level: DiagnosticLevel,
            code: String?,
            message: String?,
            context: Map<String, String>,
        ) {
            entries += DiagnosticEntry(
                occurredAt = "2026-11-28T12:00:00Z",
                level = level,
                code = code,
                message = message,
                context = context,
            )
        }
    }

    private class FakeFirebase(
        private val start: FirebaseStart = FirebaseStart.Ready,
        private val token: TokenResult = TokenResult.Acquired(TOKEN_VALUE),
    ) : PushFirebase {
        @Volatile
        var initializations = 0

        override fun initialize(): FirebaseStart {
            initializations += 1
            return start
        }

        override suspend fun token(): TokenResult = token

        override fun reset() = Unit
    }

    private class FakeTokenStore(private var token: String?) : TokenStore {
        override suspend fun load(): String? = token
        override suspend fun save(token: String) {
            this.token = token
        }
        override suspend fun clear() {
            token = null
        }
    }

    private class FakeInstanceStore : InstanceUrlStore {
        override suspend fun load(): String = INSTANCE
        override suspend fun save(url: String) = Unit
        override suspend fun clear() = Unit
    }

    private companion object {
        const val INSTANCE = "https://dive.example"
        const val AWAIT_TIMEOUT_MILLIS = 5_000L
        const val AWAIT_POLL_MILLIS = 10L
        val TOKEN_VALUE = "fcm-secret-token-" + "a".repeat(80)
        const val CONFIG_JSON = """{"android":{"projectId":"dive-hub-test","applicationId":"1:2:android:abc","apiKey":"public-key","gcmSenderId":"42"}}"""
        const val DEVICE_JSON = """{"id":"device-1","platform":"android","createdAt":"2026-11-28T10:00:00Z","lastSeenAt":"2026-11-28T10:00:00Z"}"""
    }
}

/** Every text the diagnostics buffer could hold for an entry: its message and context values. */
private fun DiagnosticEntry.values(): List<String> =
    listOfNotNull(message) + context.values
