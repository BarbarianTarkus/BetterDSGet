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
data class HistoryEntry(val title: String, val url: String, val visitedAt: Long)

internal fun addHistory(
    current: List<HistoryEntry>,
    entry: HistoryEntry,
    limit: Int = 100,
): List<HistoryEntry> =
    (listOf(entry) + current.filterNot { it.url == entry.url }).take(limit)

private val Context.browserHistoryDataStore: DataStore<Preferences> by preferencesDataStore("browser_history")

/** Browsing history, newest first, kept on the device only. */
class BrowserHistoryStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val history: Flow<List<HistoryEntry>> = context.browserHistoryDataStore.data.map { prefs ->
        prefs[KEY]?.let { text ->
            runCatching { json.decodeFromString<List<HistoryEntry>>(text) }.getOrNull()
        }.orEmpty()
    }

    suspend fun add(entry: HistoryEntry) {
        put(addHistory(history.first(), entry))
    }

    suspend fun remove(url: String) {
        put(history.first().filterNot { it.url == url })
    }

    suspend fun clear() {
        context.browserHistoryDataStore.edit { it.remove(KEY) }
    }

    private suspend fun put(list: List<HistoryEntry>) {
        context.browserHistoryDataStore.edit { it[KEY] = json.encodeToString(list) }
    }

    private companion object {
        val KEY = stringPreferencesKey("history")
    }
}
