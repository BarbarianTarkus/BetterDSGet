package dev.betterdsget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.currentState
import dev.betterdsget.data.TaskSummaryStore
import kotlinx.coroutines.flow.first

class TaskSummaryWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = runCatching { TaskSummaryStore(context).summary.first() }.getOrNull()
        provideContent { Content(summary) }
    }
}

@Composable
private fun Content(summary: String?) {
    val parts = summary?.split('|').orEmpty()
    val active = parts.getOrNull(0) ?: "-"
    val finished = parts.getOrNull(1) ?: "-"
    val paused = parts.getOrNull(2) ?: "-"

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0B3B5C)))
            .padding(12.dp),
    ) {
        Text(
            text = "BetterDSGet",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = "$active downloading",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 18.sp),
        )
        Text(
            text = "$finished done · $paused paused",
            style = TextStyle(color = ColorProvider(Color(0xFFB9D3E4)), fontSize = 12.sp),
        )
    }
}

class TaskSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskSummaryWidget()
}
