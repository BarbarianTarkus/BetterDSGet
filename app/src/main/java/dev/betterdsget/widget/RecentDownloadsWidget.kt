package dev.betterdsget.widget

import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.betterdsget.BetterDSGetApplication
import dev.betterdsget.MainActivity
import dev.betterdsget.R
import dev.betterdsget.data.RecentDownloadItem
import dev.betterdsget.data.RecentDownloadsStore
import dev.betterdsget.data.toRecentDownloads
import dev.betterdsget.ui.formatBytes
import kotlinx.coroutines.flow.first

class RecentDownloadsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as? BetterDSGetApplication)?.container
        val store = container?.recentDownloads ?: RecentDownloadsStore(context)
        var items = runCatching { store.items.first() }.getOrDefault(emptyList())

        if (items.isEmpty() && container != null && container.profileStore.profile.first() != null) {
            val fetched = runCatching { container.dsmRepository.tasks().toRecentDownloads() }.getOrNull()
            if (fetched != null) {
                items = fetched
                runCatching { store.save(fetched) }
            }
        }

        val title = context.getString(R.string.widget_recent_title)
        val emptyText = context.getString(R.string.widget_recent_empty)
        val refreshText = context.getString(R.string.widget_refresh)
        val openIntent = Intent(context, MainActivity::class.java)
        val nowMs = System.currentTimeMillis()

        provideContent {
            GlanceTheme {
                RecentDownloadsContent(
                    items = items,
                    title = title,
                    emptyText = emptyText,
                    refreshText = refreshText,
                    openIntent = openIntent,
                    nowMs = nowMs,
                )
            }
        }
    }
}

@Composable
private fun RecentDownloadsContent(
    items: List<RecentDownloadItem>,
    title: String,
    emptyText: String,
    refreshText: String,
    openIntent: Intent,
    nowMs: Long,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openIntent)),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Box(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(12.dp)
                    .clickable(actionRunCallback<RefreshRecentDownloadsAction>())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = refreshText,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (items.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emptyText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp,
                    ),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(items) { item ->
                    RecentDownloadRow(
                        item = item,
                        openIntent = openIntent,
                        nowMs = nowMs,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentDownloadRow(
    item: RecentDownloadItem,
    openIntent: Intent,
    nowMs: Long,
) {
    val subtitle = buildString {
        append(item.size.formatBytes())
        if (item.createTime > 0L) {
            val relative = DateUtils.getRelativeTimeSpanString(
                item.createTime * 1000L,
                nowMs,
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
            )
            append(" \u00B7 ")
            append(relative)
        }
    }

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(10.dp)
                .clickable(actionStartActivity(openIntent))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text = item.title,
                maxLines = 2,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = subtitle,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
            )
        }
    }
}

class RefreshRecentDownloadsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val container = (context.applicationContext as? BetterDSGetApplication)?.container
        if (container != null) {
            runCatching {
                if (container.profileStore.profile.first() != null) {
                    val items = container.dsmRepository.tasks().toRecentDownloads()
                    container.recentDownloads.save(items)
                }
            }
        }
        RecentDownloadsWidget().updateAll(context)
    }
}

class RecentDownloadsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RecentDownloadsWidget()
}
