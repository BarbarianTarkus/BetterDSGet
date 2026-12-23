package dev.betterdsget.ui.bt

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.dsm.api.BtCategory
import dev.betterdsget.dsm.api.BtResult
import dev.betterdsget.ui.ErrorMessage
import dev.betterdsget.ui.toErrorMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BtUiState(
    val results: List<BtResult> = emptyList(),
    val searching: Boolean = false,
    @StringRes val error: Int? = null,
    val errorCode: Int? = null,
    val signedOut: Boolean = false,
    val categories: List<BtCategory> = emptyList(),
    val category: String? = null,
)

class BtSearchViewModel(private val repository: DsmRepository) : ViewModel() {

    private val _state = MutableStateFlow(BtUiState())
    val state = _state.asStateFlow()


    fun search(
        keyword: String,
        sortBy: String = "SEEDS",
        ascending: Boolean = false,
        category: String? = null,
    ) {
        val query = keyword.trim()
        if (query.isEmpty() || _state.value.searching) return
        viewModelScope.launch {
            _state.update { it.copy(searching = true, error = null, category = category) }
            try {
                val taskId = repository.btSearchStart(query)
                val categories = runCatching { repository.btSearchCategories(taskId) }.getOrDefault(emptyList())
                if (categories.isNotEmpty()) {
                    // DSM lists its own "all" category; the UI already has an All chip.
                    _state.update { it.copy(categories = categories.filter { c -> c.id != "_allcat_" }) }
                }
                var finished = false
                var polls = 0
                while (!finished && polls < MAX_POLLS) {
                    val list = repository.btSearchList(
                        taskId = taskId,
                        sortBy = sortBy,
                        sortDirection = if (ascending) "ASC" else "DESC",
                        filterCategory = category,
                    )
                    _state.update { it.copy(results = list?.items.orEmpty()) }
                    finished = list?.finished == true
                    polls++
                    if (!finished) delay(POLL_MS)
                }
                runCatching { repository.btSearchClean(taskId) }
                _state.update { it.copy(searching = false) }
            } catch (e: Exception) {
                val message = if (e is NotSignedInException) {
                    ErrorMessage(R.string.login_error_network)
                } else {
                    e.toErrorMessage()
                }
                _state.update {
                    it.copy(
                        searching = false,
                        error = message.res,
                        errorCode = message.code,
                        signedOut = e is NotSignedInException,
                    )
                }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null, errorCode = null) }

    fun signedOutHandled() = _state.update { it.copy(signedOut = false) }

    private companion object {
        const val POLL_MS = 800L
        const val MAX_POLLS = 15
    }
}
