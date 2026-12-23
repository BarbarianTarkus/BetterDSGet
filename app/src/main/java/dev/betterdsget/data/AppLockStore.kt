package dev.betterdsget.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.lockDataStore by preferencesDataStore("app_lock")

/** How long the app may stay in the background before the PIN is required again. */
enum class LockTimeout(val millis: Long) {
    IMMEDIATELY(0L),
    ONE_MINUTE(60_000L),
    TWO_MINUTES(120_000L),
    FIVE_MINUTES(300_000L),
    TEN_MINUTES(600_000L),
    THIRTY_MINUTES(1_800_000L),
}

internal fun shouldRelock(backgroundedAt: Long?, now: Long, timeout: LockTimeout): Boolean {
    if (backgroundedAt == null) return false
    return timeout == LockTimeout.IMMEDIATELY || now - backgroundedAt >= timeout.millis
}

/**
 * Simple numeric passcode gate. Only the hash is stored; the lock is checked on a cold
 * start and when returning from the background after [timeout].
 */
class AppLockStore(private val context: Context) {

    val enabled: Flow<Boolean> = context.lockDataStore.data.map { it[ENABLED] ?: false }

    val timeout: Flow<LockTimeout> = context.lockDataStore.data.map { prefs ->
        prefs[TIMEOUT]?.let { name -> LockTimeout.entries.firstOrNull { it.name == name } }
            ?: LockTimeout.FIVE_MINUTES
    }

    suspend fun isEnabled(): Boolean = enabled.first()

    suspend fun setTimeout(timeout: LockTimeout) {
        context.lockDataStore.edit { it[TIMEOUT] = timeout.name }
    }

    suspend fun setPin(pin: String) {
        context.lockDataStore.edit {
            it[ENABLED] = true
            it[HASH] = hash(pin)
        }
    }

    suspend fun disable() {
        context.lockDataStore.edit {
            it[ENABLED] = false
            it.remove(HASH)
        }
    }

    suspend fun check(pin: String): Boolean {
        val stored = context.lockDataStore.data.first()[HASH] ?: return false
        return stored == hash(pin)
    }

    private fun hash(pin: String): String =
        MessageDigest.getInstance("SHA-256").digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val HASH = stringPreferencesKey("pin_hash")
        val TIMEOUT = stringPreferencesKey("lock_timeout")
    }
}
