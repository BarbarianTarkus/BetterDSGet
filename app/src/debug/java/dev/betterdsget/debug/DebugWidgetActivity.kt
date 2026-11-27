package dev.betterdsget.debug

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import dev.betterdsget.widget.TaskSummaryWidgetReceiver

/** Debug builds only: asks the launcher to pin the widget, then closes. */
class DebugWidgetActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 26) {
            val provider = ComponentName(this, TaskSummaryWidgetReceiver::class.java)
            AppWidgetManager.getInstance(this)
                .requestPinAppWidget(provider, null, null)
        }
        finish()
    }
}
