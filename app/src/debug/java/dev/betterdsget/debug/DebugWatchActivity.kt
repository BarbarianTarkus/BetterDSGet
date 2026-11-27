package dev.betterdsget.debug

import android.app.Activity
import android.os.Bundle
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dev.betterdsget.work.TaskWatchWorker

/** Debug builds only: launches, queues the background check once, and closes. */
class DebugWatchActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<TaskWatchWorker>().build())
        finish()
    }
}
