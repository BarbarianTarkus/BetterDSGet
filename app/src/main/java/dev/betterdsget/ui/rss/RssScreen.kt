package dev.betterdsget.ui.rss

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.R
import dev.betterdsget.dsm.api.RssFeed
import androidx.navigation3.runtime.NavKey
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
    onSignedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf("") }
    var pendingRemove by remember { mutableStateOf<RssFeed?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_rss)) },
                actions = {
                    IconButton(onClick = { newUrl = ""; adding = true }) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.rss_add_site))
                    }
                    IconButton(onClick = { viewModel.update(null) }, enabled = state.busy == null) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.rss_update_all))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                state.feeds.isEmpty() -> Text(
                    text = state.error?.let { message ->
                        state.errorCode?.let { stringResource(message, it) } ?: stringResource(message)
                    } ?: stringResource(R.string.rss_empty),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )

                else -> LazyColumn {
                    items(state.feeds, key = { it.id }) { feed ->
                        FeedRow(
                            feed = feed,
                            busy = state.busy != null,
                            onClick = { onFeedClick(feed) },
                            onUpdate = { viewModel.update(feed.id.toString()) },
                            onRemove = { pendingRemove = feed },
                        )
                    }
                }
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
}

@Composable
private fun FeedRow(
    feed: RssFeed,
    busy: Boolean,
    onClick: () -> Unit,
    onUpdate: () -> Unit,
    onRemove: () -> Unit,
) {
    val updated = feed.last_update.takeIf { it > 0 }
        ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it * 1000)) }
        ?: stringResource(R.string.rss_never_updated)

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(feed.title) },
        supportingContent = {
            Text(if (feed.is_updating) stringResource(R.string.rss_updating) else updated)
        },
        trailingContent = {
            Row(horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onUpdate, enabled = !busy) {
                    Text(stringResource(R.string.rss_update))
                }
                IconButton(onClick = onRemove, enabled = !busy) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.rss_remove_site))
                }
            }
        },
    )
}
