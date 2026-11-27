package dev.betterdsget.ui.rss

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.dsm.api.RssItem
import kotlinx.serialization.Serializable
import java.text.DateFormat
import java.util.Date

@Serializable
data class RssItemsKey(val feedId: String, val title: String) : NavKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RssItemsScreen(
    viewModel: RssItemsViewModel,
    title: String,
    onAdd: (String) -> Unit,
    onSignedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }

    Scaffold(
        topBar = { TopAppBar(title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                state.items.isEmpty() -> Text(
                    text = state.error?.let { stringResource(it) } ?: stringResource(R.string.rss_empty),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )

                else -> LazyColumn {
                    items(state.items, key = { it.download_uri.ifBlank { it.title } }) { item ->
                        ItemRow(item = item, onAdd = { onAdd(item.download_uri) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: RssItem, onAdd: () -> Unit) {
    val date = item.time.takeIf { it > 0 }
        ?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it * 1000)) }
    ListItem(
        headlineContent = { Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(listOfNotNull(item.size.ifBlank { null }, date).joinToString(" · "))
        },
        trailingContent = {
            TextButton(onClick = onAdd, enabled = item.download_uri.isNotBlank()) {
                Text(stringResource(R.string.bt_add))
            }
        },
    )
}
