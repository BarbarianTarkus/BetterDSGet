package dev.betterdsget.ui.tasks

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.api.DsTask
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

data class TasksUiState(
    val tasks: List<DsTask> = emptyList(),
    val loading: Boolean = true,
    @StringRes val error: Int? = null,
    val signedOut: Boolean = false,
) {
    fun task(id: String): DsTask? = tasks.firstOrNull { it.id == id }
}

class TasksViewModel(private val repository: DsmRepository) : ViewModel() {

    private val _state = MutableStateFlow(TasksUiState())
    val state: StateFlow<TasksUiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var activeScreens = 0

    /** Screens call this so the list only polls while someone is looking at it. */
    fun setActive(active: Boolean) {
        activeScreens = (activeScreens + if (active) 1 else -1).coerceAtLeast(0)
        if (activeScreens > 0) startPolling() else pollJob?.cancel()
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val tasks = repository.tasks()
                _state.update { it.copy(tasks = tasks, loading = false, error = null, signedOut = false) }
            } catch (e: NotSignedInException) {
                _state.update { it.copy(loading = false, signedOut = true) }
            } catch (e: DsmException) {
                if (e.code == DsmException.SESSION_EXPIRED) {
                    _state.update { it.copy(loading = false, signedOut = true) }
                } else {
                    _state.update { it.copy(loading = false, error = e.toError()) }
                }
            } catch (e: IOException) {
                _state.update { it.copy(loading = false, error = R.string.login_error_network) }
            }
        }
    }

    fun pause(task: DsTask) = act("pause", task.id)

    fun resume(task: DsTask) = act("resume", task.id)

    fun delete(task: DsTask) = act("delete", task.id)

    private fun act(method: String, id: String) {
        viewModelScope.launch {
            runCatching { repository.taskAction(method, listOf(id)) }
            refresh()
        }
    }

    private fun Exception.toError(): Int = when (this) {
        is java.net.UnknownHostException -> R.string.login_error_network
        else -> R.string.login_error_server
    }

    private companion object {
        const val POLL_INTERVAL_MS = 2_000L
    }
}
