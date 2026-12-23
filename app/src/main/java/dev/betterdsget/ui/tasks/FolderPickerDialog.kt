package dev.betterdsget.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.BetterDSGetApplication
import dev.betterdsget.R
import dev.betterdsget.data.AppPreferences
import dev.betterdsget.dsm.api.CoreFile
import dev.betterdsget.ui.ErrorMessage
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.toErrorMessage
import kotlinx.coroutines.launch

/** Browser for the NAS file system, limited to folders. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPickerDialog(
    startPath: String,
    load: suspend (String) -> List<CoreFile>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    create: (suspend (path: String, name: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        (context.applicationContext as BetterDSGetApplication).container.preferences
    }
    val prefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val scope = rememberCoroutineScope()

    // A relative value (some DSM settings store "downloads") must still start at the root.
    var path by remember(startPath) { mutableStateOf(startPath.takeIf { it.startsWith("/") } ?: "/") }
    var folders by remember { mutableStateOf<List<CoreFile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var reloadKey by remember { mutableStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<ErrorMessage?>(null) }

    LaunchedEffect(path, reloadKey) {
        loading = true
        folders = runCatching { load(path) }.getOrDefault(emptyList())
        loading = false
    }

    val trimmedQuery = query.trim()
    val filteredRecent = remember(prefs.recentFolders, trimmedQuery) {
        if (trimmedQuery.isBlank()) {
            prefs.recentFolders
        } else {
            prefs.recentFolders.filter { it.contains(trimmedQuery, ignoreCase = true) }
        }
    }
    val filteredFolders = remember(folders, trimmedQuery) {
        if (trimmedQuery.isBlank()) {
            folders
        } else {
            folders.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.folder_pick_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = path,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(AppIcons.Close, contentDescription = stringResource(R.string.cancel))
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.folder_search_hint)) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = stringResource(R.string.cancel),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (loading) {
                    CircularWavyProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (filteredRecent.isNotEmpty()) {
                            item(key = "header_recent") {
                                Text(
                                    text = stringResource(R.string.folder_recent),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                                )
                            }
                            items(filteredRecent, key = { "recent:$it" }) { recent ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            scope.launch {
                                                preferences.addRecentFolder(recent)
                                                onPick(recent)
                                            }
                                        },
                                ) {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = recent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        leadingContent = {
                                            Icon(AppIcons.Refresh, contentDescription = null)
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    )
                                }
                            }
                        }
                        item(key = "header_browse") {
                            Text(
                                text = stringResource(R.string.folder_browse),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(
                                    top = if (filteredRecent.isNotEmpty()) 8.dp else 4.dp,
                                    bottom = 2.dp,
                                ),
                            )
                        }
                        if (path != "/") {
                            item(key = "up") {
                                ListItem(
                                    headlineContent = { Text("..") },
                                    leadingContent = {
                                        Icon(AppIcons.KeyboardArrowUp, contentDescription = null)
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            path = path.trimEnd('/').substringBeforeLast('/').ifBlank { "/" }
                                        },
                                )
                            }
                        }
                        if (filteredFolders.isEmpty()) {
                            item(key = "empty") {
                                Text(
                                    text = stringResource(R.string.folder_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        } else {
                            items(filteredFolders, key = { it.path }) { folder ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = folder.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingContent = {
                                        Icon(AppIcons.Home, contentDescription = null)
                                    },
                                    trailingContent = {
                                        Icon(AppIcons.KeyboardArrowRight, contentDescription = null)
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { path = folder.path },
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (create != null) {
                    TextButton(
                        onClick = {
                            newFolderName = ""
                            createError = null
                            showCreate = true
                        },
                        enabled = !loading,
                    ) { Text(stringResource(R.string.folder_new)) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                TextButton(
                    onClick = {
                        scope.launch {
                            preferences.addRecentFolder(path)
                            onPick(path)
                        }
                    },
                ) { Text(stringResource(R.string.folder_use)) }
            }
        }
    }

    if (showCreate && create != null) {
        val trimmedName = newFolderName.trim()
        val invalidName = '/' in trimmedName || trimmedName == "." || trimmedName == ".."
        AlertDialog(
            onDismissRequest = { if (!creating) showCreate = false },
            title = { Text(stringResource(R.string.folder_new_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = {
                            newFolderName = it
                            createError = null
                        },
                        label = { Text(stringResource(R.string.folder_new_name)) },
                        isError = invalidName,
                        supportingText = if (invalidName) {
                            { Text(stringResource(R.string.folder_name_invalid)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        enabled = !creating,
                    )
                    val errText = createError?.let { err ->
                        err.code?.let { stringResource(err.res, it) } ?: stringResource(err.res)
                    }
                    if (errText != null) {
                        Text(
                            text = errText,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !creating && trimmedName.isNotEmpty() && !invalidName,
                    onClick = {
                        creating = true
                        scope.launch {
                            val result = runCatching { create(path, trimmedName) }
                            creating = false
                            result.onSuccess {
                                showCreate = false
                                newFolderName = ""
                                reloadKey++
                            }.onFailure { createError = it.toErrorMessage() }
                        }
                    },
                ) { Text(stringResource(R.string.folder_create)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreate = false },
                    enabled = !creating,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}