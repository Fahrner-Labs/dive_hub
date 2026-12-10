package dev.divehub.android.notifications

import android.content.Context
import dev.divehub.api.models.ApiPushConfigGet200ResponseAndroid
import dev.divehub.shared.push.PushModel
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The reducer's persisted copy: the whole [PushModel], including the pending unregister, so a restart resumes the
 * retry. Nothing here is a secret; the send credential never leaves the server (ADR 0085).
 *
 * The shell runs the reducer's save-state effect through this class and loads it into the start event; the reducer never
 * touches SharedPreferences. The narrow accessors below exist for Firebase, which only needs the stored project.
 */
internal class PushPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("divehub.push", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }

    /** The persisted model, or an empty one on a first start or an unreadable entry. */
    fun load(): PushModel {
        val stored = preferences.getString(KEY_STATE, null) ?: return PushModel()
        return try {
            json.decodeFromString<PushModel>(stored)
        } catch (_: Exception) {
            PushModel()
        }
    }

    /** Persist the reducer's model after a transition; the save-state effect calls this. */
    fun save(model: PushModel) {
        preferences.edit().putString(KEY_STATE, json.encodeToString(model)).apply()
    }

    /** Forget everything (an instance switch): the clear-state effect calls this. */
    fun clear() {
        preferences.edit().remove(KEY_STATE).apply()
    }

    /** The public Firebase config the runtime app is built from. */
    fun config(): ApiPushConfigGet200ResponseAndroid? = load().config

    /** The instance the stored config belongs to; [FirebaseRuntime] keys the runtime app by it. */
    val instanceUrl: String?
        get() = load().instanceUrl

    /** Keep the public config for [instanceUrl]; a different instance drops the previous one's row. */
    fun saveConfig(instanceUrl: String, config: ApiPushConfigGet200ResponseAndroid) {
        update { model ->
            if (instanceUrl != model.instanceUrl) {
                model.copy(
                    instanceUrl = instanceUrl,
                    config = config,
                    deviceId = null,
                    lastSeenAt = null,
                    lastToken = null,
                    pendingUnregister = null,
                )
            } else {
                model.copy(instanceUrl = instanceUrl, config = config)
            }
        }
    }

    /** Push is off on the instance: forget the Firebase config so no stale project is initialized. */
    fun clearConfig() {
        update { it.copy(config = null, instanceUrl = null, deviceId = null, lastSeenAt = null) }
    }

    /** Drop the row and token (a different instance or a test teardown). */
    fun clearRegistration() {
        update {
            it.copy(deviceId = null, lastSeenAt = null, lastToken = null, pendingUnregister = null)
        }
    }

    private fun update(transform: (PushModel) -> PushModel) {
        save(transform(load()))
    }

    private companion object {
        const val KEY_STATE = "push_state"
    }
}
