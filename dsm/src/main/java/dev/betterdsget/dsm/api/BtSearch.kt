package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

@Serializable
internal data class BtStartData(val taskid: String = "")

@Serializable
data class BtResult(
    val id: String = "",
    val title: String = "",
    val size: String = "",
    val seeds: Long = 0,
    val leechs: Long = 0,
    val date: String = "",
    val module_title: String = "",
    val download_uri: String = "",
    val external_link: String = "",
)

@Serializable
data class BtListData(
    val taskid: String = "",
    val finished: Boolean = false,
    val offset: Int = 0,
    val total: Int = 0,
    val items: List<BtResult> = emptyList(),
)
@Serializable
data class BtModule(
    val id: String = "",
    val title: String = "",
    val enabled: Boolean = true,
)

@Serializable
internal data class BtModuleData(
    val modules: List<BtModule> = emptyList(),
)
/** A category the NAS reports for the running search (`getCategory`). */
@Serializable
data class BtCategory(
    val id: String = "",
    val title: String = "",
)

@Serializable
internal data class BtCategoryData(
    val categories: List<BtCategory> = emptyList(),
)
