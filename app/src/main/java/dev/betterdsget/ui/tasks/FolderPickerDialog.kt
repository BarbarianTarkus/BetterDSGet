package dev.betterdsget.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.betterdsget.R
import dev.betterdsget.dsm.api.CoreFile

/** Browser for the NAS file system, limited to folders. */
@Composable
fun FolderPickerDialog(
    startPath: String,
    load: suspend (String) -> List<CoreFile>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    // A relative value (some DSM settings store "downloads") must still start at the root.
    var path by remember(startPath) { mutableStateOf(startPath.takeIf { it.startsWith("/") } ?: "/") }
    var folders by remember { mutableStateOf<List<CoreFile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(path) {
        loading = true
        folders = runCatching { load(path) }.getOrDefault(emptyList())
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(path) },
        text = {
            if (loading) {
                CircularProgressIndicator()
            } else {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    if (path != "/") {
                        item {
                            ListItem(
                                headlineContent = { Text("..") },
                                modifier = Modifier.clickable { path = path.trimEnd('/').substringBeforeLast('/').ifBlank { "/" } },
                            )
                        }
                    }
                    items(folders, key = { it.path }) { folder ->
                        ListItem(
                            headlineContent = { Text(folder.name) },
                            modifier = Modifier.clickable { path = folder.path },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(path) }) { Text(stringResource(R.string.folder_use)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

