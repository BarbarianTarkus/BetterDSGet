package dev.betterdsget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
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
) {
    /** One profile per account on a NAS address. */
    val id: String get() = "$account@$address"
}


private val Context.profileDataStore: DataStore<Preferences> by preferencesDataStore("profile")

/** NAS accounts the app can switch between, with the one that is currently signed in. */
class ProfileStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val stored: Flow<ProfileSet> = context.profileDataStore.data.map { prefs ->
        prefs[KEY_PROFILES]?.let { ProfileCodec.decode(json, it) } ?: ProfileSet()
    }

    val profiles: Flow<List<Profile>> = stored.map { it.items }

    val activeId: Flow<String?> = stored.map { it.active }

    val profile: Flow<Profile?> = stored.map { set ->
        set.items.firstOrNull { it.id == set.active }
    }

    /** Adds or updates a profile and makes it the active one. */
    suspend fun save(profile: Profile) {
        update { set ->
            val items = set.items.filterNot { it.id == profile.id } + profile
            set.copy(active = profile.id, items = items)
        }
    }

    suspend fun setActive(id: String?) = update { it.copy(active = id) }

    suspend fun remove(id: String) = update { set ->
        val items = set.items.filterNot { it.id == id }
        set.copy(active = if (set.active == id) items.lastOrNull()?.id else set.active, items = items)
    }

    /** Records the live session on the active profile, or forgets it when [sid] is null. */
    suspend fun setSid(sid: String?) = update { set ->
        set.copy(
            items = set.items.map { if (it.id == set.active) it.copy(sid = sid) else it },
        )
    }

    fun readPin(pinKey: String): String? = pins.getString("pin:$pinKey", null)

    fun savePin(pinKey: String, pin: String) {
        pins.edit().putString("pin:$pinKey", pin).apply()
    }

    private suspend fun update(block: (ProfileSet) -> ProfileSet) {
        context.profileDataStore.edit { prefs ->
            val current = prefs[KEY_PROFILES]?.let { ProfileCodec.decode(json, it) } ?: ProfileSet()
            prefs[KEY_PROFILES] = ProfileCodec.encode(json, block(current))
        }
    }



    private val pins get() = context.getSharedPreferences("tls", Context.MODE_PRIVATE)

    private companion object {
        val KEY_PROFILES = stringPreferencesKey("profile")
    }
}
