package dev.betterdsget.ui.browser

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.data.Bookmark
import dev.betterdsget.data.BookmarkStore
import dev.betterdsget.ui.theme.tabular
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object BrowserKey : NavKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    browser: BrowserState,
    bookmarks: BookmarkStore,
    onAdd: ((String) -> Unit)? = null,
    onSettingsClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val savedBookmarks by bookmarks.bookmarks.collectAsStateWithLifecycle(emptyList())
    val webView = browser.webView
    var showBookmarks by remember { mutableStateOf(false) }
    var longPressedUrl by remember { mutableStateOf<String?>(null) }
    val isBookmarked = browser.url != null && savedBookmarks.any { it.url == browser.url }

    BackHandler(enabled = browser.canGoBack) { webView.goBack() }

    DisposableEffect(webView) {
        webView.setOnLongClickListener { view ->
            val hit = (view as? WebView)?.hitTestResult ?: return@setOnLongClickListener false
            val type = hit.type
            if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            ) {
                val extra = hit.extra
                if (!extra.isNullOrBlank()) {
                    longPressedUrl = extra
                    return@setOnLongClickListener true
                }
            }
            false
        }
        onDispose {
            webView.setOnLongClickListener(null)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(top = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(onClick = { webView.goBack() }, enabled = browser.canGoBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                    IconButton(onClick = { webView.goForward() }, enabled = browser.canGoForward) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (browser.url?.startsWith("https") == true) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (browser.address.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.browser_address_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = browser.address,
                                    onValueChange = { browser.address = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Go,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onGo = { browser.go(browser.address) },
                                        onDone = { browser.go(browser.address) },
                                    ),
                                )
                            }
                            if (browser.url != null) {
                                IconButton(onClick = { webView.reload() }, modifier = Modifier.size(30.dp)) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = stringResource(R.string.refresh),
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val current = browser.url ?: return@IconButton
                                    scope.launch {
                                        bookmarks.add(Bookmark(browser.title.ifBlank { current }, current))
                                    }
                                },
                                enabled = browser.url != null,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Star else Icons.Filled.Star,
                                    contentDescription = stringResource(R.string.browser_add_bookmark),
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showBookmarks = true }) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ) {
                                    Text(
                                        text = "${savedBookmarks.size}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = stringResource(R.string.browser_bookmarks),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = stringResource(R.string.nav_settings),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                if (savedBookmarks.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(savedBookmarks.take(8), key = { it.url }) { bookmark ->
                            AssistChip(
                                onClick = { browser.go(bookmark.url) },
                                label = {
                                    Text(
                                        text = bookmark.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxSize(),
            )
            if (browser.url.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.browser_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            browser.interceptedUrl?.let { link ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 3.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.browser_intercepted),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = link,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onAdd != null) {
                                FilledTonalButton(onClick = {
                                    browser.interceptedUrl = null
                                    onAdd(link)
                                }) { Text(stringResource(R.string.browser_add_task)) }
                            }
                            TextButton(onClick = { browser.interceptedUrl = null }) {
                                Text(stringResource(R.string.browser_dismiss))
                            }
                        }
                    }
                }
            }
        }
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
                                headlineContent = {
                                    Text(
                                        text = bookmark.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = bookmark.url,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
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

    longPressedUrl?.let { targetUrl ->
        AlertDialog(
            onDismissRequest = { longPressedUrl = null },
            title = { Text("Link", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                if (onAdd != null) {
                    TextButton(onClick = {
                        longPressedUrl = null
                        onAdd(targetUrl)
                    }) {
                        Text("Send to NAS")
                    }
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        longPressedUrl = null
                        browser.go(targetUrl)
                    }) {
                        Text(stringResource(R.string.browser_open))
                    }
                    TextButton(onClick = { longPressedUrl = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
        )
    }
}
