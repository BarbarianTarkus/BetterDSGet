package dev.betterdsget.ui.rss

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.ui.components.CountFilterChip
import dev.betterdsget.ui.components.ExpressiveTextField
import dev.betterdsget.dsm.api.RssItem
import dev.betterdsget.ui.theme.tabular
import kotlinx.serialization.Serializable
import java.text.DateFormat
import java.util.Date

@Serializable
data class RssItemsKey(val feedId: String, val title: String) : NavKey

private enum class ItemSort { DATE, TITLE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RssItemsScreen(
    viewModel: RssItemsViewModel,
    title: String,
    onAdd: (String) -> Unit,
    onSignedOut: () -> Unit,
    onQuickAdd: ((String) -> Unit)? = null,
    onConfigClick: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var onlyReady by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(ItemSort.DATE) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var expandedKeys by remember { mutableStateOf(emptySet<String>()) }
    var fullTitleItem by remember { mutableStateOf<RssItem?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    LaunchedEffect(state) { isRefreshing = false }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            kotlinx.coroutines.delay(1000)
            isRefreshing = false
        }
    }

    val visibleItems = remember(state.items, query, sort, onlyReady) {
        val needle = query.trim()
        var filtered = if (needle.isEmpty()) {
            state.items
        } else {
            state.items.filter { it.title.contains(needle, ignoreCase = true) }
        }
        if (onlyReady) filtered = filtered.filter { it.download_uri.isNotBlank() }
        when (sort) {
            ItemSort.DATE -> filtered
            ItemSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { backDispatcher?.onBackPressed() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.rss_items_count, state.items.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onConfigClick != null) {
                        IconButton(onClick = onConfigClick) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.rss_feed_config_title),
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.refresh),
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenuOpen = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.more_options),
                            )
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.bt_sort_date)) },
                                trailingIcon = if (sort == ItemSort.DATE) {
                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                } else null,
                                onClick = { sort = ItemSort.DATE; sortMenuOpen = false },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.bt_sort_title)) },
                                trailingIcon = if (sort == ItemSort.TITLE) {
                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                } else null,
                                onClick = { sort = ItemSort.TITLE; sortMenuOpen = false },
                            )
                        }
                    }
                }
                ExpressiveTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = stringResource(R.string.rss_item_search_hint),
                    leadingIcon = Icons.Filled.Search,
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CountFilterChip(
                    label = stringResource(R.string.filter_all),
                    count = state.items.size,
                    selected = !onlyReady,
                    onClick = { onlyReady = false },
                )
                CountFilterChip(
                    label = stringResource(R.string.rss_filter_ready),
                    count = state.items.count { it.download_uri.isNotBlank() },
                    selected = onlyReady,
                    onClick = { onlyReady = true },
                )
            }
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    isRefreshing = true
                    viewModel.refresh()
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.loading -> CircularWavyProgressIndicator(modifier = Modifier.align(Alignment.Center))

                    visibleItems.isEmpty() -> Text(
                        text = state.error?.let { stringResource(it) } ?: stringResource(R.string.rss_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(visibleItems, key = { it.download_uri.ifBlank { it.title } }) { item ->
                            val itemKey = item.download_uri.ifBlank { item.title }
                            val expanded = itemKey in expandedKeys
                            ItemRow(
                                item = item,
                                expanded = expanded,
                                onToggleExpand = {
                                    expandedKeys = if (expanded) expandedKeys - itemKey else expandedKeys + itemKey
                                },
                                onViewFullTitle = { fullTitleItem = item },
                                onAdd = {
                                    if (onQuickAdd != null) {
                                        onQuickAdd(item.download_uri)
                                    } else {
                                        onAdd(item.download_uri)
                                    }
                                },
                                onEditAdd = if (onQuickAdd != null) {
                                    { onAdd(item.download_uri) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    fullTitleItem?.let { item ->
        FullTitleRssItemDialog(
            item = item,
            onDismiss = { fullTitleItem = null },
        )
    }
}

@Composable
private fun ItemRow(
    item: RssItem,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewFullTitle: () -> Unit,
    onAdd: () -> Unit,
    onEditAdd: (() -> Unit)? = null,
) {
    val meta = itemMetaText(item)

    Surface(
        onClick = onViewFullTitle,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.rss_view_full_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onEditAdd != null && item.download_uri.isNotBlank()) {
                IconButton(onClick = onEditAdd) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onAdd,
                enabled = item.download_uri.isNotBlank(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_downloads),
                    contentDescription = stringResource(R.string.create_task_add),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun itemMetaText(item: RssItem): String {
    val date = item.time.takeIf { it > 0 }
        ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it * 1000)) }
    val size = item.size.trim().takeIf { it.isNotEmpty() && it != "0" && it != "0 B" }
    return listOfNotNull(date, size).joinToString(" \u00B7 ")
}

@Composable
private fun FullTitleRssItemDialog(
    item: RssItem,
    onDismiss: () -> Unit,
) {
    val meta = itemMetaText(item)
    val link = item.external_link.ifBlank { item.download_uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rss_view_full_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (link.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            text = link,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
    )
}
