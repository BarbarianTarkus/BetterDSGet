package dev.betterdsget.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.watchDataStore by preferencesDataStore("task_watch")

/**
 * Remembers the last status seen for each task so the background check can tell a
 * completion from a task that was already finished when it first saw it.
 */
class TaskWatchStore(private val context: Context) {

    suspend fun known(): Map<String, String> {
        val raw = context.watchDataStore.data.first()[KEY].orEmpty()
        if (raw.isBlank()) return emptyMap()
        return raw.lineSequence()
            .mapNotNull { line -> line.split('\t').takeIf { it.size == 2 } }
            .associate { (id, status) -> id to status }
    }

    suspend fun save(statuses: Map<String, String>) {
        val raw = statuses.entries.joinToString("\n") { (id, status) -> "$id\t$status" }
        context.watchDataStore.edit { it[KEY] = raw }
    }

    private companion object {
        val KEY = stringPreferencesKey("statuses")
    }
}
