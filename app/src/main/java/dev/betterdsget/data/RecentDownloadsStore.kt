package dev.betterdsget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.betterdsget.dsm.api.DsTask
import kotlinx.coroutines.flow.Flow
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
                createTime = task.additional?.detail?.create_time ?: 0L,
                status = task.status,
            )
        }

/** Most recent completed or seeding downloads cached for the home-screen widget. */
class RecentDownloadsStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val items: Flow<List<RecentDownloadItem>> = context.recentDownloadsDataStore.data.map { prefs ->
        prefs[KEY]?.let { text ->
            runCatching { json.decodeFromString<List<RecentDownloadItem>>(text) }.getOrNull()
        }.orEmpty()
    }

    suspend fun save(items: List<RecentDownloadItem>) {
        context.recentDownloadsDataStore.edit { it[KEY] = json.encodeToString(items) }
    }

    private companion object {
        val KEY = stringPreferencesKey("items")
    }
}
