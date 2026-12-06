package dev.betterdsget.ui.rss

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.dsm.api.RssFilter
import dev.betterdsget.ui.components.ExpressiveCard
import dev.betterdsget.ui.components.IconBadge
import dev.betterdsget.ui.components.ScreenHeader
import dev.betterdsget.ui.components.SectionLabel
import dev.betterdsget.ui.components.StatusPill
import dev.betterdsget.ui.theme.tabular
import kotlinx.serialization.Serializable
import java.text.DateFormat
import java.util.Date

@Serializable
data class RssFeedConfigKey(val feedId: String, val title: String) : NavKey

@Composable
fun RssFeedConfigScreen(
    viewModel: RssViewModel,
    feedId: String,
    title: String,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<RssFilter?>(null) }
    var pendingRemove by remember { mutableStateOf<RssFilter?>(null) }
    var confirmDeleteFeed by remember { mutableStateOf(false) }

    val id = feedId.toIntOrNull()
    LaunchedEffect(id) {
        if (id != null) viewModel.selectFilterFeed(id)
        viewModel.refresh()
    }

    val feed = state.feeds.firstOrNull { it.id == id }
    val busy = state.filterBusy

    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.rss_feed_config_title),
                subtitle = title,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.update(feedId) }, enabled = state.busy == null) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.rss_sync_now))
                    }
                    IconButton(onClick = { confirmDeleteFeed = true }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.rss_remove_site),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = RssFilter() },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.rss_filter_add_rule)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "summary") {
                val updated = feed?.last_update?.takeIf { it > 0 }
                    ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it * 1000)) }
                ExpressiveCard {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconBadge(
                            icon = Icons.Rounded.RssFeed,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = feed?.title?.ifBlank { title } ?: title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = feed?.site_link.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = updated?.let { stringResource(R.string.rss_feed_updated, it) }
                                    ?: stringResource(R.string.rss_never_updated),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "filters-header") {
                SectionLabel(
                    title = stringResource(R.string.rss_filters_section, state.filters.size),
                    supporting = stringResource(R.string.rss_filters_sync_hint),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            when {
                state.filtersUnsupported -> item(key = "unsupported") {
                    Text(
                        stringResource(R.string.rss_filters_unsupported),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }

                state.filtersLoading -> item(key = "loading") {
                    CircularWavyProgressIndicator(modifier = Modifier.padding(24.dp).size(28.dp))
                }

                state.filters.isEmpty() -> item(key = "empty") {
                    Text(
                        stringResource(R.string.rss_filters_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }

                else -> items(state.filters, key = { it.id }) { filter ->
                    FilterConfigCard(
                        filter = filter,
                        busy = busy,
                        onEdit = { editing = filter },
                        onDelete = { pendingRemove = filter },
                        onToggle = { viewModel.setFilterEnabled(filter, it) },
                    )
                }
            }
        }
    }

    editing?.let { filter ->
        FilterEditDialog(
            initial = filter,
            feedTitle = feed?.title ?: title,
            loadFolders = { viewModel.folders(it) },
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveFilter(it)
                editing = null
            },
        )
    }

    pendingRemove?.let { filter ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(R.string.rss_filter_delete_title)) },
            text = { Text(stringResource(R.string.rss_filter_delete_body, filter.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFilter(filter.id)
                    pendingRemove = null
                }) { Text(stringResource(R.string.task_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmDeleteFeed) {
        AlertDialog(
            onDismissRequest = { confirmDeleteFeed = false },
            title = { Text(stringResource(R.string.rss_remove_site)) },
            text = { Text(stringResource(R.string.rss_remove_body, feed?.title ?: title)) },
            confirmButton = {
                TextButton(onClick = {
                    id?.let(viewModel::removeSite)
                    confirmDeleteFeed = false
                    onBack()
                }) { Text(stringResource(R.string.task_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFeed = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun FilterConfigCard(
    filter: RssFilter,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    ExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        filter.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!filter.enable) StatusPill(stringResource(R.string.rss_filter_disabled))
                }
                Switch(checked = filter.enable, onCheckedChange = onToggle, enabled = !busy)
            }
            if (filter.match.isNotBlank()) {
                Text(
                    stringResource(R.string.rss_filter_match_line, filter.match),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (filter.not_match.isNotBlank()) {
                Text(
                    stringResource(R.string.rss_filter_exclude_line, filter.not_match),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (filter.destination.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        filter.destination,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onEdit, enabled = !busy) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rss_filter_edit))
                }
                IconButton(onClick = onDelete, enabled = !busy) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.rss_filter_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
