package dev.betterdsget.ui.browser

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.data.Bookmark
import dev.betterdsget.data.BookmarkStore
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object BrowserKey : NavKey

@Composable
fun BrowserScreen(browser: BrowserState, bookmarks: BookmarkStore) {
    val scope = rememberCoroutineScope()
    val savedBookmarks by bookmarks.bookmarks.collectAsStateWithLifecycle(emptyList())
    val webView = browser.webView
    var showBookmarks by remember { mutableStateOf(false) }

    BackHandler(enabled = browser.canGoBack) { webView.goBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = browser.address,
                        onValueChange = { browser.address = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardActions = KeyboardActions(
                            onDone = { browser.go(browser.address) },
                        ),
                        placeholder = { Text(stringResource(R.string.browser_address_hint)) },
                    )
                },
                actions = {
                    IconButton(onClick = { webView.goBack() }, enabled = browser.canGoBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = null)
                    }
                    IconButton(onClick = { webView.goForward() }, enabled = browser.canGoForward) {
                        Icon(Icons.Filled.ArrowForward, contentDescription = null)
                    }
                    IconButton(
                        onClick = {
                            val current = browser.url ?: return@IconButton
                            scope.launch {
                                bookmarks.add(Bookmark(browser.title.ifBlank { current }, current))
                            }
                        },
                        enabled = browser.url != null,
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = stringResource(R.string.browser_add_bookmark))
                    }
                    IconButton(onClick = { showBookmarks = true }) {
                        Text("${savedBookmarks.size}")
                    }
                },
            )
        },
    ) { inner ->
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize().padding(inner),
        )
    }

    if (showBookmarks) {
        AlertDialog(
            onDismissRequest = { showBookmarks = false },
            confirmButton = {
                TextButton(onClick = { showBookmarks = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            title = { Text(stringResource(R.string.browser_bookmarks)) },
            text = {
                if (savedBookmarks.isEmpty()) {
                    Text(stringResource(R.string.browser_no_bookmarks))
                } else {
                    LazyColumn {
                        items(savedBookmarks, key = { it.url }) { bookmark ->
                            ListItem(
                                headlineContent = { Text(bookmark.title) },
                                supportingContent = { Text(bookmark.url, maxLines = 1) },
                                leadingContent = {
                                    TextButton(onClick = {
                                        showBookmarks = false
                                        browser.go(bookmark.url)
                                    }) {
                                        Text(stringResource(R.string.browser_open))
                                    }
                                },
                                trailingContent = {
                                    IconButton(onClick = { scope.launch { bookmarks.remove(bookmark.url) } }) {
                                        Icon(Icons.Filled.Close, contentDescription = null)
                                    }
                                },
                            )
                        }
                    }
                }
            },
        )
    }
}
