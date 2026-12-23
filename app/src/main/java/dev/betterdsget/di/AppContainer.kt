package dev.betterdsget.di

import android.content.Context
import dev.betterdsget.data.AppLockStore
import dev.betterdsget.data.BookmarkStore
import dev.betterdsget.data.BrowserHistoryStore
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.NasDiscovery
import dev.betterdsget.data.PreferencesStore
import dev.betterdsget.data.ProfileStore
import dev.betterdsget.data.RecentDownloadsStore
import dev.betterdsget.data.TaskSummaryStore
import dev.betterdsget.data.TaskWatchStore
import kotlinx.coroutines.CoroutineScope

/**
 * Manual dependency container. Repositories and the DSM client are added here
 * as milestones land; screens read them from [LocalAppContainer].
 */
class AppContainer(
    val appScope: CoroutineScope,
    context: Context,
    deviceName: String,
) {
    val profileStore = ProfileStore(context)
    val nasDiscovery = NasDiscovery(context)

    val bookmarks = BookmarkStore(context)

    val browserHistory = BrowserHistoryStore(context)

    val appLock = AppLockStore(context)

    val dsmRepository = DsmRepository(profileStore, deviceName)

    val taskWatch = TaskWatchStore(context)

    val taskSummary = TaskSummaryStore(context)

    val recentDownloads = RecentDownloadsStore(context)

    val preferences = PreferencesStore(context)
}
