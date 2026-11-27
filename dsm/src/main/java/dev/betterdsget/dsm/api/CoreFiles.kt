package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

@Serializable
data class CoreFile(
    val path: String = "",
    val name: String = "",
    val isdir: Boolean = false,
)

@Serializable
internal data class CoreFileData(
    val files: List<CoreFile> = emptyList(),
    val total: Int = 0,
)
