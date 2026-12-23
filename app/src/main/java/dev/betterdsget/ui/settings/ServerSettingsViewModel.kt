package dev.betterdsget.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.dsm.api.DsConfig
import dev.betterdsget.dsm.api.DsInfo
import dev.betterdsget.dsm.api.DsSchedule
import dev.betterdsget.ui.toErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServerSettingsUiState(
    val loading: Boolean = true,
    val info: DsInfo? = null,
    val config: DsConfig? = null,
    val schedule: DsSchedule? = null,
    val saving: Boolean = false,
    @StringRes val error: Int? = null,
    val errorCode: Int? = null,
    val saved: Boolean = false,
    val isManager: Boolean = true,
)

class ServerSettingsViewModel(private val repository: DsmRepository) : ViewModel() {

    private val _state = MutableStateFlow(ServerSettingsUiState())
    val state: StateFlow<ServerSettingsUiState> = _state.asStateFlow()

    init {
        load()
    }

    /** Folders for the destination picker. */
    suspend fun folders(path: String) = repository.listFolders(path)

    suspend fun createFolder(path: String, name: String) = repository.createFolder(path, name)

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching {
                Triple(repository.info(), repository.config(), repository.schedule())
            }.onSuccess { (info, config, schedule) ->
                _state.update {
                    it.copy(
                        loading = false,
                        info = info,
                        config = config,
                        schedule = schedule,
                        isManager = info?.is_manager ?: true,
                    )
                }
            }.onFailure {
                val message = it.toErrorMessage()
                _state.update { it.copy(loading = false, error = message.res, errorCode = message.code) }
            }
        }
    }

    /** Writes the Download Station settings; DSM takes one key per call. */    fun save(config: DsConfig, schedule: DsSchedule) {
        val manager = _state.value.isManager
        _state.update { it.copy(saving = true, saved = false, error = null) }
        viewModelScope.launch {
            runCatching {
                if (manager) {
                    val keys = listOf(
                        "bt_max_download" to config.bt_max_download,
                        "bt_max_upload" to config.bt_max_upload,
                        "ftp_max_download" to config.ftp_max_download,
                        "http_max_download" to config.http_max_download,
                        "nzb_max_download" to config.nzb_max_download,
                        "emule_max_download" to config.emule_max_download,
                        "emule_max_upload" to config.emule_max_upload,
                    )
                    keys.forEach { (key, value) -> repository.setServerConfig(key, value.toString()) }
                }
                repository.setServerConfig("default_destination", config.default_destination.orEmpty())
                repository.setServerConfig("emule_default_destination", config.emule_default_destination.orEmpty())
                if (manager) {
                    repository.setSchedule("enabled", if (schedule.enabled) "yes" else "no")
                    repository.setSchedule("emule_enabled", if (schedule.emule_enabled) "yes" else "no")
                }
            }.onSuccess {
                _state.update { it.copy(saving = false, saved = true, error = null, errorCode = null) }
            }.onFailure {
                val message = it.toErrorMessage()
                _state.update {
                    it.copy(saving = false, error = message.res, errorCode = message.code)
                }
            }
        }
    }
}
