package dev.betterdsget.ui.tasks

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.data.PollInterval
import dev.betterdsget.data.TitleTag
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.ui.components.CountFilterChip
import dev.betterdsget.ui.components.ExpressiveCard
import dev.betterdsget.ui.components.ExpressiveTextField
import dev.betterdsget.ui.components.StatusPill
import dev.betterdsget.ui.components.TagBadges
import dev.betterdsget.ui.components.allMatch
import dev.betterdsget.ui.components.matches
import dev.betterdsget.ui.components.matching
import dev.betterdsget.ui.formatBytes
import dev.betterdsget.ui.formatSpeed
import dev.betterdsget.ui.formatTaskTime
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.previews.PreviewLightDark
import dev.betterdsget.ui.previews.PreviewSurface
import dev.betterdsget.ui.previews.previewTask
import dev.betterdsget.ui.taskErrorRes
import dev.betterdsget.ui.theme.LocalExtendedColors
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

/** Statuses the Waiting filter groups; they are neither running nor done. */
private val WAITING_STATUSES = setOf("waiting", "filehosting_waiting", "captcha_needed")

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    onTaskClick: (String) -> Unit,
    onCreateClick: () -> Unit,
    onSignedOut: () -> Unit,
    nasName: String = "",
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs by viewModel.preferencesState.collectAsStateWithLifecycle()
    val errorText = state.error?.let { res ->
        state.errorCode?.let { stringResource(res, it) } ?: stringResource(res)
    }
    var pendingDelete by remember { mutableStateOf<DsTask?>(null) }
    var fullTitleTask by remember { mutableStateOf<DsTask?>(null) }
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingClear by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(TaskSort.DATE) }
    var ascending by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(prefs.defaultFilter, prefs.defaultSort, prefs.sortAscending) {
        TaskFilter.entries.firstOrNull { it.name == prefs.defaultFilter }?.let { filter = it }
        TaskSort.entries.firstOrNull { it.name == prefs.defaultSort }?.let { sort = it }
        ascending = prefs.sortAscending
    }
    var sortMenu by remember { mutableStateOf(false) }
    var overflowMenu by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTags by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val titleTags = prefs.titleTags
    LaunchedEffect(titleTags) {
        // Saved filter choices may outlive a deleted tag; keep only known ones.
        if (titleTags.isEmpty()) return@LaunchedEffect
        val known = titleTags.map { it.text }.toSet()
        if (selectedTags.any { it !in known }) selectedTags = selectedTags intersect known
    }
    var selecting by rememberSaveable { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var pendingBulkDelete by remember { mutableStateOf(false) }
    val performBulkDelete = {
        viewModel.actOnAll("delete", selected.toList())
        selected.clear()
        selecting = false
    }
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

    val activeTags = titleTags.filter { it.text in selectedTags }
    val visible = state.tasks
        .withoutHiddenEmule(filter, prefs.showEmuleTasks)
        .filter { task -> task.matches(query) && task.matchesFilter(filter) && activeTags.allMatch(task.title) }
        .sortedFor(sort, ascending)
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40 }
    }
    val clipboard = LocalClipboard.current
    var dismissedClipboardLink by remember { mutableStateOf<String?>(null) }
    var clipboardText by remember { mutableStateOf<String?>(null) }
    // Re-read on every refresh so a newly copied link can replace a dismissed one.
    LaunchedEffect(clipboard, state.tasks) {
        clipboardText = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text?.toString()?.trim()
    }
    val clipboardLink = clipboardText?.takeIf { text ->
        text.isNotEmpty() && text != dismissedClipboardLink && isDownloadLink(text)
    }

    Scaffold(
        // The app's own Scaffold already applied the system insets around this screen.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (selecting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                selecting = false
                                selected.clear()
                            },
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = stringResource(R.string.cancel),
                            )
                        }
                        Text(
                            text = stringResource(R.string.task_selected, selected.size),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (selected.size == state.tasks.size) selected.clear()
                                else selected.addAll(state.tasks.map { it.id })
                            },
                        ) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = stringResource(R.string.task_select),
                            )
                        }
                        PauseIconButton(
                            onClick = {
                                viewModel.actOnAll(
                                    "pause",
                                    state.tasks.filter { it.id in selected && it.canPause() }.map { it.id },
                                )
                            },
                            enabled = state.tasks.any { it.id in selected && it.canPause() },
                        )
                        IconButton(
                            onClick = {
                                viewModel.actOnAll(
                                    "resume",
                                    state.tasks.filter { it.id in selected && it.canResume() }.map { it.id },
                                )
                            },
                            enabled = state.tasks.any { it.id in selected && it.canResume() },
                        ) {
                            Icon(
                                imageVector = AppIcons.PlayArrow,
                                contentDescription = stringResource(R.string.task_resume),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (prefs.confirmBeforeDelete) pendingBulkDelete = true
                                else performBulkDelete()
                            },
                            enabled = selected.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = AppIcons.Delete,
                                contentDescription = stringResource(R.string.task_delete),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.weight(1f),
                            placeholder = stringResource(R.string.task_search),
                            singleLine = true,
                            leadingIcon = AppIcons.Search,
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            imageVector = AppIcons.Close,
                                            contentDescription = stringResource(R.string.task_search_close),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        )
                        Box {
                            IconButton(onClick = { sortMenu = true }) {
                                Icon(
                                    imageVector = AppIcons.Sort,
                                    contentDescription = stringResource(R.string.task_sort),
                                )
                            }
                            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                TaskSort.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(option.label)) },
                                        trailingIcon = { CheckMark(option == sort) },
                                        onClick = {
                                            sort = option
                                            // Newest first is what "recent" means; keep other sorts as chosen.
                                            if (option == TaskSort.DATE) ascending = false
                                            sortMenu = false
                                            viewModel.setTaskSort(option.name, ascending)
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_sort_ascending)) },
                                    trailingIcon = { CheckMark(ascending) },
                                    onClick = {
                                        ascending = true
                                        sortMenu = false
                                        viewModel.setTaskSort(sort.name, true)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_sort_descending)) },
                                    trailingIcon = { CheckMark(!ascending) },
                                    onClick = {
                                        ascending = false
                                        sortMenu = false
                                        viewModel.setTaskSort(sort.name, false)
                                    },
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { overflowMenu = true }) {
                                Icon(
                                    imageVector = AppIcons.MoreVert,
                                    contentDescription = stringResource(R.string.more_options),
                                )
                            }
                            DropdownMenu(
                                expanded = overflowMenu,
                                onDismissRequest = { overflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = nasName.ifBlank { stringResource(R.string.nas_fallback) },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    enabled = false,
                                    onClick = {},
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_pause_all)) },
                                    enabled = state.tasks.any { it.canPause() },
                                    onClick = {
                                        viewModel.actOnAll(
                                            "pause",
                                            state.tasks.filter { it.canPause() }.map { it.id },
                                        )
                                        overflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_resume_all)) },
                                    enabled = state.tasks.any { it.canResume() },
                                    onClick = {
                                        viewModel.actOnAll(
                                            "resume",
                                            state.tasks.filter { it.canResume() }.map { it.id },
                                        )
                                        overflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.tasks_slow_mode)) },
                                    trailingIcon = { CheckMark(state.slowMode) },
                                    onClick = {
                                        viewModel.toggleSlowMode()
                                        overflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.tasks_show_emule)) },
                                    trailingIcon = { CheckMark(prefs.showEmuleTasks) },
                                    onClick = {
                                        viewModel.setShowEmuleTasks(!prefs.showEmuleTasks)
                                        overflowMenu = false
                                    },
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_select)) },
                                    enabled = state.tasks.isNotEmpty(),
                                    onClick = {
                                        selecting = true
                                        overflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_clear_completed)) },
                                    enabled = state.tasks.any { it.status == "finished" },
                                    onClick = {
                                        pendingClear = true
                                        overflowMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!selecting) {
                ExtendedFloatingActionButton(
                    onClick = onCreateClick,
                    expanded = fabExpanded,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = { Icon(AppIcons.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.task_new), maxLines = 1) },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (clipboardLink != null) {
                ClipboardLinkBanner(
                    link = clipboardLink,
                    onOpenCreate = onCreateClick,
                    onDismiss = { dismissedClipboardLink = clipboardLink },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    state.tasks.isNotEmpty() -> PullToRefreshBox(
                        isRefreshing = state.loading,
                        onRefresh = viewModel::refresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (errorText != null) {
                                item(key = "task_error") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = errorText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(onClick = viewModel::clearError) {
                                                Text(
                                                    text = stringResource(R.string.cancel),
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                FilterRow(
                                    tasks = state.tasks,
                                    current = filter,
                                    showEmule = prefs.showEmuleTasks,
                                    onFilter = { option ->
                                        filter = option
                                        viewModel.setTaskFilter(option.name)
                                    },
                                )
                            }
                            if (titleTags.isNotEmpty()) {
                                item {
                                    TagFilterRow(
                                        tasks = state.tasks,
                                        tags = titleTags,
                                        selected = selectedTags,
                                        onToggle = { tag ->
                                            selectedTags = if (tag.text in selectedTags) {
                                                selectedTags - tag.text
                                            } else {
                                                selectedTags + tag.text
                                            }
                                        },
                                    )
                                }
                            }
                            item {
                                SummaryCard(
                                    tasks = state.tasks,
                                    onPauseAll = {
                                        viewModel.actOnAll("pause", state.tasks.filter { it.canPause() }.map { it.id })
                                    },
                                    onResumeAll = {
                                        viewModel.actOnAll("resume", state.tasks.filter { it.canResume() }.map { it.id })
                                    },
                                )
                            }
                            if (visible.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier.fillParentMaxWidth().padding(top = 24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EmptyState()
                                    }
                                }
                            } else {
                                items(visible, key = { it.id }) { task ->
                                    val expanded = task.id in expandedIds
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        SwipeableTaskCard(
                                            task = task,
                                            tags = titleTags,
                                            selecting = selecting,
                                            selected = task.id in selected,
                                            expanded = expanded,
                                            onToggleExpand = {
                                                expandedIds = if (expanded) expandedIds - task.id else expandedIds + task.id
                                            },
                                            onViewFullTitle = { fullTitleTask = task },
                                            onClick = {
                                                if (selecting) {
                                                    if (task.id in selected) selected.remove(task.id)
                                                    else selected.add(task.id)
                                                } else {
                                                    onTaskClick(task.id)
                                                }
                                            },
                                            onToggleSelect = {
                                                if (!selecting) selecting = true
                                                if (task.id in selected) selected.remove(task.id)
                                                else selected.add(task.id)
                                            },
                                            onPause = { viewModel.pause(task) },
                                            onResume = { viewModel.resume(task) },
                                            onDelete = {
                                                if (prefs.confirmBeforeDelete) pendingDelete = task
                                                else viewModel.delete(task)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.loading -> CircularWavyProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                    )

                    state.error != null -> Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = errorText.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        TextButton(onClick = viewModel::refresh) {
                            Text(stringResource(R.string.task_retry))
                        }
                    }

                    else -> EmptyState(modifier = Modifier.align(Alignment.Center))
                }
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

    fullTitleTask?.let { task ->
        FullTitleTaskDialog(
            task = task,
            onDismiss = { fullTitleTask = null },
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
                        performBulkDelete()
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

internal enum class TaskSort(@param:StringRes val label: Int) {
    DEFAULT(R.string.task_sort_default),
    DATE(R.string.task_sort_date),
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
        TaskSort.DATE -> sortedBy { it.createTime }
        TaskSort.NAME -> sortedBy { it.title.lowercase() }
        TaskSort.SIZE -> sortedBy { it.size }
        TaskSort.PROGRESS -> sortedBy { it.progress ?: 0f }
    }.let { sorted -> if (ascending || sort == TaskSort.DEFAULT) sorted else sorted.reversed() }

internal enum class TaskFilter(@param:StringRes val label: Int) {
    ALL(R.string.filter_all),
    ACTIVE(R.string.filter_active),
    WAITING(R.string.filter_waiting),
    FINISHED(R.string.filter_finished),
    SEEDING(R.string.filter_seeding),
    PAUSED(R.string.filter_paused),
    EMULE(R.string.filter_emule),
}

private fun DsTask.matchesFilter(filter: TaskFilter): Boolean = when (filter) {
    TaskFilter.ALL -> true
    TaskFilter.ACTIVE -> canPause() || canResume()
    TaskFilter.WAITING -> status in WAITING_STATUSES
    TaskFilter.FINISHED -> status == "finished"
    TaskFilter.SEEDING -> status == "seeding"
    TaskFilter.PAUSED -> status == "paused"
    TaskFilter.EMULE -> type == "emule"
}

/** Hides eMule tasks unless the user asked for them or selected the eMule filter. */
internal fun List<DsTask>.withoutHiddenEmule(filter: TaskFilter, showEmule: Boolean): List<DsTask> =
    if (showEmule || filter == TaskFilter.EMULE) this else filter { it.type != "emule" }

@Composable
private fun CheckMark(checked: Boolean) {
    if (checked) Icon(AppIcons.Check, contentDescription = null)
}

@Composable
private fun FilterRow(
    tasks: List<DsTask>,
    current: TaskFilter,
    showEmule: Boolean,
    onFilter: (TaskFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TaskFilter.entries.forEach { option ->
            CountFilterChip(
                label = stringResource(option.label),
                count = tasks.withoutHiddenEmule(option, showEmule).count { it.matchesFilter(option) },
                selected = option == current,
                onClick = { onFilter(option) },
            )
        }
    }
}

@Composable
private fun TagFilterRow(
    tasks: List<DsTask>,
    tags: List<TitleTag>,
    selected: Set<String>,
    onToggle: (TitleTag) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            CountFilterChip(
                label = tag.text,
                count = tasks.count { tag.matches(it.title) },
                selected = tag.text in selected,
                onClick = { onToggle(tag) },
            )
        }
    }
}

@Composable
private fun SummaryCard(
    tasks: List<DsTask>,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
) {
    val download = tasks.sumOf { it.downloadSpeed }
    val upload = tasks.sumOf { it.uploadSpeed }
    val downloading = tasks.count { it.status == "downloading" }
    val seeding = tasks.count { it.status == "seeding" }
    val paused = tasks.count { it.status == "paused" }
    val canPause = tasks.any { it.canPause() }
    val canResume = tasks.any { it.canResume() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    ExpressiveCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        onClick = { expanded = !expanded },
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.tasks_live_transfers),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = stringResource(R.string.tasks_status_counts, downloading, seeding, paused),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Icon(
                    imageVector = if (expanded) AppIcons.KeyboardArrowUp else AppIcons.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_collapse else R.string.action_expand,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.tasks_download_rate),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = download.formatSpeed(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.tasks_upload_rate),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = upload.formatSpeed(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onPauseAll,
                            enabled = canPause,
                            shape = CircleShape,
                        ) { Text(stringResource(R.string.task_pause_all)) }
                        FilledTonalButton(
                            onClick = onResumeAll,
                            enabled = canResume,
                            shape = CircleShape,
                        ) { Text(stringResource(R.string.task_resume_all)) }
                    }
                }
            }
        }
    }
}

private fun isDownloadLink(text: String): Boolean =
    text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.any { line ->
        line.startsWith("magnet:", ignoreCase = true) ||
            line.startsWith("ed2k://", ignoreCase = true) ||
            line.startsWith("http://", ignoreCase = true) ||
            line.startsWith("https://", ignoreCase = true) ||
            line.substringBefore('?').endsWith(".torrent", ignoreCase = true)
    }

@Composable
private fun ClipboardLinkBanner(
    link: String,
    onOpenCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        onClick = onOpenCreate,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = AppIcons.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tasks_clipboard_banner_title),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
                Text(
                    text = link.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onOpenCreate) {
                Text(stringResource(R.string.tasks_clipboard_banner_add))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = stringResource(R.string.tasks_clipboard_banner_dismiss),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SwipeableTaskCard(
    task: DsTask,
    tags: List<TitleTag>,
    selecting: Boolean,
    selected: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewFullTitle: () -> Unit,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (task.canPause()) onPause()
                else if (task.canResume()) onResume()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                onDelete()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !selecting && (task.canPause() || task.canResume()),
        enableDismissFromEndToStart = !selecting,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment,
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        if (task.canPause()) {
                            androidx.compose.runtime.CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                PauseGlyph(modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Icon(
                                imageVector = AppIcons.PlayArrow,
                                contentDescription = stringResource(R.string.task_resume),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    SwipeToDismissBoxValue.EndToStart -> Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.task_delete),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        },
    ) {
        TaskCard(
            task = task,
            tags = tags,
            selecting = selecting,
            selected = selected,
            expanded = expanded,
            onToggleExpand = onToggleExpand,
            onViewFullTitle = onViewFullTitle,
            onClick = onClick,
            onToggleSelect = onToggleSelect,
            onPause = onPause,
            onResume = onResume,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = AppIcons.List,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.tasks_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Pause glyph drawn by hand: material-icons-core has no Pause icon and the screen
 * may only use that icon set.
 */
@Composable
private fun PauseGlyph(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        repeat(2) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(LocalContentColor.current, RoundedCornerShape(1.dp)),
            )
        }
    }
}

@Composable
private fun PauseIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
) {
    val description = stringResource(R.string.task_pause)
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides tint) {
            PauseGlyph(
                modifier = Modifier
                    .size(18.dp)
                    .semantics { contentDescription = description },
            )
        }
    }
}

