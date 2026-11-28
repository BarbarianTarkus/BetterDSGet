package dev.betterdsget.ui.tasks

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.dsm.DsmException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class CreateTaskKey(val link: String? = null) : NavKey

/** A torrent/NZB opened from another app, already read into memory. */
data class PendingUpload(val name: String, val bytes: ByteArray)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskScreen(
    viewModel: TasksViewModel,
    initialLink: String? = null,
    initialFile: PendingUpload? = null,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urls by remember { mutableStateOf(initialLink.orEmpty()) }
    var destination by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pickedName by remember { mutableStateOf(initialFile?.name) }
    var pickedBytes by remember { mutableStateOf(initialFile?.bytes) }
    var showFolders by remember { mutableStateOf(false) }
    var torrentTask by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            }.getOrNull() ?: "upload.torrent"
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                error = "Cannot read that file"
            } else {
                pickedName = name
                pickedBytes = bytes
            }
        }
    }

    fun submit() {
        if (busy) return
        val file = pickedBytes
        if (file == null && urls.isBlank()) return
        busy = true
        error = null
        val uploadName = pickedName ?: "upload"
        val done: (Throwable?, String?) -> Unit = { failure, taskId ->
            busy = false
            when {
                failure == null && taskId != null && file != null && uploadName.endsWith(".torrent", true) ->
                    torrentTask = taskId
                failure == null -> onDone()
                failure is DsmException -> error = "The NAS rejected the request (code ${failure.code})"
                failure is NotSignedInException -> onDone()
                else -> error = "Cannot reach the NAS"
            }
        }
        if (file != null) {
            viewModel.createFile(uploadName, file, destination, done)
        } else {
            val list = urls.lines().map { it.trim() }.filter { it.isNotEmpty() }
            viewModel.create(list, destination, username, password) { failure -> done(failure, null) }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.task_new)) }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = urls,
                onValueChange = { urls = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_new_urls)) },
                supportingText = { Text(stringResource(R.string.task_new_urls_hint)) },
                minLines = 4,
            )
            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_new_destination)) },
                supportingText = { Text(stringResource(R.string.task_new_destination_hint)) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showFolders = true }) {
                        Icon(Icons.Filled.List, contentDescription = stringResource(R.string.folder_pick_title))
                    }
                },
            )
            if (pickedBytes == null) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.task_new_username)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.task_new_password)) },
                    singleLine = true,
                )
            }
            OutlinedButton(
                onClick = { picker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.task_new_pick_file))
            }
            pickedName?.let {
                Text(
                    text = stringResource(R.string.task_new_file_picked, it),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            torrentTask?.let { id ->
                TorrentFilesDialog(
                    taskId = id,
                    load = { viewModel.torrentFiles(it) },
                    onDismiss = { torrentTask = null; onDone() },
                    onConfirm = { unchecked ->
                        viewModel.dropTorrentFiles(id, unchecked)
                        torrentTask = null
                        onDone()
                    },
                )
            }
            if (showFolders) {
                FolderPickerDialog(
                    startPath = destination,
                    load = { path -> viewModel.folders(path) },
                    onDismiss = { showFolders = false },
                    onPick = {
                        destination = it
                        showFolders = false
                    },
                )
            }
            Button(
                onClick = ::submit,
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && (urls.isNotBlank() || pickedBytes != null),
            ) {
                Text(stringResource(R.string.task_new_add))
            }
        }
    }
}
