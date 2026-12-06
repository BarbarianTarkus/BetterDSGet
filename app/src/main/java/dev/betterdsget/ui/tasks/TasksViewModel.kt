package dev.betterdsget.ui.tasks

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.AppPreferences
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.data.PreferencesStore
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.api.BtFile
import dev.betterdsget.dsm.api.DsTask
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

data class TasksUiState(
    val tasks: List<DsTask> = emptyList(),
    val loading: Boolean = true,
    @StringRes val error: Int? = null,
    val signedOut: Boolean = false,
    val slowMode: Boolean = false,
) {
    fun task(id: String): DsTask? = tasks.firstOrNull { it.id == id }
}

class TasksViewModel(
    private val repository: DsmRepository,
    private val preferences: PreferencesStore? = null,
) : ViewModel() {

    suspend fun folders(path: String) = repository.listFolders(path)

    val preferencesState: StateFlow<AppPreferences> = preferences?.preferences
        ?.stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())
        ?: MutableStateFlow(AppPreferences())

    private val _state = MutableStateFlow(TasksUiState())
    val state: StateFlow<TasksUiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var activeScreens = 0
    private var configSynced = false

    /** Screens call this so the list only polls while someone is looking at it. */
    fun setActive(active: Boolean) {
        activeScreens = (activeScreens + if (active) 1 else -1).coerceAtLeast(0)
        if (activeScreens > 0) startPolling() else pollJob?.cancel()
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            preferencesState
                .map { it.pollInterval }
                .distinctUntilChanged()
                .collectLatest { interval ->
                    val millis = interval.millis
                    if (millis != null) {
                        while (isActive) {
                            refresh()
                            delay(millis)
                        }
                    } else if (state.value.tasks.isEmpty()) {
                        refresh()
                    }
                }
        }
    }

    fun setTaskFilter(filterName: String) {
        viewModelScope.launch {
            preferences?.setTaskFilter(filterName)
        }
    }

    fun setShowEmuleTasks(show: Boolean) {
        viewModelScope.launch {
            preferences?.setShowEmuleTasks(show)
        }
    }

    fun setTaskSort(sortName: String, ascending: Boolean) {
        viewModelScope.launch {
            preferences?.setTaskSort(sortName, ascending)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val tasks = repository.tasks()
                val syncedSlowMode = if (!configSynced) {
                    configSynced = true
                    runCatching { repository.config() }.getOrNull()?.let { cfg ->
                        cfg.bt_max_download in 1..SLOW_MODE_LIMIT_KBPS
                    }
                } else {
                    null
                }
                _state.update {
                    it.copy(
                        tasks = tasks,
                        loading = false,
                        error = null,
                        signedOut = false,
                        slowMode = syncedSlowMode ?: it.slowMode,
                    )
                }
            } catch (e: NotSignedInException) {
                android.util.Log.w(TAG, "tasks: not signed in", e)
                _state.update { it.copy(loading = false, signedOut = true) }
            } catch (e: DsmException) {
                android.util.Log.w(TAG, "tasks: dsm error ${e.code}", e)
                if (e.code == DsmException.SESSION_EXPIRED) {
                    _state.update { it.copy(loading = false, signedOut = true) }
                } else {
                    _state.update { it.copy(loading = false, error = e.toError()) }
                }
            } catch (e: IOException) {
                android.util.Log.w(TAG, "tasks: io error", e)
                _state.update { it.copy(loading = false, error = R.string.login_error_network) }
            }
        }
    }

    fun pause(task: DsTask) = act("pause", task.id)

    fun resume(task: DsTask) = act("resume", task.id)

    fun delete(task: DsTask) = act("delete", task.id)

    fun changeDestination(id: String, destination: String) {
        viewModelScope.launch {
            runCatching { repository.editDestination(id, destination) }
            refresh()
        }
    }

    fun setPriority(id: String, priority: String) {
        viewModelScope.launch {
            runCatching { repository.setTaskPriority(id, priority) }
            refresh()
        }
    }

    /** Ends the download now, keeping the files already fetched (delete with force_complete). */
    fun finishNow(task: DsTask) {
        viewModelScope.launch {
            runCatching { repository.taskAction("delete", listOf(task.id), forceComplete = true) }
            refresh()
        }
    }

    /** Removes every task that has finished, as the NAS "clear completed" action does. */
    fun clearCompleted() {
        val ids = state.value.tasks.filter { it.status == "finished" }.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.taskAction("delete", ids) }
            refresh()
        }
    }

    /** Applies [method] to every id in one request; the NAS accepts a comma separated list. */
    fun actOnAll(method: String, ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.taskAction(method, ids) }
            refresh()
        }
    }

    private fun act(method: String, id: String) {
        viewModelScope.launch {
            runCatching { repository.taskAction(method, listOf(id)) }
            refresh()
        }
    }

    /** Loads one task with its files; [onLoaded] gets null when the call fails. */
    fun loadDetail(id: String, onLoaded: (DsTask?) -> Unit) {
        viewModelScope.launch {
            onLoaded(runCatching { repository.taskDetail(id) }.getOrNull())
        }
    }

    /** Adds one .torrent/.nzb; [onResult] gets the failure, or null and the new task id. */
    fun createFile(
        name: String,
        bytes: ByteArray,
        destination: String?,
        onResult: (Throwable?, String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                repository.createFileTask(name, bytes, destination)
            }
            if (result.isSuccess) refresh()
            onResult(result.exceptionOrNull(), result.getOrNull())
        }
    }

    /** Files of a freshly added torrent, empty when the NAS cannot list them. */
    suspend fun torrentFiles(taskId: String): List<BtFile> =
        runCatching { repository.listBtFiles(taskId) }.getOrDefault(emptyList())

    /** Drops the files the user unchecked from the download. */
    fun dropTorrentFiles(taskId: String, indices: List<Int>) {
        if (indices.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.setBtFilesWanted(taskId, indices, wanted = false) }
            refresh()
        }
    }

    /** Changes one file's download priority inside a torrent task. */
    fun setFilePriority(taskId: String, index: Int, priority: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.setBtFilesPriority(taskId, listOf(index), priority) }
            refresh()
            onDone()
        }
    }

    /** Asks the NAS to fetch a file of a finished task again, into the task's folder. */
    fun downloadFile(taskId: String, index: Int, destination: String?) {
        viewModelScope.launch {
            runCatching { repository.downloadTaskFiles(taskId, listOf(index), destination) }
            refresh()
        }
    }

    suspend fun captchaImage(taskId: String): ByteArray? =
        runCatching { repository.captchaImage(taskId) }.getOrNull()

    fun submitCaptcha(taskId: String, code: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.submitCaptcha(taskId, code) }
            refresh()
            onDone()
        }
    }

    /** Adds the URLs; [onResult] gets the failure, or null on success. */
    fun create(
        urls: List<String>,
        destination: String?,
        username: String? = null,
        password: String? = null,
        onResult: (Throwable?) -> Unit,
    ) {
        viewModelScope.launch {
            val failure = runCatching {
                repository.createTasks(urls, destination, username, password)
            }.exceptionOrNull()
            if (failure == null) refresh()
            onResult(failure)
        }
    }

    /** Toggles a 1024 KB/s download speed cap on the NAS; fails gracefully if rejected. */
    fun toggleSlowMode() {
        val enabling = !_state.value.slowMode
        val limit = if (enabling) SLOW_MODE_LIMIT_KBPS else 0
        viewModelScope.launch {
            val result = runCatching {
                SLOW_MODE_KEYS.forEach { key ->
                    repository.setServerConfig(key, limit.toString())
                }
            }
            if (result.isSuccess) {
                _state.update { it.copy(slowMode = enabling) }
            } else {
                android.util.Log.w(TAG, "toggleSlowMode failed", result.exceptionOrNull())
            }
        }
    }

    private fun Exception.toError(): Int = when (this) {
        is java.net.UnknownHostException -> R.string.login_error_network
        else -> R.string.login_error_server
    }

    private companion object {
        const val TAG = "BetterDSGet"
        const val SLOW_MODE_LIMIT_KBPS = 1024
        val SLOW_MODE_KEYS = listOf(
            "bt_max_download",
            "http_max_download",
            "ftp_max_download",
            "nzb_max_download",
        )
    }
}
