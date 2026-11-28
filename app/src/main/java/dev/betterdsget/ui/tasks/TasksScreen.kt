package dev.betterdsget.ui.tasks

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.ui.formatBytes
import dev.betterdsget.ui.formatSpeed
import kotlinx.serialization.Serializable

@Serializable
data object TasksKey : NavKey

@Serializable
data class TaskDetailKey(val taskId: String) : NavKey

/** Statuses Download Station reports; anything unknown is shown as it comes. */
@StringRes
internal fun statusLabel(status: String): Int? = when (status) {
    "waiting", "filehosting_waiting" -> R.string.task_status_waiting
    "downloading" -> R.string.task_status_downloading
    "paused" -> R.string.task_status_paused
    "finishing" -> R.string.task_status_finishing
    "finished" -> R.string.task_status_finished
    "hash_checking" -> R.string.task_status_checking
    "seeding" -> R.string.task_status_seeding
    "extracting" -> R.string.task_status_extracting
    "error" -> R.string.task_status_error
    "captcha_needed" -> R.string.task_status_captcha
    else -> null
}

@Composable
internal fun statusText(status: String): String =
    statusLabel(status)?.let { stringResource(it) } ?: status

internal fun DsTask.canPause(): Boolean =
    status in setOf("waiting", "downloading", "seeding", "hash_checking", "extracting", "finishing")

