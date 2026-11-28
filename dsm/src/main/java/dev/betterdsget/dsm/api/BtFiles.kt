package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

/** One file inside a torrent task, as Download Station 2 reports it. */
@Serializable
data class BtFile(
    val index: Int = 0,
    val name: String = "",
    val size: Long = 0,
    val priority: String = "",
    val wanted: Boolean = true,
)

@Serializable
internal data class BtFileData(
    val items: List<BtFile> = emptyList(),
    val total: Int = 0,
)
