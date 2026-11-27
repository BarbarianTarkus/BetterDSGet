package dev.betterdsget.di

import android.content.Context
import dev.betterdsget.data.BookmarkStore
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.ProfileStore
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

    val bookmarks = BookmarkStore(context)

    val dsmRepository = DsmRepository(profileStore, deviceName)
}
