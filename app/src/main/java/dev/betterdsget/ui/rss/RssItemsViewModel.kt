package dev.betterdsget.ui.rss

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.api.RssItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class RssItemsUiState(
    val items: List<RssItem> = emptyList(),
    val loading: Boolean = true,
    @StringRes val error: Int? = null,
    val signedOut: Boolean = false,
)

/** Lists the entries of one RSS feed; each entry can be added as a download. */
class RssItemsViewModel(
    private val repository: DsmRepository,
    private val feedId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(RssItemsUiState())
    val state = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val items = runCatching { repository.rssFeedItems(feedId) }
            _state.update { current ->
                items.fold(
                    onSuccess = { current.copy(items = it, loading = false, error = null) },
                    onFailure = { current.copy(loading = false, error = it.toMessage(), signedOut = it.isSignedOut()) },
                )
            }
        }
    }

    private fun Throwable.isSignedOut(): Boolean =
        this is dev.betterdsget.data.NotSignedInException || (this as? DsmException)?.code == DsmException.SESSION_EXPIRED

    private fun Throwable.toMessage(): Int = when {
        this is IOException -> R.string.login_error_network
        this is DsmException -> R.string.login_error_server
        else -> R.string.login_error_server
    }
}
