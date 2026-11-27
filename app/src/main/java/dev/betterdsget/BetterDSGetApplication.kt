package dev.betterdsget

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.betterdsget.di.AppContainer
import dev.betterdsget.work.TaskNotifications
import dev.betterdsget.work.TaskWatchWorker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BetterDSGetApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(
            appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            context = this,
            deviceName = "${android.os.Build.MODEL} - BetterDSGet",
        )
        TaskNotifications.ensureChannel(this)

        container.appScope.launch {
            if (container.profileStore.profile.first() == null) return@launch
            val request = PeriodicWorkRequestBuilder<TaskWatchWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(this@BetterDSGetApplication).enqueueUniquePeriodicWork(
                "task-watch",
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
