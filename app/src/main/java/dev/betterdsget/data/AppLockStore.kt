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

/**
 * Simple numeric passcode gate. Only the hash is stored, and the lock is checked on a cold start.
 * shortcut: no auto-lock after backgrounding and no biometric unlock, add when users ask for it.
 */
class AppLockStore(private val context: Context) {

    val enabled: Flow<Boolean> = context.lockDataStore.data.map { it[ENABLED] ?: false }

    suspend fun isEnabled(): Boolean = enabled.first()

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
    }
}
