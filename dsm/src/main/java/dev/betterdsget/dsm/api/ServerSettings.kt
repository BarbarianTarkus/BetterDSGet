package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

/** `SYNO.DownloadStation.Info getinfo`. */
@Serializable
data class DsInfo(
    val version: Int = 0,
    val version_string: String = "",
    val is_manager: Boolean = false,
)

/** `SYNO.DownloadStation.Info getconfig`; speeds are KB/s. */
@Serializable
data class DsConfig(
    val bt_max_download: Int = 0,
    val bt_max_upload: Int = 0,
    val ftp_max_download: Int = 0,
    val http_max_download: Int = 0,
    val nzb_max_download: Int = 0,
    val emule_max_download: Int = 0,
    val emule_max_upload: Int = 0,
    val default_destination: String? = null,
    val emule_default_destination: String? = null,
    val emule_enabled: Boolean = false,
    val unzip_service_enabled: Boolean = false,
)

/** `SYNO.DownloadStation.Schedule getconfig`. */
@Serializable
data class DsSchedule(
    val enabled: Boolean = false,
    val emule_enabled: Boolean = false,
)
