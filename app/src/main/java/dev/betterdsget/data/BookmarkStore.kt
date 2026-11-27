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
data class Bookmark(val title: String, val url: String)

private val Context.bookmarkDataStore: DataStore<Preferences> by preferencesDataStore("bookmarks")

/** Browser bookmarks, newest first, kept on the device only. */
class BookmarkStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val bookmarks: Flow<List<Bookmark>> = context.bookmarkDataStore.data.map { prefs ->
        prefs[KEY]?.let { text ->
            runCatching { json.decodeFromString<List<Bookmark>>(text) }.getOrNull()
        }.orEmpty()
    }

    /** Adds or replaces the bookmark for [bookmark]'s URL. */
    suspend fun add(bookmark: Bookmark) {
        val others = bookmarks.first().filterNot { it.url == bookmark.url }
        put(listOf(bookmark) + others)
    }

    suspend fun remove(url: String) {
        put(bookmarks.first().filterNot { it.url == url })
    }

    private suspend fun put(list: List<Bookmark>) {
        context.bookmarkDataStore.edit { it[KEY] = json.encodeToString(list) }
    }

    private companion object {
        val KEY = stringPreferencesKey("bookmarks")
    }
}
