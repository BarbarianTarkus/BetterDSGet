package dev.betterdsget.ui.bt

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import kotlinx.serialization.Serializable

@Serializable
data object BtSearchKey : NavKey

@Composable
fun BtSearchScreen(
    viewModel: BtSearchViewModel,
    onAdd: (String) -> Unit,
    onSignedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var keyword by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            viewModel.signedOutHandled()
            onSignedOut()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.bt_search_hint)) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.search(keyword) }),
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.search(keyword) }) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.bt_search))
                    }
                },
            )
        },
    ) { inner ->
        if (state.searching && state.results.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.padding(inner).fillMaxSize())
            return@Scaffold
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(inner)) {
            state.error?.let { error ->
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(error)) },
                        trailingContent = {
                            TextButton(onClick = { viewModel.clearError() }) {
                                Text(stringResource(R.string.cancel))
                            }
                        },
                    )
                }
            }
            if (state.results.isEmpty() && !state.searching) {
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.bt_empty)) },
                        supportingContent = { Text(stringResource(R.string.bt_empty_hint)) },
                    )
                }
            }
            items(state.results, key = { it.id.ifBlank { it.title } }) { result ->
                ListItem(
                    headlineContent = { Text(result.title, maxLines = 2) },
                    supportingContent = {
                        Text(
                            listOfNotNull(
                                result.size.takeIf { it.isNotBlank() },
                                "S ${result.seeds} · L ${result.leechs}",
                                result.module_title.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                        )
                    },
                    trailingContent = {
                        TextButton(onClick = { onAdd(result.download_uri) }) {
                            Text(stringResource(R.string.bt_add))
                        }
                    },
                )
            }
            if (state.searching) {
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.bt_searching)) },
                        leadingContent = { CircularProgressIndicator(modifier = Modifier.padding(4.dp)) },
                    )
                }
            }
        }
    }
}
