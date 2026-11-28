package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

@Serializable
data class RssSite(
    val id: Int = 0,
    val title: String = "",
    val url: String = "",
    val is_updating: Boolean = false,
    val last_update: Long = 0,
)

@Serializable
data class RssFeed(
    val id: Int = 0,
    val title: String = "",
    val is_updating: Boolean = false,
    val last_update: Long = 0,
    val site_link: String = "",
)

@Serializable
internal data class RssSiteData(
    val sites: List<RssSite> = emptyList(),
    val total: Int = 0,
)

@Serializable
internal data class RssFeedData(
    val feeds: List<RssFeed> = emptyList(),
    val total: Int = 0,
)

/** One RSS download filter: matching new entries are added as tasks automatically. */
@Serializable
data class RssFilter(
    val id: Int = 0,
    val name: String = "",
    val match: String = "",
    val not_match: String = "",
    val destination: String = "",
    val is_regex: Boolean = false,
    val enable: Boolean = true,
)

@Serializable
internal data class RssFilterData(
    /** DSM answers the list call with `items`, not `filters`. */
    val items: List<RssFilter> = emptyList(),
    val total: Int = 0,
)

/** One entry inside a feed (`SYNO.DownloadStation.RSS.Feed` list with a feed id). */
@Serializable
data class RssItem(
    val title: String = "",
    val size: String = "",
    val time: Long = 0,
    val download_uri: String = "",
    val external_link: String = "",
)

@Serializable
internal data class RssItemData(
    val feeds: List<RssItem> = emptyList(),
    val total: Int = 0,
)
