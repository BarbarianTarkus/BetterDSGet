package dev.betterdsget.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import dev.betterdsget.R
import dev.betterdsget.dsm.api.BtFile
import dev.betterdsget.ui.formatBytes

/**
 * Lets the user choose which files of a torrent to download. Unchecked files are
 * sent back as "not wanted"; files stay checked by default, as Download Station does.
 */
@Composable
fun TorrentFilesDialog(
    taskId: String,
    load: suspend (String) -> List<BtFile>,
    onDismiss: () -> Unit,
    onConfirm: (List<Int>) -> Unit,
) {
    var files by remember(taskId) { mutableStateOf<List<BtFile>?>(null) }
    var unchecked by remember(taskId) { mutableStateOf(setOf<Int>()) }

    LaunchedEffect(taskId) {
        files = load(taskId)
        if (files.orEmpty().isEmpty()) onDismiss()
    }

    val loaded = files
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.torrent_files_title)) },
        text = {
            when {
                loaded == null -> CircularWavyProgressIndicator()
                else -> LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(loaded, key = { it.index }) { file ->
                        val checked = file.index !in unchecked
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    unchecked = if (checked) unchecked + file.index else unchecked - file.index
                                },
                            )
                            Column(
                                modifier = Modifier.padding(start = 8.dp, end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    file.size.formatBytes(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(unchecked.toList()) },
                enabled = loaded != null,
            ) { Text(stringResource(R.string.settings_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
