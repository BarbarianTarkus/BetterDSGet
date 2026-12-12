package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

/** One Download Station task as returned by `SYNO.DownloadStation.Task list`. */
@Serializable
data class DsTask(
    val id: String = "",
    val title: String = "",
    val type: String = "",
    val status: String = "",
    val size: Long = 0,
    val username: String? = null,
    val additional: TaskAdditional? = null,
) {
    val downloaded: Long get() = additional?.transfer?.size_downloaded ?: 0
    val uploaded: Long get() = additional?.transfer?.size_uploaded ?: 0
    val downloadSpeed: Long get() = additional?.transfer?.speed_download ?: 0
    val uploadSpeed: Long get() = additional?.transfer?.speed_upload ?: 0
    val destination: String? get() = additional?.detail?.destination
    val createTime: Long get() = additional?.detail?.create_time ?: 0L

    /** 0f..1f, or null when the total size is unknown. */
    val progress: Float?
        get() = size.takeIf { it > 0 }?.let { (downloaded.toFloat() / it).coerceIn(0f, 1f) }
}

@Serializable
data class TaskAdditional(
    val detail: TaskDetail? = null,
    val transfer: TaskTransfer? = null,
    val file: List<TaskFile> = emptyList(),
    val tracker: List<TaskTracker> = emptyList(),
    val peer: List<TaskPeer> = emptyList(),
)

/** One connected peer; only returned by `getinfo` with `additional=peer`. */
@Serializable
data class TaskPeer(
    val address: String? = null,
    val agent: String? = null,
    val progress: Double = 0.0,
    val speed_download: Long = 0,
    val speed_upload: Long = 0,
)

/** One BitTorrent tracker; only returned by `getinfo` with `additional=tracker`. */
@Serializable
data class TaskTracker(
    val url: String? = null,
    val status: String? = null,
    val seeds: Int = 0,
    val peers: Int = 0,
)

/** One file inside a task; only returned by `getinfo` with `additional=file`. */
@Serializable
data class TaskFile(
    val index: Int = 0,
    val filename: String = "",
    val size: Long = 0,
    val size_downloaded: Long = 0,
    val priority: String? = null,
)

@Serializable
data class TaskDetail(
    val destination: String? = null,
    val uri: String? = null,
    val priority: String? = null,
    val create_time: Long = 0,
    val error_detail: String? = null,
    val connected_seeders: Int = 0,
    val connected_leechers: Int = 0,
    val total_peers: Int = 0,
)

@Serializable
data class TaskTransfer(
    val size_downloaded: Long = 0,
    val size_uploaded: Long = 0,
    val speed_download: Long = 0,
    val speed_upload: Long = 0,
)

@Serializable
internal data class TaskListData(
    val tasks: List<DsTask> = emptyList(),
    val total: Int = 0,
)
@Serializable
internal data class TaskListDownloadData(val task_id: List<String> = emptyList())