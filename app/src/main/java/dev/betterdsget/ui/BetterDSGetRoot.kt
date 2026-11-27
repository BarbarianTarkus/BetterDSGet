package dev.betterdsget.ui

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.betterdsget.ui.settings.SettingsScreen
import dev.betterdsget.ui.tasks.TaskDetailPlaceholder
import dev.betterdsget.ui.tasks.TaskDetailScreen
import dev.betterdsget.ui.tasks.TasksScreen
import dev.betterdsget.ui.tasks.TaskDetailKey
import dev.betterdsget.ui.tasks.TasksKey
import kotlinx.serialization.Serializable

@Serializable
data object SettingsKey : NavKey

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun BetterDSGetRoot() {
    val backStack = rememberNavBackStack(TasksKey)
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        sceneStrategies = listOf(listDetailStrategy),
        entryProvider = entryProvider {
            entry<TasksKey>(
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = { TaskDetailPlaceholder() },
                ),
            ) {
                TasksScreen(
                    onTaskClick = { taskId -> backStack.add(TaskDetailKey(taskId)) },
                    onSettingsClick = { backStack.add(SettingsKey) },
                )
            }

            entry<TaskDetailKey>(
                metadata = ListDetailSceneStrategy.detailPane(),
            ) { key ->
                TaskDetailScreen(taskId = key.taskId)
            }

            entry<SettingsKey> {
                SettingsScreen()
            }
        },
    )
}
