package dev.betterdsget.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.summaryDataStore by preferencesDataStore("task_summary")

/** "active|finished|paused|total" from the last background check; read by the widget. */
class TaskSummaryStore(private val context: Context) {

    val summary: Flow<String?> = context.summaryDataStore.data.map { it[KEY] }

    suspend fun save(value: String) {
        context.summaryDataStore.edit { it[KEY] = value }
    }

    private companion object {
        val KEY = stringPreferencesKey("summary")
    }
}