internal fun DsTask.canResume(): Boolean = status == "paused" || status == "error"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    onTaskClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onCreateClick: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<DsTask?>(null) }
    var pendingClear by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(TaskSort.DEFAULT) }
    var ascending by rememberSaveable { mutableStateOf(true) }
    var sortMenu by remember { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selecting by rememberSaveable { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var pendingBulkDelete by remember { mutableStateOf(false) }
    LaunchedEffect(state.tasks) {
        selected.retainAll(state.tasks.map { it.id }.toSet())
    }
    val notifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(Unit) {
        viewModel.setActive(true)
        onDispose { viewModel.setActive(false) }
    }
    LaunchedEffect(state.signedOut) {
        if (state.signedOut) onSignedOut()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (selecting) {
                        IconButton(
                            onClick = {
                                selecting = false
                                selected.clear()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cancel),
                            )
                        }
                    }
                },
                title = {
                    if (selecting) {
                        Text(stringResource(R.string.task_selected, selected.size))
                    } else if (searching) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.task_search_hint)) },
                            singleLine = true,
                        )
                    } else {
                        Text(stringResource(R.string.nav_tasks))
                    }
                },
                actions = {
                    if (selecting) {
                        val chosen = state.tasks.filter { it.id in selected }
                        TextButton(
                            onClick = { viewModel.actOnAll("pause", chosen.filter { it.canPause() }.map { it.id }) },
                            enabled = chosen.any { it.canPause() },
                        ) { Text(stringResource(R.string.task_pause)) }
                        TextButton(
                            onClick = { viewModel.actOnAll("resume", chosen.filter { it.canResume() }.map { it.id }) },
                            enabled = chosen.any { it.canResume() },
                        ) { Text(stringResource(R.string.task_resume)) }
                        TextButton(
                            onClick = { pendingBulkDelete = true },
                            enabled = selected.isNotEmpty(),
                        ) { Text(stringResource(R.string.task_delete)) }
                    } else if (searching) {
                        IconButton(
                            onClick = {
                                searching = false
                                query = ""
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.task_search_close),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { searching = true },
                            enabled = state.tasks.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.task_search),
                            )
                        }
                        IconButton(
                            onClick = { selecting = true },
                            enabled = state.tasks.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = stringResource(R.string.task_select),
                            )
                        }
                    }
                    if (!selecting) {
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.List,
                            contentDescription = stringResource(R.string.task_sort),
                        )
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            TaskSort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(option.label)) },
                                    onClick = { sort = option; sortMenu = false },
                                )
                            }
                        }
                    }
                    if (sort != TaskSort.DEFAULT) {
                        IconButton(
                            onClick = { ascending = !ascending },
                            modifier = Modifier.rotate(if (ascending) 180f else 0f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = stringResource(
                                    if (ascending) R.string.task_sort_ascending else R.string.task_sort_descending,
                                ),
                            )
                        }
                    }
                    IconButton(
                        onClick = { pendingClear = true },
                        enabled = state.tasks.any { it.status == "finished" },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.task_clear_completed),
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                        )
                    }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!selecting) {
                FloatingActionButton(onClick = onCreateClick) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.task_new),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.tasks.isNotEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                    FilterRow(filter, onFilter = { filter = it })
                    val visible = state.tasks.filter { task ->
                        task.matches(query) && when (filter) {
                            TaskFilter.ALL -> true
                            TaskFilter.ACTIVE -> task.canPause() || task.canResume()
                            TaskFilter.INACTIVE -> !task.canPause() && !task.canResume()
                            TaskFilter.EMULE -> task.type == "emule"
                        }
                    }.sortedFor(sort, ascending)
                    if (visible.isEmpty()) {
                        Text(
                            text = stringResource(R.string.tasks_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(visible, key = { it.id }) { task ->
                            TaskRow(
                                task = task,
                                selecting = selecting,
                                selected = task.id in selected,
                                onClick = {
                                    if (selecting) {
                                        if (task.id in selected) selected.remove(task.id) else selected.add(task.id)
                                    } else {
                                        onTaskClick(task.id)
                                    }
                                },
                                onPause = { viewModel.pause(task) },
                                onResume = { viewModel.resume(task) },
                                onDelete = { pendingDelete = task },
                            )
                            HorizontalDivider()
                        }
                    }
                }

                state.loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                state.error != null -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(state.error!!),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TextButton(onClick = viewModel::refresh) {
                        Text(stringResource(R.string.task_retry))
                    }
                }

                else -> Text(
                    text = stringResource(R.string.tasks_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }

    pendingDelete?.let { task ->
        DeleteTaskDialog(
            task = task,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                viewModel.delete(task)
                pendingDelete = null
            },
        )
    }

    if (pendingBulkDelete) {
        AlertDialog(
            onDismissRequest = { pendingBulkDelete = false },
            title = { Text(stringResource(R.string.task_delete)) },
            text = { Text(stringResource(R.string.task_bulk_delete_body, selected.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.actOnAll("delete", selected.toList())
                        selected.clear()
                        selecting = false
                        pendingBulkDelete = false
                    },
                ) { Text(stringResource(R.string.task_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBulkDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (pendingClear) {
        val count = state.tasks.count { it.status == "finished" }
        AlertDialog(
            onDismissRequest = { pendingClear = false },
            title = { Text(stringResource(R.string.task_clear_completed)) },
            text = { Text(stringResource(R.string.task_clear_body, count)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearCompleted()
                        pendingClear = false
                    },
                ) { Text(stringResource(R.string.task_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingClear = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

internal enum class TaskSort(@StringRes val label: Int) {
    DEFAULT(R.string.task_sort_default),
    NAME(R.string.task_sort_name),
    SIZE(R.string.task_sort_size),
    PROGRESS(R.string.task_sort_progress),
}

/** Case-insensitive title match; a blank query matches everything. */
internal fun DsTask.matches(query: String): Boolean =
    query.isBlank() || title.contains(query.trim(), ignoreCase = true)

/** Sorts the task list for the given option; [TaskSort.DEFAULT] keeps the server order. */
internal fun List<DsTask>.sortedFor(sort: TaskSort, ascending: Boolean): List<DsTask> =
    when (sort) {
        TaskSort.DEFAULT -> this
        TaskSort.NAME -> sortedBy { it.title.lowercase() }
        TaskSort.SIZE -> sortedBy { it.size }
        TaskSort.PROGRESS -> sortedBy { it.progress ?: 0f }
    }.let { sorted -> if (ascending || sort == TaskSort.DEFAULT) sorted else sorted.reversed() }

internal enum class TaskFilter(@StringRes val label: Int) {    ALL(R.string.filter_all),
    ACTIVE(R.string.filter_active),
    INACTIVE(R.string.filter_inactive),
    EMULE(R.string.filter_emule),
}

@Composable
private fun FilterRow(current: TaskFilter, onFilter: (TaskFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TaskFilter.entries.forEach { option ->
            FilterChip(
                selected = option == current,
                onClick = { onFilter(option) },
                label = { Text(stringResource(option.label)) },
            )
        }
    }
}

@Composable
private fun TaskRow(
    task: DsTask,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = if (selecting) {
            {
                Checkbox(checked = selected, onCheckedChange = null)
            }
        } else {
            null
        },
        headlineContent = {
            Text(task.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = buildString {
                        append(statusText(task.status))
                        task.progress?.let { append(" · ${(it * 100).toInt()}%") }
                        val speed = task.downloadSpeed
                        if (speed > 0) append(" · ${speed.formatSpeed()}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                task.progress?.let { progress ->
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        trailingContent = if (selecting) {
            null
        } else {
            {
                Row {
                    when {
                        task.canResume() -> TextButton(onClick = onResume) {
                            Text(stringResource(R.string.task_resume))
                        }
                        task.canPause() -> TextButton(onClick = onPause) {
                            Text(stringResource(R.string.task_pause))
                        }
                    }
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.task_delete)) }
                }
            }
        },
    )
}

@Composable
internal fun DeleteTaskDialog(
    task: DsTask,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(task.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.task_delete_body))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.task_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
fun TaskDetailPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.tasks_select_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
