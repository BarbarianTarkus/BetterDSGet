package dev.betterdsget.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.R
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.api.TaskFile
import dev.betterdsget.ui.formatBytes
import dev.betterdsget.ui.formatSpeed

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun TaskDetailScreen(
    viewModel: TasksViewModel,
    taskId: String,
    onOpenLink: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val task = state.tasks.firstOrNull { it.id == taskId }
    var pendingDelete by remember { mutableStateOf(false) }
    var pendingDestination by remember { mutableStateOf(false) }
    var pendingCaptcha by remember { mutableStateOf(false) }
    var pendingPriority by remember { mutableStateOf(false) }
    var priorityFile by remember { mutableStateOf<TaskFile?>(null) }
    var detail by remember(taskId) { mutableStateOf<DsTask?>(null) }

    LaunchedEffect(taskId, task?.status) {
        if (task == null) viewModel.refresh()
        viewModel.loadDetail(taskId) { detail = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = task?.title ?: stringResource(R.string.nav_tasks),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
    ) { innerPadding ->
        if (task == null) {
            TaskDetailPlaceholder()
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = buildString {
                    append(statusText(task.status))
                    task.progress?.let { append(" · ${(it * 100).toInt()}%") }
                },
                style = MaterialTheme.typography.titleMedium,
            )
            task.progress?.let { progress ->
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    task.canResume() -> Button(onClick = { viewModel.resume(task) }) {
                        Text(stringResource(R.string.task_resume))
                    }

                    task.canPause() -> Button(onClick = { viewModel.pause(task) }) {
                        Text(stringResource(R.string.task_pause))
                    }
                }
                OutlinedButton(onClick = { pendingDestination = true }) {
                    Text(stringResource(R.string.task_change_destination))
                }
                if (task.status == "captcha_needed") {
                    OutlinedButton(onClick = { pendingCaptcha = true }) {
                        Text(stringResource(R.string.captcha_title))
                    }
                }
                OutlinedButton(onClick = { pendingPriority = true }) {
                    Text(stringResource(R.string.task_change_priority))
                }
                val source = task.additional?.detail?.uri.orEmpty()
                if (source.startsWith("http://") || source.startsWith("https://")) {
                    OutlinedButton(onClick = { onOpenLink(source) }) {
                        Text(stringResource(R.string.task_open_link))
                    }
                }
                if (task.canPause() || task.canResume()) {
                    OutlinedButton(onClick = { viewModel.finishNow(task) }) {
                        Text(stringResource(R.string.task_finish_now))
                    }
                }
                OutlinedButton(onClick = { pendingDelete = true }) {
                    Text(stringResource(R.string.task_delete))
                }
            }

            HorizontalDivider()

            InfoRow(stringResource(R.string.task_info_size), task.size.formatBytes())
            InfoRow(stringResource(R.string.task_info_downloaded), task.downloaded.formatBytes())
            InfoRow(stringResource(R.string.task_info_uploaded), task.uploaded.formatBytes())
            InfoRow(stringResource(R.string.task_info_down_speed), task.downloadSpeed.formatSpeed())
            InfoRow(stringResource(R.string.task_info_up_speed), task.uploadSpeed.formatSpeed())
            task.destination?.let { InfoRow(stringResource(R.string.task_info_destination), it) }
            val torrent = task.additional?.detail
            if (torrent != null && (torrent.total_peers > 0 || torrent.connected_seeders > 0)) {
                InfoRow(
                    stringResource(R.string.task_info_seeders),
                    torrent.connected_seeders.toString(),
                )
                InfoRow(
                    stringResource(R.string.task_info_leechers),
                    torrent.connected_leechers.toString(),
                )
                InfoRow(stringResource(R.string.task_info_peers), torrent.total_peers.toString())
            }
            InfoRow(stringResource(R.string.task_priority), priorityLabel(task.priority()))

            val peers = task.additional?.peer.orEmpty()
            if (peers.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.task_info_peer_list, peers.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                peers.take(MAX_PEERS).forEach { peer ->
                    Text(
                        text = "${peer.address.orEmpty()} · ${(peer.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "\u2193 ${peer.speed_download.formatSpeed()} " +
                            "\u2191 ${peer.speed_upload.formatSpeed()}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            val trackers = task.additional?.tracker.orEmpty()
            if (trackers.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.task_info_trackers, trackers.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                trackers.forEach { tracker ->
                    Text(
                        text = tracker.url.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${tracker.status.orEmpty()} · " +
                            stringResource(R.string.task_tracker_seeds, tracker.seeds) + " · " +
                            stringResource(R.string.task_tracker_peers, tracker.peers),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            val files = detail?.additional?.file.orEmpty()
            if (files.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.task_info_files, files.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                files.take(MAX_FILES).forEach { file ->
                    FileRow(
                        file = file,
                        onDownload = if (task.status == "finished") {
                            { viewModel.downloadFile(task.id, file.index, task.destination) }
                        } else {
                            null
                        },
                        onPriority = { priorityFile = file },
                    )
                }
            }
        }
    }

    if (pendingDelete && task != null) {
        DeleteTaskDialog(
            task = task,
            onDismiss = { pendingDelete = false },
            onConfirm = {
                viewModel.delete(task)
                pendingDelete = false
            },
        )
    }

    if (pendingPriority && task != null) {
        PriorityDialog(
            current = task.priority(),
            onDismiss = { pendingPriority = false },
            onPick = { priority ->
                viewModel.setPriority(task.id, priority)
                pendingPriority = false
            },
        )
    }

    val selectedFile = priorityFile
    if (selectedFile != null && task != null) {
        PriorityDialog(
            current = selectedFile.priority.orEmpty().ifBlank { "normal" },
            onDismiss = { priorityFile = null },
            onPick = { priority ->
                viewModel.setFilePriority(task.id, selectedFile.index, priority) { priorityFile = null }
            },
        )
    }

    if (pendingCaptcha && task != null) {        CaptchaDialog(
            taskId = task.id,
            load = { viewModel.captchaImage(it) },
            onDismiss = { pendingCaptcha = false },
            onSubmit = { code ->
                viewModel.submitCaptcha(task.id, code) { pendingCaptcha = false }
            },
        )
    }

    if (pendingDestination && task != null) {
        ChangeDestinationDialog(
            initial = task.destination.orEmpty(),
            onDismiss = { pendingDestination = false },
            onConfirm = { path ->
                viewModel.changeDestination(task.id, path)
                pendingDestination = false
            },
        )
    }
}

@Composable
private fun ChangeDestinationDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var path by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_change_destination)) },
        text = {
            OutlinedTextField(
                value = path,
                onValueChange = { path = it },
                singleLine = true,
                label = { Text(stringResource(R.string.task_info_destination)) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(path.trim()) },
                enabled = path.isNotBlank(),
            ) { Text(stringResource(R.string.settings_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun FileRow(file: TaskFile, onDownload: (() -> Unit)?, onPriority: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = file.filename.substringAfterLast('/'),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${file.size_downloaded.formatBytes()} / ${file.size.formatBytes()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onPriority != null) {
            TextButton(onClick = onPriority) { Text(priorityLabel(file.priority.orEmpty())) }
        }
        if (onDownload != null) {
            TextButton(onClick = onDownload) { Text(stringResource(R.string.task_download_file)) }
        }
    }
}

private const val MAX_FILES = 200
private const val MAX_PEERS = 20

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

