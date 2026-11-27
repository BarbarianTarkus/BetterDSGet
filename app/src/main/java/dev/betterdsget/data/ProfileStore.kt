package dev.betterdsget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Profile(
    val address: String,
    val secure: Boolean = true,
    val account: String,
    /** Only stored when the user asked to be remembered; app-private storage. */
    val password: String? = null,
    /** Device token from a trusted login, reused to skip the OTP. */
    val deviceId: String? = null,
    /** DSM session id, kept so a restarted app keeps its session without the password. */
    val sid: String? = null,
)

private val Context.profileDataStore: DataStore<Preferences> by preferencesDataStore("profile")

/**
 * One NAS profile for now; multi-profile support lands with the profile switcher.
 * shortcut: single profile, upgrade when profiles need switching.
 */
class ProfileStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val profile: Flow<Profile?> = context.profileDataStore.data.map { prefs ->
        prefs[KEY_PROFILE]?.let { text ->
            runCatching { json.decodeFromString<Profile>(text) }.getOrNull()
        }
    }

    suspend fun save(profile: Profile) {
        context.profileDataStore.edit { it[KEY_PROFILE] = json.encodeToString(profile) }
    }

    suspend fun setSid(sid: String?) {
        val current = profile.first() ?: return
        save(current.copy(sid = sid))
    }

    suspend fun clear() {
        context.profileDataStore.edit { it.remove(KEY_PROFILE) }
    }

    fun readPin(pinKey: String): String? = pins.getString("pin:$pinKey", null)

    fun savePin(pinKey: String, pin: String) {
        pins.edit().putString("pin:$pinKey", pin).apply()
    }

    private val pins get() = context.getSharedPreferences("tls", Context.MODE_PRIVATE)

    private companion object {
        val KEY_PROFILE = stringPreferencesKey("profile")
    }
}
