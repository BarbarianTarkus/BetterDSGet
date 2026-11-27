package dev.betterdsget.di

import kotlinx.coroutines.CoroutineScope

/**
 * Manual dependency container. Repositories and the DSM client are added here
 * as milestones land; screens read them from [LocalAppContainer].
 */
class AppContainer(
    val appScope: CoroutineScope,
)
