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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import dev.betterdsget.dsm.api.CoreFile
import dev.betterdsget.dsm.api.RssFilter
import dev.betterdsget.ui.components.ExpressiveCard
import dev.betterdsget.ui.components.IconActionButton
import dev.betterdsget.ui.components.IconBadge
import dev.betterdsget.ui.components.ScreenHeader
import dev.betterdsget.ui.components.SectionLabel
import dev.betterdsget.ui.components.StatusPill
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.tasks.FolderPickerDialog
import dev.betterdsget.ui.theme.tabular
import kotlinx.serialization.Serializable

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
                        Icon(AppIcons.Refresh, contentDescription = stringResource(R.string.rss_sync_now))
                    }
                    IconButton(onClick = { confirmDeleteFeed = true }) {
                        Icon(
                            AppIcons.DeleteOutline,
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
                icon = { Icon(AppIcons.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.rss_filter_add_rule)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "summary") {
                ExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconBadge(
                            icon = AppIcons.RssFeed,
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
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = feed?.let { feedUpdatedLabel(it) } ?: stringResource(R.string.rss_never_updated),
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
                    )
                }
            }
        }
    }

    editing?.let { filter ->
        FilterEditDialog(
            initial = filter,
            feedTitle = feed?.title ?: title,
            defaultDestination = state.defaultDestination,
            loadFolders = { viewModel.folders(it) },
            createFolder = { path, name -> viewModel.createFolder(path, name) },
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
) {
    ExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = filter.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!filter.enable) StatusPill(stringResource(R.string.rss_filter_disabled))
            }
            if (filter.match.isNotBlank()) {
                Text(
                    text = stringResource(R.string.rss_filter_match_line, filter.match),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (filter.not_match.isNotBlank()) {
                Text(
                    text = stringResource(R.string.rss_filter_exclude_line, filter.not_match),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = filter.destination,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconActionButton(
                    icon = AppIcons.Edit,
                    contentDescription = stringResource(R.string.rss_filter_edit),
                    onClick = onEdit,
                    enabled = !busy,
                )
                IconActionButton(
                    icon = AppIcons.DeleteOutline,
                    contentDescription = stringResource(R.string.rss_filter_delete),
                    onClick = onDelete,
                    enabled = !busy,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
internal fun FilterEditDialog(
    initial: RssFilter,
    feedTitle: String,
    defaultDestination: String,
    loadFolders: suspend (String) -> List<CoreFile>,
    createFolder: suspend (String, String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (RssFilter) -> Unit,
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var match by remember(initial.id) { mutableStateOf(initial.match) }
    var notMatch by remember(initial.id) { mutableStateOf(initial.not_match) }
    // DSM rejects a rule without a destination; a new one starts in the NAS default folder.
    var destination by remember(initial.id) {
        mutableStateOf(initial.destination.ifBlank { defaultDestination })
    }
    var isRegex by remember(initial.id) { mutableStateOf(initial.is_regex) }
    var picking by remember { mutableStateOf(false) }

    if (picking) {
        FolderPickerDialog(
            startPath = destination.ifBlank { "/" },
            load = loadFolders,
            create = createFolder,
            onDismiss = { picking = false },
            onPick = {
                destination = it.trimStart('/')
                picking = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial.id == 0) R.string.rss_filter_add else R.string.rss_filter_edit))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = feedTitle, style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.rss_filter_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = match,
                    onValueChange = { match = it },
                    label = { Text(stringResource(R.string.rss_filter_match)) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notMatch,
                    onValueChange = { notMatch = it },
                    label = { Text(stringResource(R.string.rss_filter_not_match)) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text(stringResource(R.string.rss_filter_destination)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { picking = true }) {
                            Icon(
                                AppIcons.List,
                                contentDescription = stringResource(R.string.rss_filter_destination),
                            )
                        }
                    },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isRegex, onCheckedChange = { isRegex = it })
                    Text(stringResource(R.string.rss_filter_regex))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && destination.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            match = match,
                            not_match = notMatch,
                            destination = destination.trim(),
                            is_regex = isRegex,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.settings_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}