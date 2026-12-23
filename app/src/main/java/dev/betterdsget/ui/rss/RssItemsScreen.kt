package dev.betterdsget.ui.rss

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.data.AppPreferences
import dev.betterdsget.data.TitleTag
import dev.betterdsget.dsm.api.RssItem
import dev.betterdsget.ui.components.CountFilterChip
import dev.betterdsget.ui.components.IconActionButton
import dev.betterdsget.ui.components.SearchField
import dev.betterdsget.ui.components.TagBadges
import dev.betterdsget.ui.components.allMatch
import dev.betterdsget.ui.components.matches
import dev.betterdsget.ui.components.matching
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.theme.tabular
import java.text.DateFormat
import java.util.Date
import kotlinx.serialization.Serializable

@Serializable
data class RssItemsKey(val feedId: String, val title: String) : NavKey

private enum class ItemSort { DATE, TITLE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RssItemsScreen(
    viewModel: RssItemsViewModel,
    rss: RssViewModel,
    feedId: String,
    title: String,
    onAdd: (String) -> Unit,
    onSignedOut: () -> Unit,
    onQuickAdd: ((String) -> Unit)? = null,
    onConfigClick: (() -> Unit)? = null,
    preferences: AppPreferences = AppPreferences(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rssState by rss.state.collectAsStateWithLifecycle()
    val feed = rssState.feeds.firstOrNull { it.id.toString() == feedId }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var onlyReady by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTags by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val titleTags = preferences.titleTags
    LaunchedEffect(titleTags) {
        // Saved filter choices may outlive a deleted tag; keep only known ones.
        if (titleTags.isEmpty()) return@LaunchedEffect
        val known = titleTags.map { it.text }.toSet()
        if (selectedTags.any { it !in known }) selectedTags = selectedTags intersect known
    }
    var sort by rememberSaveable { mutableStateOf(ItemSort.DATE) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var fullTitleItem by remember { mutableStateOf<RssItem?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    // Reached by a deep link: the feed list is not loaded yet, so the summary needs it.
    LaunchedEffect(Unit) { if (rss.state.value.feeds.isEmpty()) rss.refresh() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    LaunchedEffect(state) { isRefreshing = false }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            kotlinx.coroutines.delay(1000)
            isRefreshing = false
        }
    }

    val visibleItems = remember(state.items, query, sort, onlyReady, titleTags, selectedTags) {
        val needle = query.trim()
        var filtered = if (needle.isEmpty()) {
            state.items
        } else {
            state.items.filter { it.title.contains(needle, ignoreCase = true) }
        }
        if (onlyReady) filtered = filtered.filter { it.download_uri.isNotBlank() }
        val activeTags = titleTags.filter { it.text in selectedTags }
        filtered = filtered.filter { activeTags.allMatch(it.title) }
        when (sort) {
            ItemSort.DATE -> filtered
            ItemSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { backDispatcher?.onBackPressed() }) {
                    Icon(
                        imageVector = AppIcons.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                    )
                }
                Box(modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(
                        imageVector = AppIcons.Refresh,
                        contentDescription = stringResource(R.string.refresh),
                    )
                }
                Box {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(
                            imageVector = AppIcons.MoreVert,
                            contentDescription = stringResource(R.string.more_options),
                        )
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.bt_sort_date)) },
                            trailingIcon = if (sort == ItemSort.DATE) {
                                { Icon(AppIcons.Check, contentDescription = null) }
                            } else null,
                            onClick = { sort = ItemSort.DATE; sortMenuOpen = false },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.bt_sort_title)) },
                            trailingIcon = if (sort == ItemSort.TITLE) {
                                { Icon(AppIcons.Check, contentDescription = null) }
                            } else null,
                            onClick = { sort = ItemSort.TITLE; sortMenuOpen = false },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            FeedSummaryCard(
                title = feed?.title?.ifBlank { title } ?: title,
                count = state.items.size,
                updated = feed?.let { feedUpdatedLabel(it) },
                onConfigClick = onConfigClick,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.rss_item_search_hint),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                titleTags.forEach { tag ->
                    CountFilterChip(
                        label = tag.text,
                        count = state.items.count { tag.matches(it.title) },
                        selected = tag.text in selectedTags,
                        onClick = {
                            selectedTags = if (tag.text in selectedTags) {
                                selectedTags - tag.text
                            } else {
                                selectedTags + tag.text
                            }
                        },
                    )
                }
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
                        text = state.error?.let { res ->
                            state.errorCode?.let { stringResource(res, it) } ?: stringResource(res)
                        } ?: stringResource(if (state.items.isEmpty()) R.string.rss_empty else R.string.rss_no_match),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(visibleItems, key = { it.download_uri.ifBlank { it.title } }) { item ->
                            ItemCard(
                                item = item,
                                tags = titleTags,
                                onViewFullTitle = { fullTitleItem = item },
                                onAdd = { onAdd(item.download_uri) },
                                onQuickAdd = onQuickAdd?.let { quick -> { quick(item.download_uri) } },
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
private fun FeedSummaryCard(
    title: String,
    count: Int,
    updated: String?,
    onConfigClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val countLabel = pluralStringResource(R.plurals.rss_feed_items_count, count, count)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (updated != null) "$countLabel \u00B7 $updated" else countLabel,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onConfigClick != null) {
                IconActionButton(
                    icon = AppIcons.Settings,
                    contentDescription = stringResource(R.string.rss_feed_config_title),
                    onClick = onConfigClick,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ItemCard(
    item: RssItem,
    onViewFullTitle: () -> Unit,
    onAdd: () -> Unit,
    onQuickAdd: (() -> Unit)?,
    tags: List<TitleTag> = emptyList(),
) {
    val ready = item.download_uri.isNotBlank()
    val meta = itemMetaText(item)

    Surface(
        onClick = onViewFullTitle,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                TagBadges(tags = tags.matching(item.title))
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onQuickAdd != null) {
                    OutlinedButton(
                        onClick = onAdd,
                        enabled = ready,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(AppIcons.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.rss_add_with_options),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    Button(
                        onClick = onQuickAdd,
                        enabled = ready,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.rss_quick_add),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        enabled = ready,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.create_task_add),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun itemMetaText(item: RssItem): String {
    val date = item.time.takeIf { it > 0 }
        ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it * 1000)) }
    val size = item.size.trim().takeIf { it.isNotEmpty() && it != "0" && it != "0 B" }
    return listOfNotNull(size, date).joinToString(" \u00B7 ")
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