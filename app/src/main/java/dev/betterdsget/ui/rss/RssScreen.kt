package dev.betterdsget.ui.rss

import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.dsm.api.CoreFile
import dev.betterdsget.dsm.api.RssFeed
import dev.betterdsget.dsm.api.RssFilter
import dev.betterdsget.ui.tasks.FolderPickerDialog
import dev.betterdsget.ui.components.ExpressiveTextField
import dev.betterdsget.ui.components.NasChip
import dev.betterdsget.ui.components.ScreenHeader
import dev.betterdsget.ui.components.StatusPill
import dev.betterdsget.ui.theme.tabular
import kotlinx.serialization.Serializable
import java.text.DateFormat
import java.util.Date

@Serializable
data object RssKey : NavKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RssScreen(
    viewModel: RssViewModel,
    onFeedClick: (RssFeed) -> Unit,
    onFeedConfigClick: (RssFeed) -> Unit,
    onSettingsClick: () -> Unit,
    onSignedOut: () -> Unit,
    nasName: String = "",
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf("") }
    var pendingRemove by remember { mutableStateOf<RssFeed?>(null) }
    var editing by remember { mutableStateOf<RssFilter?>(null) }
    var pendingFilterRemove by remember { mutableStateOf<RssFilter?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    // Filters belong to one feed; open the tab on the first feed.
    LaunchedEffect(tab, state.feeds) {
        if (tab == 1) state.feeds.firstOrNull()?.let { viewModel.selectFilterFeed(state.filtersFeedId ?: it.id) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_rss),
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        if (state.feeds.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.rss_feed_count, state.feeds.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    NasChip(
                        name = nasName.ifBlank { stringResource(R.string.nas_fallback) },
                    )
                    StatusPill(
                        text = if (state.busy == -1) stringResource(R.string.rss_updating)
                        else stringResource(R.string.rss_sync_now),
                        modifier = Modifier.clickable { viewModel.update(null) },
                    )
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                        )
                    }
                }
                ExpressiveTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    placeholder = stringResource(R.string.rss_search_hint),
                    singleLine = true,
                    leadingIcon = Icons.Filled.List,
                )
            }
        },
        floatingActionButton = {
            if (tab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { newUrl = ""; adding = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.rss_add_feed)) },
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SecondaryTabRow(
                selectedTabIndex = tab,
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
                divider = {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                },
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = {
                        Text(
                            text = stringResource(R.string.rss_tab_feeds),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = {
                        Text(
                            text = stringResource(R.string.rss_tab_filters),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
            if (tab == 0) {
                FeedsTab(
                    query = query,
                    state = state,
                    onFeedClick = onFeedClick,
                    onRefresh = { viewModel.update(null) },
                    onUpdate = { viewModel.update(it.id.toString()) },
                    onRemove = { pendingRemove = it },
                    onConfig = onFeedConfigClick,
                )
            } else {
                FiltersTab(
                    state = state,
                    onFeedChange = viewModel::selectFilterFeed,
                    onEdit = { editing = it },
                    onDelete = { pendingFilterRemove = it },
                    onToggle = viewModel::setFilterEnabled,
                )
            }
        }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.rss_add_site)) },
            text = {
                OutlinedTextField(
                    value = newUrl,
                    onValueChange = { newUrl = it },
                    label = { Text(stringResource(R.string.rss_site_url)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newUrl.isNotBlank(),
                    onClick = {
                        viewModel.addSite(newUrl)
                        adding = false
                    },
                ) { Text(stringResource(R.string.task_new_add)) }
            },
            dismissButton = {
                TextButton(onClick = { adding = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    pendingRemove?.let { feed ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(R.string.rss_remove_site)) },
            text = { Text(stringResource(R.string.rss_remove_body, feed.title)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeSite(feed.id)
                    pendingRemove = null
                }) { Text(stringResource(R.string.task_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    editing?.let { filter ->
        FilterEditDialog(
            initial = filter,
            feedTitle = state.feeds.firstOrNull { it.id == state.filtersFeedId }?.title.orEmpty(),
            loadFolders = { viewModel.folders(it) },
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveFilter(it)
                editing = null
            },
        )
    }
    pendingFilterRemove?.let { filter ->
        AlertDialog(
            onDismissRequest = { pendingFilterRemove = null },
            title = { Text(stringResource(R.string.rss_filter_delete_title)) },
            text = { Text(stringResource(R.string.rss_filter_delete_body, filter.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFilter(filter.id)
                    pendingFilterRemove = null
                }) { Text(stringResource(R.string.task_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingFilterRemove = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedsTab(
    state: RssUiState,
    onFeedClick: (RssFeed) -> Unit,
    onRefresh: () -> Unit,
    onUpdate: (RssFeed) -> Unit,
    onRemove: (RssFeed) -> Unit,
    onConfig: (RssFeed) -> Unit,
    query: String = "",
) {
    val errorText = state.error?.let { message ->
        state.errorCode?.let { stringResource(message, it) } ?: stringResource(message)
    }

    PullToRefreshBox(
        isRefreshing = state.busy == -1,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

            state.feeds.isEmpty() -> Text(
                text = errorText ?: stringResource(R.string.rss_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (errorText != null) {
                    item(key = "rss_error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
                val shown = state.feeds.filter {
                    query.isBlank() || it.title.contains(query, true) || it.site_link.contains(query, true)
                }
                items(shown, key = { it.id }) { feed ->
                    FeedRow(
                        feed = feed,
                        busy = state.busy != null,
                        isRefreshing = state.busy == feed.id || state.busy == -1 || feed.is_updating,
                        hasError = state.error != null,
                        onClick = { onFeedClick(feed) },
                        onUpdate = { onUpdate(feed) },
                        onConfig = { onConfig(feed) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FiltersTab(
    state: RssUiState,
    onFeedChange: (Int) -> Unit,
    onEdit: (RssFilter) -> Unit,
    onDelete: (RssFilter) -> Unit,
    onToggle: (RssFilter, Boolean) -> Unit,
) {
    if (state.feeds.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.rss_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
        }
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        FeedPicker(
            feeds = state.feeds,
            selectedId = state.filtersFeedId,
            onSelect = onFeedChange,
        )
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.filtersUnsupported -> Text(
                    text = stringResource(R.string.rss_filters_unsupported),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )

                state.filtersLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                state.filters.isEmpty() -> Text(
                    text = state.error?.let { message ->
                        state.errorCode?.let { stringResource(message, it) } ?: stringResource(message)
                    } ?: stringResource(R.string.rss_filters_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.filters, key = { it.id }) { filter ->
                        FilterRow(
                            filter = filter,
                            busy = state.filterBusy,
                            onClick = { onEdit(filter) },
                            onDelete = { onDelete(filter) },
                            onToggle = { enabled -> onToggle(filter, enabled) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedPicker(
    feeds: List<RssFeed>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = feeds.firstOrNull { it.id == selectedId }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { expanded = true },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.rss_filter_feed),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = selected?.title.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    feeds.forEach { feed ->
                        DropdownMenuItem(
                            text = { Text(feed.title) },
                            onClick = {
                                expanded = false
                                onSelect(feed.id)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    filter: RssFilter,
    busy: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val matchLabel = stringResource(R.string.rss_filter_match)
    val notMatchLabel = stringResource(R.string.rss_filter_not_match)
    val detail = listOfNotNull(
        filter.match.takeIf { it.isNotBlank() }?.let { "$matchLabel: $it" },
        filter.not_match.takeIf { it.isNotBlank() }?.let { "$notMatchLabel: $it" },
        filter.destination.takeIf { it.isNotBlank() },
    ).joinToString(" \u00B7 ")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = filter.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (detail.isNotEmpty()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Switch(
                checked = filter.enable,
                onCheckedChange = onToggle,
                enabled = !busy,
            )
            IconButton(onClick = onDelete, enabled = !busy) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.rss_filter_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun FilterEditDialog(
    initial: RssFilter,
    feedTitle: String,
    loadFolders: suspend (String) -> List<CoreFile>,
    onDismiss: () -> Unit,
    onSave: (RssFilter) -> Unit,
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var match by remember(initial.id) { mutableStateOf(initial.match) }
    var notMatch by remember(initial.id) { mutableStateOf(initial.not_match) }
    var destination by remember(initial.id) { mutableStateOf(initial.destination) }
    var isRegex by remember(initial.id) { mutableStateOf(initial.is_regex) }
    var picking by remember { mutableStateOf(false) }

    if (picking) {
        FolderPickerDialog(
            startPath = destination.ifBlank { "/" },
            load = loadFolders,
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
                                Icons.Filled.List,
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
                enabled = name.isNotBlank(),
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

@Composable
private fun FeedRow(
    feed: RssFeed,
    busy: Boolean,
    isRefreshing: Boolean,
    hasError: Boolean,
    onClick: () -> Unit,
    onUpdate: () -> Unit,
    onConfig: () -> Unit,
) {
    val updated = feed.last_update.takeIf { it > 0 }
        ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it * 1000)) }
        ?: stringResource(R.string.rss_never_updated)

    val (iconBg, iconTint) = when {
        hasError -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        feed.is_updating || feed.last_update > 0 ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = iconTint,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_rss),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = feed.title.ifBlank { feed.site_link },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (feed.is_updating) stringResource(R.string.rss_updating) else updated,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (feed.is_updating) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onUpdate, enabled = !busy) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.rss_update),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onConfig) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.rss_feed_config_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }        }
    }
}
