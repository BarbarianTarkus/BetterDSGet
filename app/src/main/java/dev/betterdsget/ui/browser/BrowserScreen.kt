package dev.betterdsget.ui.browser

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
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
import dev.betterdsget.data.BrowserHistoryStore
import dev.betterdsget.data.HistoryEntry
import dev.betterdsget.ui.components.IconActionButton
import dev.betterdsget.ui.icons.AppIcons
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object BrowserKey : NavKey

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(
    browser: BrowserState,
    bookmarks: BookmarkStore,
    history: BrowserHistoryStore,
    homeUrl: String = "",
    onSetHome: (String) -> Unit = {},
    onAdd: ((String) -> Unit)? = null,
    onSettingsClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val savedBookmarks by bookmarks.bookmarks.collectAsStateWithLifecycle(emptyList())
    val savedHistory by history.history.collectAsStateWithLifecycle(emptyList())
    val webView = browser.webView
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var longPressedUrl by remember { mutableStateOf<String?>(null) }
    val isBookmarked = browser.url != null && savedBookmarks.any { it.url == browser.url }
    val urlStyle = MaterialTheme.typography.bodyMedium

    BackHandler(enabled = browser.canGoBack) { webView.goBack() }

    LaunchedEffect(browser.url, browser.title) {
        val current = browser.url
        if (!current.isNullOrBlank() && !current.startsWith("about:")) {
            history.add(
                HistoryEntry(
                    title = browser.title.ifBlank { current },
                    url = current,
                    visitedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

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
                    .padding(top = 12.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (browser.url?.startsWith("https") == true) {
                            Icon(
                                imageVector = AppIcons.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                imageVector = AppIcons.Public,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (browser.address.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.browser_address_hint),
                                    style = urlStyle,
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
                                textStyle = urlStyle.copy(color = MaterialTheme.colorScheme.onSurface),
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
                        IconButton(onClick = { webView.reload() }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = AppIcons.Refresh,
                                contentDescription = stringResource(R.string.refresh),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (savedBookmarks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Spacer(Modifier.width(16.dp))
                        savedBookmarks.forEach { bookmark ->
                            val active = bookmark.url == browser.url
                            Surface(
                                modifier = Modifier.combinedClickable(
                                    onClick = { browser.go(bookmark.url) },
                                    onLongClick = { showBookmarks = true },
                                ),
                                shape = CircleShape,
                                color = if (active) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                contentColor = if (active) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                border = if (active) {
                                    null
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = AppIcons.Bookmarks,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = bookmark.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 200.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(top = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconActionButton(
                                icon = AppIcons.Home,
                                contentDescription = stringResource(R.string.browser_home),
                                onClick = {
                                    if (homeUrl.isBlank()) onSettingsClick() else browser.go(homeUrl)
                                },
                            )
                            IconActionButton(
                                icon = if (isBookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isBookmarked) {
                                        R.string.browser_remove_bookmark
                                    } else {
                                        R.string.browser_add_bookmark
                                    },
                                ),
                                enabled = browser.url != null,
                                containerColor = if (isBookmarked) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (isBookmarked) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                onClick = {
                                    browser.url?.let { current ->
                                        scope.launch {
                                            if (isBookmarked) {
                                                bookmarks.remove(current)
                                            } else {
                                                bookmarks.add(
                                                    Bookmark(browser.title.ifBlank { current }, current),
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                            IconActionButton(
                                icon = AppIcons.List,
                                contentDescription = stringResource(R.string.browser_history),
                                onClick = { showHistory = true },
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconActionButton(
                                icon = AppIcons.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                enabled = browser.canGoBack,
                                onClick = { webView.goBack() },
                            )
                            IconActionButton(
                                icon = AppIcons.ArrowForward,
                                contentDescription = stringResource(R.string.forward),
                                enabled = browser.canGoForward,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = { webView.goForward() },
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
                        imageVector = AppIcons.Public,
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
                var homeSaved by remember(link) { mutableStateOf(false) }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (link.startsWith("magnet:", ignoreCase = true)) {
                                            R.string.browser_intercept_magnet
                                        } else {
                                            R.string.browser_intercept_direct
                                        },
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = link,
                                    style = urlStyle.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(
                                        if (link.startsWith("magnet:", ignoreCase = true)) {
                                            R.string.browser_meta_magnet
                                        } else {
                                            R.string.browser_meta_direct
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            IconButton(
                                onClick = { browser.interceptedUrl = null },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = stringResource(R.string.browser_dismiss),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onAdd != null) {
                                Button(onClick = {
                                    browser.interceptedUrl = null
                                    onAdd(link)
                                }) {
                                    Icon(
                                        imageVector = AppIcons.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.browser_add_task),
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    onSetHome(browser.address)
                                    homeSaved = true
                                },
                                enabled = browser.address.isNotBlank(),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Home,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (homeSaved) R.string.browser_home_saved else R.string.browser_set_home,
                                    ),
                                    modifier = Modifier.padding(start = 8.dp),
                                )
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
                                        Icon(
                                            AppIcons.Close,
                                            contentDescription = stringResource(R.string.browser_remove_bookmark),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            },
        )
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text(stringResource(R.string.browser_history)) },
            text = {
                if (savedHistory.isEmpty()) {
                    Text(stringResource(R.string.browser_no_history))
                } else {
                    LazyColumn {
                        items(savedHistory, key = { it.url }) { entry ->
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = entry.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = entry.url,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingContent = {
                                    TextButton(onClick = {
                                        showHistory = false
                                        browser.go(entry.url)
                                    }) {
                                        Text(stringResource(R.string.browser_open))
                                    }
                                },
                                trailingContent = {
                                    IconButton(onClick = { scope.launch { history.remove(entry.url) } }) {
                                        Icon(
                                            AppIcons.Close,
                                            contentDescription = stringResource(R.string.browser_remove_history),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (savedHistory.isNotEmpty()) {
                    TextButton(onClick = { scope.launch { history.clear() } }) {
                        Text(stringResource(R.string.browser_clear_history))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHistory = false }) {
                    Text(stringResource(R.string.cancel))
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
