package dev.betterdsget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.betterdsget.dsm.api.DsTask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RecentDownloadItem(
    val id: String,
    val title: String,
    val size: Long,
    val createTime: Long,
    val status: String,
)

private val Context.recentDownloadsDataStore: DataStore<Preferences> by preferencesDataStore("recent_downloads")

private val RECENT_STATUSES = setOf("finished", "seeding")

fun List<DsTask>.toRecentDownloads(limit: Int = 10): List<RecentDownloadItem> =
    filter { it.status in RECENT_STATUSES }
        .sortedByDescending { it.additional?.detail?.create_time ?: 0L }
        .take(limit)
        .map { task ->
            RecentDownloadItem(
                id = task.id,
                title = task.title,
                size = task.size,
                createTime = task.createTime,
                status = task.status,
            )
        }

/**
 * Cached entries for tasks the NAS still lists, then older entries it no longer does
 * (cleared or deleted finished tasks), so the widget keeps a recent history.
 */
internal fun mergeRecentDownloads(
    previous: List<RecentDownloadItem>,
    incoming: List<RecentDownloadItem>,
    limit: Int = 10,
): List<RecentDownloadItem> =
    (incoming + previous)
        .distinctBy { it.id }
        .sortedByDescending { it.createTime }
        .take(limit)

/** Most recent completed or seeding downloads cached for the home-screen widget. */
class RecentDownloadsStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val items: Flow<List<RecentDownloadItem>> = context.recentDownloadsDataStore.data.map { prefs ->
        prefs[KEY]?.let { text ->
            runCatching { json.decodeFromString<List<RecentDownloadItem>>(text) }.getOrNull()
        }.orEmpty()
    }

    /** Merges [incoming] into the cache; returns true when the widget should be refreshed. */
    suspend fun save(incoming: List<RecentDownloadItem>): Boolean {
        val previous = runCatching { items.first() }.getOrDefault(emptyList())
        val merged = mergeRecentDownloads(previous, incoming)
        if (merged == previous) return false
        context.recentDownloadsDataStore.edit { it[KEY] = json.encodeToString(merged) }
        return true
    }

    suspend fun clear() {
        context.recentDownloadsDataStore.edit { it.remove(KEY) }
    }

    private companion object {
        val KEY = stringPreferencesKey("items")
    }
}
