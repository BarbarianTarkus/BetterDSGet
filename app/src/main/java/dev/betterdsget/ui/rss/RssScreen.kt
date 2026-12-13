package dev.betterdsget.ui.rss

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import dev.betterdsget.dsm.api.RssFeed
import dev.betterdsget.ui.components.IconActionButton
import dev.betterdsget.ui.components.IconBadge
import dev.betterdsget.ui.components.SearchField
import dev.betterdsget.ui.components.StatusPill
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.theme.tabular
import kotlinx.serialization.Serializable

@Serializable
data object RssKey : NavKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RssScreen(
    viewModel: RssViewModel,
    onFeedClick: (RssFeed) -> Unit,
    onFeedConfigClick: (RssFeed) -> Unit,
    onSignedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.rss_search_hint),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = { viewModel.update(null) },
                    enabled = state.busy == null,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    if (state.busy == -1) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = stringResource(R.string.rss_sync),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    newUrl = ""
                    adding = true
                },
                icon = { Icon(AppIcons.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.rss_add_feed)) },
            )
        },
    ) { padding ->
        FeedList(
            state = state,
            query = query,
            onRefresh = { viewModel.update(null) },
            onFeedClick = onFeedClick,
            onUpdate = { viewModel.update(it.id.toString()) },
            onConfig = onFeedConfigClick,
            onLoadStats = viewModel::loadStats,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedList(
    state: RssUiState,
    query: String,
    onRefresh: () -> Unit,
    onFeedClick: (RssFeed) -> Unit,
    onUpdate: (RssFeed) -> Unit,
    onConfig: (RssFeed) -> Unit,
    onLoadStats: (RssFeed) -> Unit,
    modifier: Modifier = Modifier,
) {
    val errorText = state.error?.let { message ->
        state.errorCode?.let { stringResource(message, it) } ?: stringResource(message)
    }
    val shown = remember(state.feeds, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            state.feeds
        } else {
            state.feeds.filter { it.title.contains(needle, true) || it.site_link.contains(needle, true) }
        }
    }

    PullToRefreshBox(
        isRefreshing = state.busy == -1,
        onRefresh = onRefresh,
        modifier = modifier,
    ) {
        when {
            state.loading -> CircularWavyProgressIndicator(modifier = Modifier.align(Alignment.Center))

            state.feeds.isEmpty() -> Text(
                text = errorText ?: stringResource(R.string.rss_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )

            shown.isEmpty() -> Text(
                text = stringResource(R.string.rss_no_match),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                items(shown, key = { it.id }) { feed ->
                    LaunchedEffect(feed.id, feed.last_update) { onLoadStats(feed) }
                    FeedCard(
                        feed = feed,
                        stats = state.stats[feed.id],
                        busy = state.busy != null,
                        refreshing = state.busy == feed.id || state.busy == -1 || feed.is_updating,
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
private fun FeedCard(
    feed: RssFeed,
    stats: FeedStats?,
    busy: Boolean,
    refreshing: Boolean,
    hasError: Boolean,
    onClick: () -> Unit,
    onUpdate: () -> Unit,
    onConfig: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(
                    icon = AppIcons.RssFeed,
                    containerColor = if (hasError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (hasError) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = feed.title.ifBlank { feed.site_link },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = feed.site_link,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconActionButton(
                        icon = AppIcons.Settings,
                        contentDescription = stringResource(R.string.rss_feed_config_title),
                        onClick = onConfig,
                    )
                    IconActionButton(
                        icon = AppIcons.Refresh,
                        contentDescription = stringResource(R.string.rss_update),
                        onClick = onUpdate,
                        enabled = !busy,
                        loading = refreshing,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    stats?.items?.let {
                        StatusPill(
                            text = pluralStringResource(R.plurals.rss_feed_items_count, it, it),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    stats?.filters?.let {
                        StatusPill(
                            text = pluralStringResource(R.plurals.rss_feed_filters_count, it, it),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Text(
                    text = feedUpdatedLabel(feed),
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
        }
    }
}

/** "Updated 4 min. ago", or the never/updating placeholder of a feed. */
@Composable
internal fun feedUpdatedLabel(feed: RssFeed): String {
    if (feed.is_updating) return stringResource(R.string.rss_updating)
    if (feed.last_update <= 0) return stringResource(R.string.rss_never_updated)
    val relative = DateUtils.getRelativeTimeSpanString(
        feed.last_update * 1000L,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    )
    return stringResource(R.string.rss_feed_updated, relative)
}