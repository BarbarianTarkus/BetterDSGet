package dev.betterdsget.ui.rss

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.api.RssFeed
import dev.betterdsget.dsm.api.RssFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/** Item and auto-download filter counts of one feed, loaded per card and cached. */
data class FeedStats(
    val items: Int? = null,
    val filters: Int? = null,
)

/**
 * Decides which feeds still need their counts: once per feed and update, never for a
 * feed that is already loading, so a card rebuilding does not refetch.
 */
internal class FeedStatsRequests {
    private val done = mutableMapOf<Int, Long>()
    private val busy = mutableSetOf<Int>()

    fun claim(feed: RssFeed): Boolean {
        if (feed.id in busy) return false
        if (done[feed.id] == feed.last_update) return false
        busy += feed.id
        return true
    }

    fun finish(feed: RssFeed) {
        busy -= feed.id
        done[feed.id] = feed.last_update
    }

    fun fail(feedId: Int) {
        busy -= feedId
    }
}

data class RssUiState(
    val feeds: List<RssFeed> = emptyList(),
    /** Counts per feed id, missing until the card has loaded them. */
    val stats: Map<Int, FeedStats> = emptyMap(),
    val loading: Boolean = true,
    /** Feed being refreshed, or -1 for "update all". */
    val busy: Int? = null,
    val filters: List<RssFilter> = emptyList(),
    /** Feed whose download filters are shown, null until one is picked. */
    val filtersFeedId: Int? = null,
    val filtersLoading: Boolean = false,
    val filterBusy: Boolean = false,
    /** The NAS has no RSS filter API, so the feature is hidden. */
    val filtersUnsupported: Boolean = false,
    /** Download Station default destination, pre-filled into a new filter. */
    val defaultDestination: String = "",
    @StringRes val error: Int? = null,
    /** DSM error code when it has no message of its own. */
    val errorCode: Int? = null,
    val signedOut: Boolean = false,
)

class RssViewModel(private val repository: DsmRepository) : ViewModel() {

    private val _state = MutableStateFlow(RssUiState())
    val state: StateFlow<RssUiState> = _state.asStateFlow()
    private val statsRequests = FeedStatsRequests()

    fun refresh() {
        viewModelScope.launch {
            try {
                val feeds = repository.rssFeeds()
                _state.update {
                    it.copy(
                        feeds = feeds,
                        defaultDestination = defaultDestination(),
                        loading = false,
                        error = null,
                        signedOut = false,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut()) }
            }
        }
    }

    /** Refreshes one feed, or every feed when [id] is null (DSM has no update-all call). */
    fun update(id: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = id?.toIntOrNull() ?: -1, error = null) }
            try {
                if (id != null) {
                    repository.updateRssFeed(id)
                } else {
                    _state.value.feeds.forEach { repository.updateRssFeed(it.id.toString()) }
                }
                delay()
                val feeds = repository.rssFeeds()
                _state.update { it.copy(feeds = feeds, busy = null) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = null, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut()) }
            }
        }
    }

    /**
     * Loads a feed's item and filter counts once per update, for the card's pills.
     * Failures stay silent: the pills are decoration, the feed list owns the errors.
     */
    fun loadStats(feed: RssFeed) {
        if (!statsRequests.claim(feed)) return
        viewModelScope.launch {
            val items = runCatching { repository.rssFeedItems(feed.id.toString()).size }.getOrNull()
            val filters = runCatching { repository.rssFilters(feed.id).size }.getOrNull()
            statsRequests.finish(feed)
            if (items == null && filters == null) return@launch
            _state.update { it.copy(stats = it.stats + (feed.id to FeedStats(items, filters))) }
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
                _state.update { it.copy(feeds = feeds, stats = it.stats - id, busy = null) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(busy = null, error = e.messageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut())
                }
            }
        }
    }

    /** Picks the feed whose filters are shown; reloads only when it changes. */
    fun selectFilterFeed(id: Int) {
        if (id == _state.value.filtersFeedId) return
        _state.update {
            it.copy(
                filtersFeedId = id,
                filters = emptyList(),
                filtersUnsupported = false,
                error = null,
                errorCode = null,
            )
        }
        loadFilters(id)
    }

    /** Saves a new filter (id 0) or the edited one, then reloads the list. */
    fun saveFilter(filter: RssFilter) {
        val feedId = _state.value.filtersFeedId ?: return
        // A filter without a destination answers 120, so never send one.
        if (filter.name.isBlank() || filter.destination.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(filterBusy = true, error = null) }
            try {
                if (filter.id == 0) {
                    repository.addRssFilter(
                        feedId, filter.name, filter.match, filter.not_match,
                        filter.destination, filter.is_regex,
                    )
                } else {
                    repository.setRssFilter(
                        filter.id, feedId, filter.name, filter.match, filter.not_match,
                        filter.destination, filter.is_regex, filter.enable,
                    )
                }
                val filters = repository.rssFilters(feedId)
                _state.update { it.copy(filters = filters, filterBusy = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(filterBusy = false, error = e.filterMessageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut())
                }
            }
        }
    }

    fun deleteFilter(id: Int) {        val feedId = _state.value.filtersFeedId ?: return
        viewModelScope.launch {
            _state.update { it.copy(filterBusy = true, error = null) }
            try {
                repository.deleteRssFilter(id)
                val filters = repository.rssFilters(feedId)
                _state.update { it.copy(filters = filters, filterBusy = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(filterBusy = false, error = e.filterMessageRes(), errorCode = e.codeOrNull(), signedOut = e.isSignedOut())
                }
            }
        }
    }

    private fun loadFilters(feedId: Int) {
        viewModelScope.launch {
            _state.update { it.copy(filtersLoading = true) }
            try {
                val filters = repository.rssFilters(feedId)
                _state.update { it.copy(filters = filters, filtersLoading = false, error = null, errorCode = null) }
            } catch (e: Exception) {
                val unsupported = e is DsmException && e.code == 103
                _state.update {
                    it.copy(
                        filtersLoading = false,
                        filtersUnsupported = unsupported,
                        error = if (unsupported) null else e.messageRes(),
                        errorCode = if (unsupported) null else e.codeOrNull(),
                        signedOut = e.isSignedOut(),
                    )
                }
            }
        }
    }

    /** Folders under [path], for the destination picker. */
    suspend fun folders(path: String) = repository.listFolders(path)

    /** The NAS default destination, so a new rule is one tap away. */
    private suspend fun defaultDestination(): String =
        nasDefaultDestination ?: runCatching { repository.config()?.default_destination }
            .getOrNull().orEmpty().also { nasDefaultDestination = it }

    private var nasDefaultDestination: String? = null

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

    /** Saving a filter answers 403 when the destination folder does not exist. */
    @StringRes
    private fun Exception.filterMessageRes(): Int =
        if (this is DsmException && code == 403) R.string.rss_filter_error_destination else messageRes()

    private fun Exception.codeOrNull(): Int? = (this as? DsmException)?.code
}
