package dev.betterdsget.ui.tasks

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.R
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.api.TaskFile
import dev.betterdsget.dsm.api.TaskPeer
import dev.betterdsget.dsm.api.TaskTracker
import dev.betterdsget.ui.components.ScreenHeader
import dev.betterdsget.ui.formatBytes
import dev.betterdsget.ui.formatSpeed
import dev.betterdsget.ui.formatTaskTime
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.previews.PreviewLightDark
import dev.betterdsget.ui.previews.PreviewSurface
import dev.betterdsget.ui.previews.previewFile
import dev.betterdsget.ui.previews.previewPeer
import dev.betterdsget.ui.previews.previewTask
import dev.betterdsget.ui.previews.previewTracker
import dev.betterdsget.ui.taskErrorRes
import dev.betterdsget.ui.theme.LocalExtendedColors
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    viewModel: TasksViewModel,
    taskId: String,
    onOpenLink: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs by viewModel.preferencesState.collectAsStateWithLifecycle()
    val task = state.tasks.firstOrNull { it.id == taskId }
    val errorText = state.error?.let { res ->
        state.errorCode?.let { stringResource(res, it) } ?: stringResource(res)
    }
    var pendingDelete by remember { mutableStateOf(false) }
    var pendingDestination by remember { mutableStateOf(false) }
    var pendingCaptcha by remember { mutableStateOf(false) }
    var pendingPriority by remember { mutableStateOf(false) }
    var pendingFileDownload by remember { mutableStateOf<List<Int>?>(null) }
    var selectingFiles by rememberSaveable(taskId) { mutableStateOf(false) }
    var selectedFiles by remember(taskId) { mutableStateOf(setOf<Int>()) }
    var detail by remember(taskId) { mutableStateOf<DsTask?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var tab by rememberSaveable(taskId) { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(errorText) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            viewModel.clearError()
        }
    }
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val copyToClipboard: (String) -> Unit = { text ->
        clipboardManager.setText(AnnotatedString(text))
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("Copied")
        }
    }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val requestDelete: (DsTask) -> Unit = { target ->
        if (prefs.confirmBeforeDelete) {
            pendingDelete = true
        } else {
            viewModel.delete(target)
            backDispatcher?.onBackPressed()
        }
    }

    LaunchedEffect(taskId, task?.status) {
        if (task == null) viewModel.refresh()
        viewModel.loadDetail(taskId) { detail = it }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.task_detail_title),
                onBack = { backDispatcher?.onBackPressed() },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.refresh()
                            viewModel.loadDetail(taskId) { detail = it }
                        },
                    ) {
                        Icon(AppIcons.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                    IconButton(onClick = { task?.let(requestDelete) }, enabled = task != null) {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = stringResource(R.string.task_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(AppIcons.MoreVert, contentDescription = stringResource(R.string.more_options))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (task != null && (task.canPause() || task.canResume())) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.task_finish_now)) },
                                onClick = { menuOpen = false; viewModel.finishNow(task) },
                            )
                        }
                        if (task != null && task.status == "captcha_needed") {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.captcha_title)) },
                                onClick = { menuOpen = false; pendingCaptcha = true },
                            )
                        }
                        val source = task?.additional?.detail?.uri.orEmpty()
                        if (source.startsWith("http://") || source.startsWith("https://")) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.task_open_link)) },
                                onClick = { menuOpen = false; onOpenLink(source) },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.task_change_destination)) },
                            enabled = task != null,
                            onClick = { menuOpen = false; pendingDestination = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.task_delete)) },
                            leadingIcon = { Icon(AppIcons.Delete, contentDescription = null) },
                            enabled = task != null,
                            onClick = { menuOpen = false; task?.let(requestDelete) },
                        )
                    }
                },
            )
        },
    ) { innerPadding ->        if (task == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                TaskDetailPlaceholder()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroHeader(task)
            ProgressBlock(task)
            TelemetryStrip(task)

            ActionRow(
                task = task,
                onResume = { viewModel.resume(task) },
                onPause = { viewModel.pause(task) },
                onFinishNow = { viewModel.finishNow(task) },
                onPriority = { pendingPriority = true },
                onCaptcha = { pendingCaptcha = true },
                onDelete = { requestDelete(task) },
            )

            task.destination?.let {
                DestinationRow(path = it, onClick = { pendingDestination = true })
            }

            val torrent = task.additional?.detail
            val files = detail?.additional?.file.orEmpty()
            val trackers = task.additional?.tracker.orEmpty()
            val peers = task.additional?.peer.orEmpty()

            SecondaryTabRow(
                selectedTabIndex = tab,
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color.Transparent,
                divider = {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                },
            ) {
                listOf(
                    0 to R.string.task_tab_files,
                    1 to R.string.task_tab_trackers,
                    2 to R.string.task_tab_peers,
                    3 to R.string.task_tab_info,
                ).forEach { (index, label) ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = {
                            Text(
                                text = stringResource(label),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            when (tab) {
                0 -> Column {
                    if (files.isEmpty()) {
                        EmptyTabLine()
                    } else {
                        val visibleFiles = files.take(MAX_FILES)
                        val canSelect = task.status == "finished"
                        if (canSelect) {
                            val allSelected = selectedFiles.size == visibleFiles.size &&
                                visibleFiles.all { it.index in selectedFiles }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!selectingFiles) {
                                    TextButton(onClick = {
                                        selectingFiles = true
                                        selectedFiles = emptySet()
                                    }) { Text(stringResource(R.string.task_select_files)) }
                                } else {
                                    TextButton(onClick = {
                                        selectedFiles = if (allSelected) {
                                            emptySet()
                                        } else {
                                            visibleFiles.map { it.index }.toSet()
                                        }
                                    }) {
                                        Text(
                                            stringResource(
                                                if (allSelected) R.string.task_clear_selection else R.string.task_select_all,
                                            ),
                                        )
                                    }
                                    TextButton(onClick = {
                                        selectingFiles = false
                                        selectedFiles = emptySet()
                                    }) { Text(stringResource(R.string.cancel)) }
                                    TextButton(
                                        enabled = selectedFiles.isNotEmpty(),
                                        onClick = { pendingFileDownload = selectedFiles.sorted() },
                                    ) {
                                        Text(stringResource(R.string.task_download_count, selectedFiles.size))
                                    }
                                }
                            }
                        }
                        visibleFiles.forEachIndexed { idx, file ->
                            FileRow(
                                file = file,
                                onDownload = if (task.status == "finished" && !selectingFiles) {
                                    { viewModel.downloadFile(task.id, file.index, task.destination) }
                                } else {
                                    null
                                },
                                onSelectPriority = if (selectingFiles) {
                                    null
                                } else {
                                    { priority ->
                                        viewModel.setFilePriority(task.id, file.index, priority) {
                                            viewModel.loadDetail(taskId) { detail = it }
                                        }
                                    }
                                },
                                selected = if (selectingFiles) file.index in selectedFiles else null,
                                onToggleSelected = if (selectingFiles) {
                                    {
                                        selectedFiles = if (file.index in selectedFiles) {
                                            selectedFiles - file.index
                                        } else {
                                            selectedFiles + file.index
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                            if (idx < visibleFiles.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }

                1 -> Column {
                    if (trackers.isEmpty()) {
                        EmptyTabLine()
                    } else {
                        trackers.forEachIndexed { idx, tracker ->
                            val trackerUrl = tracker.url.orEmpty()
                            TrackerRow(
                                tracker = tracker,
                                onCopy = trackerUrl.takeIf { it.isNotBlank() }?.let { url ->
                                    { copyToClipboard(url) }
                                },
                            )
                            if (idx < trackers.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }

                2 -> Column {
                    if (peers.isEmpty()) {
                        EmptyTabLine()
                    } else {
                        val visiblePeers = peers.take(MAX_PEERS)
                        visiblePeers.forEachIndexed { idx, peer ->
                            PeerRow(peer)
                            if (idx < visiblePeers.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }

                3 -> Column {
                    val sourceUri = torrent?.uri?.takeIf { it.isNotBlank() }
                    val infoItems = buildList {
                        add(stringResource(R.string.task_info_size) to task.size.formatBytes())
                        add(stringResource(R.string.task_info_downloaded) to task.downloaded.formatBytes())
                        add(stringResource(R.string.task_info_uploaded) to task.uploaded.formatBytes())
                        if (task.createTime > 0L) {
                            add(stringResource(R.string.task_info_added) to task.createTime.formatTaskTime())
                        }
                        add(stringResource(R.string.task_info_down_speed) to task.downloadSpeed.formatSpeed())
                        add(stringResource(R.string.task_info_up_speed) to task.uploadSpeed.formatSpeed())
                        task.destination?.let {
                            add(stringResource(R.string.task_info_destination) to it)
                        }
                        if (torrent != null && (torrent.total_peers > 0 || torrent.connected_seeders > 0)) {
                            add(stringResource(R.string.task_info_seeders) to torrent.connected_seeders.toString())
                            add(stringResource(R.string.task_info_leechers) to torrent.connected_leechers.toString())
                            add(stringResource(R.string.task_info_peers) to torrent.total_peers.toString())
                        }
                        add(stringResource(R.string.task_priority) to priorityLabel(task.priority()))
                    }
                    infoItems.forEachIndexed { idx, (label, value) ->
                        InfoRow(label, value)
                        if (idx < infoItems.lastIndex || sourceUri != null) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )
                        }
                    }
                    if (sourceUri != null) {
                        InfoRow(
                            label = "Link",
                            value = sourceUri,
                            onCopy = { copyToClipboard(sourceUri) },
                        )
                    }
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

    if (pendingCaptcha && task != null) {
        CaptchaDialog(
            taskId = task.id,
            load = { viewModel.captchaImage(it) },
            onDismiss = { pendingCaptcha = false },
            onSubmit = { code ->
                viewModel.submitCaptcha(task.id, code) { pendingCaptcha = false }
            },
        )
    }

    if (pendingDestination && task != null) {
        FolderPickerDialog(
            startPath = task.destination.orEmpty(),
            load = viewModel::folders,
            create = { path, name -> viewModel.createFolder(path, name) },
            onDismiss = { pendingDestination = false },
            onPick = { path ->
                viewModel.changeDestination(task.id, path)
                pendingDestination = false
            },
        )
    }

    if (pendingFileDownload != null && task != null) {
        val indices = pendingFileDownload.orEmpty()
        FolderPickerDialog(
            startPath = task.destination.orEmpty().ifBlank { "/" },
            load = viewModel::folders,
            create = { path, name -> viewModel.createFolder(path, name) },
            onDismiss = { pendingFileDownload = null },
            onPick = { path ->
                viewModel.downloadFiles(task.id, indices, path)
                pendingFileDownload = null
                selectingFiles = false
                selectedFiles = emptySet()
            },
        )
    }
}

@Composable
private fun HeroHeader(task: DsTask) {
    val (container, content) = statusColors(task.status)
    val torrent = task.additional?.detail
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = task.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = container,
                contentColor = content,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(content, CircleShape),
                    )
                    Text(
                        text = statusText(task.status),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
            if (torrent != null && (torrent.connected_seeders > 0 || torrent.connected_leechers > 0)) {
                Text(
                    text = "${stringResource(R.string.task_info_seeders)} ${torrent.connected_seeders} · " +
                        "${stringResource(R.string.task_info_leechers)} ${torrent.connected_leechers}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (task.downloaded > 0) {
                Text(
                    text = "Ratio %.2f".format(task.uploaded.toDouble() / task.downloaded),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val detail = task.additional?.detail?.error_detail?.takeIf { it.isNotBlank() }
        if ((task.status == "error" || task.status == "captcha_needed") && detail != null) {
            Text(
                text = taskErrorRes(detail)?.let { stringResource(it) } ?: detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ProgressBlock(task: DsTask) {
    val progress = task.progress
    val downloaded = task.downloaded
    val speed = task.downloadSpeed
    val remaining = (task.size - downloaded).coerceAtLeast(0)
    val etaText = if (progress != null && progress < 1f && speed > 0 && remaining > 0) {
        val etaSeconds = remaining / speed
        val duration = formatEta(etaSeconds)
        val clockTime = DateFormat.getTimeInstance(DateFormat.SHORT)
            .format(Date(System.currentTimeMillis() + etaSeconds * 1000L))
        "ETA $duration · ~$clockTime"
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = progress?.let { "%.1f%%".format(it * 100f) } ?: "—",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "${downloaded.formatBytes()} / ${task.size.formatBytes()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                if (etaText != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = etaText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (progress != null) {
                LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

@Composable
private fun TelemetryStrip(task: DsTask) {
    val ratio = if (task.downloaded > 0) {
        "%.2f".format(task.uploaded.toDouble() / task.downloaded)
    } else {
        "—"
    }
    val peersCount = task.additional?.detail?.total_peers?.takeIf { it > 0 }
        ?: task.additional?.peer?.size
        ?: 0
    val peersText = if (peersCount > 0) peersCount.toString() else "—"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelemetryCell(
                label = "DOWNLOAD",
                value = task.downloadSpeed.formatSpeed(),
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            TelemetryCell(
                label = "UPLOAD",
                value = task.uploadSpeed.formatSpeed(),
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            TelemetryCell(
                label = "RATIO",
                value = ratio,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            TelemetryCell(
                label = stringResource(R.string.task_info_peers).uppercase(),
                value = peersText,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionRow(
    task: DsTask,
    onResume: () -> Unit,
    onPause: () -> Unit,
    onFinishNow: () -> Unit,
    onPriority: () -> Unit,
    onCaptcha: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            task.canResume() -> FilledTonalButton(
                onClick = onResume,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = AppIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.task_resume), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            task.canPause() -> FilledTonalButton(
                onClick = onPause,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(stringResource(R.string.task_pause), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (task.status == "captcha_needed") {
            OutlinedButton(
                onClick = onCaptcha,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(stringResource(R.string.captcha_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else if (!task.canPause() && !task.canResume()) {
            OutlinedButton(
                onClick = onPriority,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.task_priority)} · ${priorityLabel(task.priority())}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            OutlinedButton(
                onClick = onPriority,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.task_priority)} · ${priorityLabel(task.priority())}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (task.canPause() || task.canResume()) {
                OutlinedButton(
                    onClick = onFinishNow,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(stringResource(R.string.task_finish_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        FilledTonalIconButton(
            onClick = onDelete,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Icon(
                imageVector = AppIcons.Delete,
                contentDescription = stringResource(R.string.task_delete),
            )
        }
    }
}

@Composable
private fun DestinationRow(path: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.task_info_destination).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = path,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = AppIcons.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyTabLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "—",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TrackerRow(tracker: TaskTracker, onCopy: (() -> Unit)? = null) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = {
            Text(
                text = tracker.url.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = "${tracker.status.orEmpty()} · " +
                    stringResource(R.string.task_tracker_seeds, tracker.seeds) + " · " +
                    stringResource(R.string.task_tracker_peers, tracker.peers),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = if (onCopy != null) {
            {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = CopyIcon,
                        contentDescription = "Copy",
                    )
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun PeerRow(peer: TaskPeer) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = {
            Text(
                text = "${peer.address.orEmpty()} · ${(peer.progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = "\u2193 ${peer.speed_download.formatSpeed()} · " +
                    "\u2191 ${peer.speed_upload.formatSpeed()}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        },
    )
}

@Composable
private fun FileRow(
    file: TaskFile,
    onDownload: (() -> Unit)?,
    onSelectPriority: ((String) -> Unit)?,
    selected: Boolean? = null,
    onToggleSelected: (() -> Unit)? = null,
) {
    val completed = file.size > 0 && file.size_downloaded >= file.size
    val fileProgress = if (file.size > 0) {
        (file.size_downloaded.toFloat() / file.size).coerceIn(0f, 1f)
    } else {
        null
    }

    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (onToggleSelected != null) {
            Modifier.clickable { onToggleSelected() }
        } else {
            Modifier
        },
        leadingContent = {
            if (onToggleSelected != null) {
                Checkbox(
                    checked = selected == true,
                    onCheckedChange = { onToggleSelected() },
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (completed) AppIcons.Check else AppIcons.List,
                            contentDescription = null,
                            tint = if (completed) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
        headlineContent = {
            Text(
                text = file.filename.substringAfterLast('/'),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val pct = fileProgress?.let { " · ${(it * 100).toInt()}%" }.orEmpty()
                val subtitle = if (completed) {
                    file.size.formatBytes()
                } else {
                    "${file.size_downloaded.formatBytes()} / ${file.size.formatBytes()}$pct"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (!completed && fileProgress != null) {
                    LinearWavyProgressIndicator(
                        progress = { fileProgress },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onSelectPriority != null) {
                    var priorityMenuOpen by remember { mutableStateOf(false) }
                    val priority = file.priority.orEmpty().ifBlank { "normal" }
                    val isHigh = priority == "high"
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (isHigh) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.clickable { priorityMenuOpen = true },
                        ) {
                            Text(
                                text = filePriorityLabel(priority),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isHigh) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = priorityMenuOpen,
                            onDismissRequest = { priorityMenuOpen = false },
                        ) {
                            FILE_PRIORITIES.forEach { (value, labelRes) ->
                                val selected = priority == value || (value == "none" && priority == "skip")
                                DropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    trailingIcon = if (selected) {
                                        { Icon(AppIcons.Check, contentDescription = null) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        priorityMenuOpen = false
                                        onSelectPriority(value)
                                    },
                                )
                            }
                        }
                    }
                }
                if (onDownload != null) {
                    TextButton(onClick = onDownload) {
                        Text(stringResource(R.string.task_download_file))
                    }
                }
            }
        },
    )
}

private const val MAX_FILES = 200
private const val MAX_PEERS = 20

@Composable
private fun InfoRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null,
) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        overlineContent = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        headlineContent = {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                maxLines = if (onCopy != null) 3 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = if (onCopy != null) {
            {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = CopyIcon,
                        contentDescription = "Copy",
                    )
                }
            }
        } else {
            null
        },
    )
}

/** Container/label pair for the status chip, using scheme roles only. */
@Composable
private fun statusColors(status: String): Pair<Color, Color> = when (status) {
    "error", "captcha_needed" ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer

    "paused", "waiting", "filehosting_waiting" ->
        MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant

    "finished", "seeding" ->
        LocalExtendedColors.current.successContainer to LocalExtendedColors.current.onSuccessContainer

    "hash_checking", "extracting", "finishing" ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer

    else ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
}

private val FILE_PRIORITIES = listOf(
    "high" to R.string.priority_high,
    "normal" to R.string.priority_normal,
    "low" to R.string.priority_low,
    "none" to R.string.priority_skip,
)

@Composable
private fun filePriorityLabel(priority: String): String =
    if (priority == "none" || priority == "skip") {
        stringResource(R.string.priority_skip)
    } else {
        priorityLabel(priority)
    }

private val CopyIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ContentCopy",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(16f, 1f)
            horizontalLineTo(4f)
            curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
            verticalLineTo(17f)
            horizontalLineTo(4f)
            verticalLineTo(3f)
            horizontalLineTo(16f)
            verticalLineTo(1f)
            close()
            moveTo(19f, 5f)
            horizontalLineTo(8f)
            curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
            verticalLineTo(21f)
            curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
            horizontalLineTo(19f)
            curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
            verticalLineTo(7f)
            curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
            close()
            moveTo(19f, 21f)
            horizontalLineTo(8f)
            verticalLineTo(7f)
            horizontalLineTo(19f)
            verticalLineTo(21f)
            close()
        }
    }.build()
}

private fun formatEta(seconds: Long): String = when {
    seconds < 60 -> "<1 min"
    seconds < 3600 -> "${seconds / 60} min"
    seconds < 86_400 -> "${seconds / 3600} h ${(seconds % 3600) / 60} min"
    else -> "${seconds / 86_400} d"
}

@PreviewLightDark
@Composable
private fun HeroHeaderPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp)) { HeroHeader(previewTask()) }
    }
}

@PreviewLightDark
@Composable
private fun ProgressBlockPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp)) { ProgressBlock(previewTask()) }
    }
}

@PreviewLightDark
@Composable
private fun TelemetryStripPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp)) { TelemetryStrip(previewTask()) }
    }
}

@PreviewLightDark
@Composable
private fun TrackerRowPreview() {
    PreviewSurface { TrackerRow(previewTracker()) }
}

@PreviewLightDark
@Composable
private fun PeerRowPreview() {
    PreviewSurface { PeerRow(previewPeer()) }
}

@PreviewLightDark
@Composable
private fun FileRowPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp)) {
            FileRow(file = previewFile(), onDownload = null, onSelectPriority = null)
        }
    }
}

@PreviewLightDark
@Composable
private fun InfoRowPreview() {
    PreviewSurface { InfoRow(label = "Destination", value = "/volume1/downloads") }
}

