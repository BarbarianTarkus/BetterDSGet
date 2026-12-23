package dev.betterdsget.ui.rss

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.api.RssItem
import dev.betterdsget.ui.toErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RssItemsUiState(
    val items: List<RssItem> = emptyList(),
    val loading: Boolean = true,
    @StringRes val error: Int? = null,
    val errorCode: Int? = null,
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
                    onSuccess = { current.copy(items = it, loading = false, error = null, errorCode = null) },
                    onFailure = {
                        val message = it.toErrorMessage()
                        current.copy(
                            loading = false,
                            error = message.res,
                            errorCode = message.code,
                            signedOut = it.isSignedOut(),
                        )
                    },
                )
            }
        }
    }

    private fun Throwable.isSignedOut(): Boolean =
        this is dev.betterdsget.data.NotSignedInException || (this as? DsmException)?.code == DsmException.SESSION_EXPIRED

}
