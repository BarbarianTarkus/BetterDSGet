package dev.betterdsget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.betterdsget.MainActivity
import dev.betterdsget.R
import dev.betterdsget.data.TaskSummaryStore
import kotlinx.coroutines.flow.first

class TaskSummaryWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = runCatching { TaskSummaryStore(context).summary.first() }.getOrNull()
        val labels = listOf(
            context.getString(R.string.widget_active),
            context.getString(R.string.widget_finished),
            context.getString(R.string.widget_paused),
        )
        val open = android.content.Intent(context, MainActivity::class.java)
        provideContent { Content(summary, labels, open) }
    }
}

@Composable
private fun Content(summary: String?, labels: List<String>, open: android.content.Intent) {
    val parts = summary?.split('|').orEmpty()
    val active = (parts.getOrNull(0) ?: "-").toIntOrNull()
    val finished = (parts.getOrNull(1) ?: "-").toIntOrNull()
    val paused = (parts.getOrNull(2) ?: "-").toIntOrNull()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0B3B5C)))
            .clickable(actionStartActivity(open))
            .padding(12.dp),
    ) {
        Text(
            text = "BetterDSGet",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = labels[0].format(active ?: 0),
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 18.sp),
        )
        Text(
            text = labels[1].format(finished ?: 0) + " \u00B7 " + labels[2].format(paused ?: 0),
            style = TextStyle(color = ColorProvider(Color(0xFFB9D3E4)), fontSize = 12.sp),
        )
    }
}

class TaskSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskSummaryWidget()
}