@Composable
private fun statusColor(status: String): Color = with(MaterialTheme.colorScheme) {
    when (status) {
        "error", "captcha_needed" -> error
        "seeding" -> tertiary
        "downloading", "finishing", "extracting", "hash_checking" -> primary
        else -> onSurfaceVariant
    }
}

@Composable
private fun statusTonalColors(status: String): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
    when (status) {
        "error", "captcha_needed" -> errorContainer to onErrorContainer
        "seeding" -> tertiaryContainer to onTertiaryContainer
        "downloading", "finishing", "extracting", "hash_checking" -> primaryContainer to onPrimaryContainer
        else -> surfaceContainerHighest to onSurfaceVariant
    }
}

private fun statusIcon(status: String): ImageVector = when (status) {
    "downloading", "finishing", "extracting", "hash_checking" -> AppIcons.KeyboardArrowDown
    "seeding" -> AppIcons.KeyboardArrowUp
    "finished" -> AppIcons.Check
    "error", "captcha_needed" -> AppIcons.Warning
    else -> AppIcons.Refresh
}

@Composable
private fun TaskCard(
    task: DsTask,
    selecting: Boolean,
    selected: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewFullTitle: () -> Unit,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    tags: List<TitleTag> = emptyList(),
) {
    var menu by remember { mutableStateOf(false) }
    var isTruncated by remember(task.id, task.title) { mutableStateOf(false) }
    val stateColor = statusColor(task.status)
    val isFinished = task.status == "finished"
    val (badgeBg, badgeFg) = if (selected) {
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
    } else {
        statusTonalColors(task.status)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(badgeBg)
                        .clickable(onClick = onToggleSelect),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!selected && task.status == "paused") {
                        androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides badgeFg) {
                            PauseGlyph(modifier = Modifier.size(14.dp))
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) AppIcons.Check else statusIcon(task.status),
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { if (!expanded) isTruncated = it.hasVisualOverflow },
                    )
                    TagBadges(tags = tags.matching(task.title))
                    if (!isFinished) {
                        Text(
                            text = task.subtitleText(),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = stateColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!selecting) {
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(
                                imageVector = AppIcons.MoreVert,
                                contentDescription = stringResource(R.string.more_options),
                            )
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.task_view_full_title)) },
                                onClick = { menu = false; onViewFullTitle() },
                            )
                            if (task.canResume()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_resume)) },
                                    onClick = { menu = false; onResume() },
                                )
                            }
                            if (task.canPause()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.task_pause)) },
                                    onClick = { menu = false; onPause() },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.task_delete)) },
                                onClick = { menu = false; onDelete() },
                            )
                        }
                    }
                }
            }

            if (!isFinished && task.progress != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinearWavyProgressIndicator(
                        progress = { task.progress!! },
                        modifier = Modifier.weight(1f),
                        color = stateColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    if (!selecting) {
                        TaskActionIconButton(
                            task = task,
                            stateColor = stateColor,
                            onPause = onPause,
                            onResume = onResume,
                        )
                    }
                }
            }

            if (isFinished) {
                val finishedMeta = if (task.size > 0) {
                    "${statusText(task.status)} · ${task.size.formatBytes()}"
                } else {
                    statusText(task.status)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = finishedMeta,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isTruncated || expanded) {
                        TitleExpandToggle(expanded = expanded, onToggle = onToggleExpand)
                    }
                }
            } else {
                val sizeLine = task.sizeText()
                val etaOrPercent = task.trailingStatusText()
                val showInlineAction = task.progress == null && !selecting && (task.canPause() || task.canResume())
                if (sizeLine.isNotEmpty() || etaOrPercent.isNotEmpty() || isTruncated || expanded || showInlineAction) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = sizeLine,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (etaOrPercent.isNotEmpty()) {
                                Text(
                                    text = etaOrPercent,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = when (task.status) {
                                        "error", "captcha_needed" -> MaterialTheme.colorScheme.error
                                        "seeding" -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }
                            if (isTruncated || expanded) {
                                TitleExpandToggle(expanded = expanded, onToggle = onToggleExpand)
                            }
                            if (showInlineAction) {
                                TaskActionIconButton(
                                    task = task,
                                    stateColor = stateColor,
                                    onPause = onPause,
                                    onResume = onResume,
                                )
                            }
                        }
                    }
                }
            }

            task.createTime.takeIf { it > 0L }?.let { seconds ->
                Text(
                    text = stringResource(R.string.task_added_at, seconds.formatTaskTime()),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TaskActionIconButton(
    task: DsTask,
    stateColor: Color,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    if (task.canPause()) {
        PauseIconButton(
            onClick = onPause,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp),
        )
    } else if (task.canResume()) {
        IconButton(
            onClick = onResume,
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = AppIcons.PlayArrow,
                contentDescription = stringResource(R.string.task_resume),
                tint = stateColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TitleExpandToggle(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    if (expanded) {
        Icon(
            imageVector = AppIcons.KeyboardArrowUp,
            contentDescription = stringResource(R.string.task_view_full_title),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onToggle),
        )
    } else {
        Text(
            text = stringResource(R.string.task_view_full_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onToggle),
        )
    }
}

@Composable
private fun DsTask.subtitleText(): String {
    val label = statusText(status)
    val detail = additional?.detail?.error_detail?.takeIf { it.isNotBlank() }
    return when {
        status == "downloading" && downloadSpeed > 0 -> "$label · ${downloadSpeed.formatSpeed()}"
        status == "seeding" && uploadSpeed > 0 -> "$label · ${uploadSpeed.formatSpeed()}"
        (status == "error" || status == "captcha_needed") && detail != null -> {
            val message = taskErrorRes(detail)?.let { stringResource(it) } ?: detail
            "$label · $message"
        }
        status == "paused" && progress != null -> "$label · ${(progress!! * 100).toInt()}%"
        else -> label
    }
}

private fun DsTask.sizeText(): String = when {
    size <= 0 -> ""
    status == "finished" -> size.formatBytes()
    else -> "${downloaded.formatBytes()} / ${size.formatBytes()}"
}

@Composable
private fun DsTask.trailingStatusText(): String = when {
    status == "finished" -> statusText(status)
    status == "downloading" && downloadSpeed > 0 && size > downloaded -> {
        val remaining = (size - downloaded) / downloadSpeed
        "ETA ${formatTaskEta(remaining)}"
    }
    progress != null -> "${(progress!! * 100).toInt()}%"
    else -> ""
}

private fun formatTaskEta(seconds: Long): String = when {
    seconds < 60 -> "<1m"
    seconds < 3600 -> "${seconds / 60}m"
    seconds < 86_400 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    else -> "${seconds / 86_400}d"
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
private fun FullTitleTaskDialog(
    task: DsTask,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_view_full_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = statusText(task.status),
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor(task.status),
                )
                task.destination?.takeIf { it.isNotBlank() }?.let { dest ->
                    Text(
                        text = "${stringResource(R.string.task_info_destination)}: $dest",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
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

@Composable
private fun PreviewTaskCard(
    task: DsTask,
    selecting: Boolean = false,
    selected: Boolean = false,
    expanded: Boolean = false,
) {
    TaskCard(task, selecting, selected, expanded, {}, {}, {}, {}, {}, {}, {})
}

@PreviewLightDark
@Composable
private fun TaskCardDownloadingPreview() {
    PreviewSurface { PreviewTaskCard(previewTask()) }
}

@PreviewLightDark
@Composable
private fun TaskCardSeedingPreview() {
    PreviewSurface {
        PreviewTaskCard(
            previewTask(status = "seeding", downloaded = 5_800_000_000, downloadSpeed = 0, uploaded = 900_000_000),
        )
    }
}

@PreviewLightDark
@Composable
private fun TaskCardPausedPreview() {
    PreviewSurface {
        PreviewTaskCard(previewTask(status = "paused", downloadSpeed = 0))
    }
}

@PreviewLightDark
@Composable
private fun TaskCardErrorPreview() {
    PreviewSurface {
        PreviewTaskCard(previewTask(status = "error", downloaded = 1_200_000, downloadSpeed = 0))
    }
}

@PreviewLightDark
@Composable
private fun TaskCardSelectedPreview() {
    PreviewSurface {
        PreviewTaskCard(previewTask(title = "Debian 13 netinst with a much longer release name"), selecting = true, selected = true)
    }
}

@PreviewLightDark
@Composable
private fun SummaryCardPreview() {
    PreviewSurface {
        SummaryCard(
            tasks = listOf(
                previewTask(),
                previewTask(id = "dbid_2", title = "Debian 13 netinst", status = "seeding", downloaded = 700_000_000),
                previewTask(id = "dbid_3", title = "Fedora 42", status = "paused", downloadSpeed = 0),
            ),
            onPauseAll = {},
            onResumeAll = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun EmptyStatePreview() {
    PreviewSurface { EmptyState(Modifier.padding(16.dp)) }
}

@PreviewLightDark
@Composable
private fun DeleteTaskDialogPreview() {
    PreviewSurface {
        DeleteTaskDialog(task = previewTask(), onDismiss = {}, onConfirm = {})
    }
}

@PreviewLightDark
@Composable
private fun FullTitleTaskDialogPreview() {
    PreviewSurface {
        FullTitleTaskDialog(
            task = previewTask(
                title = "Debian 13 netinst with an unusually long release name that wraps in the dialog",
            ),
            onDismiss = {},
        )
    }
}
