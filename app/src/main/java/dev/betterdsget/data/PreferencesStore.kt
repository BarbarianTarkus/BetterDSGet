package dev.betterdsget.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesDataStore by preferencesDataStore("app_preferences")

/**
 * Polling intervals for foreground task list updates. [MANUAL] disables automatic polling.
 */
enum class PollInterval(val millis: Long?) {
    FAST_3S(3_000L),
    NORMAL_5S(5_000L),
    SLOW_15S(15_000L),
    MANUAL(null),
}

/**
 * Light/dark behavior for the app theme.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * User-configurable app behavior, notification, and task list preferences.
 */
data class AppPreferences(
    val pollInterval: PollInterval = PollInterval.FAST_3S,
    val notifyCompleted: Boolean = true,
    val notifyFailed: Boolean = true,
    val hideFinishedInBadge: Boolean = false,
    val defaultFilter: String = "ALL",
    val showEmuleTasks: Boolean = false,
    val showBtSearch: Boolean = false,
    val defaultSort: String = "DATE",
    val sortAscending: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val oledMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val browserHomeUrl: String = "",
    val recentFolders: List<String> = emptyList(),
    val titleTags: List<TitleTag> = emptyList(),
)

/**
 * Persists [AppPreferences] in Jetpack DataStore.
 */
class PreferencesStore(private val context: Context) {

    val preferences: Flow<AppPreferences> = context.appPreferencesDataStore.data.map { prefs ->
        val intervalName = prefs[POLL_INTERVAL]
        val interval = PollInterval.entries.firstOrNull { it.name == intervalName } ?: PollInterval.FAST_3S
        val modeName = prefs[THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        AppPreferences(
            pollInterval = interval,
            notifyCompleted = prefs[NOTIFY_COMPLETED] ?: true,
            notifyFailed = prefs[NOTIFY_FAILED] ?: true,
            hideFinishedInBadge = prefs[HIDE_FINISHED_IN_BADGE] ?: false,
            defaultFilter = prefs[DEFAULT_FILTER] ?: "ALL",
            showEmuleTasks = prefs[SHOW_EMULE_TASKS] ?: false,
            showBtSearch = prefs[SHOW_BT_SEARCH] ?: false,
            defaultSort = prefs[DEFAULT_SORT] ?: "DATE",
            sortAscending = prefs[SORT_ASCENDING] ?: false,
            confirmBeforeDelete = prefs[CONFIRM_BEFORE_DELETE] ?: true,
            oledMode = prefs[OLED_MODE] ?: false,
            themeMode = themeMode,
            browserHomeUrl = prefs[BROWSER_HOME_URL] ?: "",
            recentFolders = parseRecentFolders(prefs[RECENT_FOLDERS]),
            titleTags = TitleTagCodec.decode(prefs[TITLE_TAGS]),
        )
    }

    suspend fun setPollInterval(interval: PollInterval) {
        context.appPreferencesDataStore.edit { it[POLL_INTERVAL] = interval.name }
    }

    suspend fun setNotifyCompleted(enabled: Boolean) {
        context.appPreferencesDataStore.edit { it[NOTIFY_COMPLETED] = enabled }
    }

    suspend fun setNotifyFailed(enabled: Boolean) {
        context.appPreferencesDataStore.edit { it[NOTIFY_FAILED] = enabled }
    }

    suspend fun setHideFinishedInBadge(hide: Boolean) {
        context.appPreferencesDataStore.edit { it[HIDE_FINISHED_IN_BADGE] = hide }
    }

    suspend fun setTaskFilter(filter: String) {
        context.appPreferencesDataStore.edit { it[DEFAULT_FILTER] = filter }
    }

    suspend fun setShowEmuleTasks(show: Boolean) {
        context.appPreferencesDataStore.edit { it[SHOW_EMULE_TASKS] = show }
    }

    suspend fun setShowBtSearch(show: Boolean) {
        context.appPreferencesDataStore.edit { it[SHOW_BT_SEARCH] = show }
    }

    suspend fun setTaskSort(sort: String, ascending: Boolean) {
        context.appPreferencesDataStore.edit {
            it[DEFAULT_SORT] = sort
            it[SORT_ASCENDING] = ascending
        }
    }

    suspend fun setConfirmBeforeDelete(confirm: Boolean) {
        context.appPreferencesDataStore.edit { it[CONFIRM_BEFORE_DELETE] = confirm }
    }

    suspend fun setOledMode(enabled: Boolean) {
        context.appPreferencesDataStore.edit { it[OLED_MODE] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appPreferencesDataStore.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setBrowserHomeUrl(url: String) {
        context.appPreferencesDataStore.edit { it[BROWSER_HOME_URL] = url }
    }

    suspend fun setTitleTags(tags: List<TitleTag>) {
        context.appPreferencesDataStore.edit { it[TITLE_TAGS] = TitleTagCodec.encode(tags) }
    }

    /**
     * Prepends [path] (trimmed, if non-blank) to the deduplicated recent folders list,
     * keeping at most [MAX_RECENT_FOLDERS] entries.
     */
    suspend fun addRecentFolder(path: String) {
        val trimmed = path.trim()
        if (trimmed.isBlank()) return
        context.appPreferencesDataStore.edit { prefs ->
            val existing = parseRecentFolders(prefs[RECENT_FOLDERS])
            val updated = (listOf(trimmed) + existing.filterNot { it == trimmed })
                .take(MAX_RECENT_FOLDERS)
            prefs[RECENT_FOLDERS] = updated.joinToString("\n")
        }
    }

    private fun parseRecentFolders(raw: String?): List<String> =
        raw?.lineSequence()
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.take(MAX_RECENT_FOLDERS)
            ?.toList()
            ?: emptyList()

    private companion object {
        const val MAX_RECENT_FOLDERS = 8
        val POLL_INTERVAL = stringPreferencesKey("poll_interval")
        val NOTIFY_COMPLETED = booleanPreferencesKey("notify_completed")
        val NOTIFY_FAILED = booleanPreferencesKey("notify_failed")
        val HIDE_FINISHED_IN_BADGE = booleanPreferencesKey("hide_finished_in_badge")
        val DEFAULT_FILTER = stringPreferencesKey("default_filter")
        val SHOW_EMULE_TASKS = booleanPreferencesKey("show_emule_tasks")
        val SHOW_BT_SEARCH = booleanPreferencesKey("show_bt_search")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val OLED_MODE = booleanPreferencesKey("oled_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BROWSER_HOME_URL = stringPreferencesKey("browser_home_url")
        val RECENT_FOLDERS = stringPreferencesKey("recent_folders")
        val TITLE_TAGS = stringPreferencesKey("title_tags")
    }
}
