package dev.betterdsget.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.betterdsget.BetterDSGetApplication
import dev.betterdsget.data.toRecentDownloads
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.widget.RecentDownloadsWidget
import dev.betterdsget.widget.TaskSummaryWidget
import kotlinx.coroutines.flow.first

/**
 * Periodic Download Station check: raises a notification when a task completes or fails
 * while the app is in the background. Runs only when a profile exists.
 */
class TaskWatchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as BetterDSGetApplication
        val container = app.container

        if (container.profileStore.profile.first() == null) return Result.success()

        val tasks = runCatching { container.dsmRepository.tasks() }.getOrElse { return Result.retry() }
        val previous = container.taskWatch.known()

        // A first run has nothing to compare against, so only record the state.
        if (previous.isNotEmpty()) {
            val prefs = container.preferences.preferences.first()
            TaskNotifications.notifyTransitions(
                applicationContext,
                finished = if (prefs.notifyCompleted) TaskDiff.finished(tasks, previous) else emptyList(),
                failed = if (prefs.notifyFailed) TaskDiff.failed(tasks, previous) else emptyList(),
            )
        }
        container.taskWatch.save(tasks.associate { it.id to it.status })
        container.taskSummary.save(tasks.summarize())
        container.recentDownloads.save(tasks.toRecentDownloads())
        TaskSummaryWidget().updateAll(applicationContext)
        RecentDownloadsWidget().updateAll(applicationContext)
        return Result.success()
    }
}

private fun List<DsTask>.summarize(): String {
    val active = count { it.status in setOf("waiting", "downloading", "seeding", "hash_checking", "extracting", "finishing") }
    val paused = count { it.status == "paused" }
    return "$active|${count { it.status == "finished" }}|$paused|${size}"
}
