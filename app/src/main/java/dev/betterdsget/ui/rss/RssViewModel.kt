package dev.betterdsget.ui.rss

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.api.RssFeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class RssUiState(
    val feeds: List<RssFeed> = emptyList(),
    val loading: Boolean = true,
    /** Feed being refreshed, or -1 for "update all". */
    val busy: Int? = null,
    @StringRes val error: Int? = null,
    /** DSM error code when it has no message of its own. */
    val errorCode: Int? = null,
    val signedOut: Boolean = false,
)

class RssViewModel(private val repository: DsmRepository) : ViewModel() {

    private val _state = MutableStateFlow(RssUiState())
    val state: StateFlow<RssUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            try {
                val feeds = repository.rssFeeds()
                _state.update { it.copy(feeds = feeds, loading = false, error = null, signedOut = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut()) }
            }
        }
    }

    /** Refreshes one feed, or all of them when [id] is null. */
    fun update(id: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = id?.toIntOrNull() ?: -1, error = null) }
            try {
                repository.updateRssFeed(id)
                delay()
                val feeds = repository.rssFeeds()
                _state.update { it.copy(feeds = feeds, busy = null) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = null, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut()) }
            }
        }
    }

    /** Adds a feed by its site URL, then reloads. */
    fun addSite(url: String) {
        val target = url.trim()
        if (target.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = -1, error = null) }
            try {
                repository.addRssSite(target)
                delay()
                val feeds = repository.rssFeeds()
                _state.update { it.copy(feeds = feeds, busy = null) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = null, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut()) }
            }
        }
    }

    /** Removes one subscription, then reloads. */
    fun removeSite(id: Int) {
        viewModelScope.launch {
            _state.update { it.copy(busy = id, error = null) }
            try {
                repository.removeRssSite(id)
                delay()
                val feeds = repository.rssFeeds()
                _state.update { it.copy(feeds = feeds, busy = null) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(busy = null, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut())
                }
            }
        }
    }

    /** DSM needs a moment before the last-update stamp reflects the refresh. */
    private suspend fun delay() = kotlinx.coroutines.delay(1_500)

    private fun Exception.isSignedOut(): Boolean =
        this is NotSignedInException || (this is DsmException && code == DsmException.SESSION_EXPIRED)

    @StringRes
    private fun Exception.messageRes(): Int = when {
        this is IOException -> R.string.login_error_network
        this is DsmException -> R.string.login_error_server_code
        else -> R.string.login_error_server
    }

    private fun Exception.codeOrNull(): Int? = (this as? DsmException)?.code
}
