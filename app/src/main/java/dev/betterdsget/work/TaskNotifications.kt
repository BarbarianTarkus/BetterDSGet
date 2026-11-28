package dev.betterdsget.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.betterdsget.MainActivity
import dev.betterdsget.R
import dev.betterdsget.dsm.api.DsTask

/** Channel plus the two notifications the background check can raise. */
object TaskNotifications {

    private const val CHANNEL_ID = "task_status"
    private const val TAG = "BetterDSGet"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
    }

    /** Notifies tasks that moved into a terminal state since the last check. */
    fun notifyTransitions(context: Context, finished: List<DsTask>, failed: List<DsTask>) {
        if (finished.isEmpty() && failed.isEmpty()) return
        ensureChannel(context)

        failed.firstOrNull()?.let { notifyOne(context, it, failure = true) }
        finished.firstOrNull()?.let { notifyOne(context, it, failure = false) }
    }

    // canPost() is the permission check; lint cannot follow it across the helper.
    @SuppressLint("MissingPermission")
    private fun notifyOne(context: Context, task: DsTask, failure: Boolean) {
        if (!canPost(context)) return
        val text = if (failure) R.string.notification_failed else R.string.notification_finished
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TASK_ID, task.id)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(
            context,
            task.id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(text, task.title))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(TAG, task.id.hashCode(), notification)
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
