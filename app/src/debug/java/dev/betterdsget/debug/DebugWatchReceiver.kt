package dev.betterdsget.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dev.betterdsget.work.TaskWatchWorker

/** Debug builds only: `adb shell am broadcast -a dev.betterdsget.DEBUG_WATCH` runs the check now. */
class DebugWatchReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        WorkManager.getInstance(context)
            .enqueue(OneTimeWorkRequestBuilder<TaskWatchWorker>().build())
    }
}
