package dev.betterdsget.dsm

import dev.betterdsget.dsm.api.ApiEntry
import dev.betterdsget.dsm.api.BtFile
import dev.betterdsget.dsm.api.BtFileData
import dev.betterdsget.dsm.api.BtCategory
import dev.betterdsget.dsm.api.BtCategoryData
import dev.betterdsget.dsm.api.BtListData
import dev.betterdsget.dsm.api.BtModule
import dev.betterdsget.dsm.api.BtModuleData
import dev.betterdsget.dsm.api.BtStartData
import dev.betterdsget.dsm.api.CoreFile
import dev.betterdsget.dsm.api.CoreFileData
import dev.betterdsget.dsm.api.AuthParams
import dev.betterdsget.dsm.api.DsConfig
import dev.betterdsget.dsm.api.DsInfo
import dev.betterdsget.dsm.api.TaskListDownloadData
import dev.betterdsget.dsm.api.DsSchedule
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.api.Envelope
import dev.betterdsget.dsm.api.LoginData
import dev.betterdsget.dsm.api.RssFeed
import dev.betterdsget.dsm.api.RssFeedData
import dev.betterdsget.dsm.api.RssFilter
import dev.betterdsget.dsm.api.RssFilterData
import dev.betterdsget.dsm.api.RssItem
import dev.betterdsget.dsm.api.RssItemData
import dev.betterdsget.dsm.api.RssSite
import dev.betterdsget.dsm.api.RssSiteData
import dev.betterdsget.dsm.api.TaskListData
import dev.betterdsget.dsm.net.CgiEncryption
import dev.betterdsget.dsm.net.EncryptionData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Talks the DSM web API over one HTTP client. The client must keep cookies:
 * DSM hands out the session as a `id` cookie.
 */
class DsmClient(
    private val address: SynoAddress,
    private val http: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    private var apis: Map<String, ApiEntry> = emptyMap()

    var sessionId: String? = null
        private set

    /** Continues a session the caller stored earlier, skipping the password. */
    fun resumeSession(sid: String) {
        sessionId = sid
    }

    fun api(name: String): ApiEntry? = apis[name]

    val authMaxVersion: Int get() = apis[API_AUTH]?.maxVersion ?: 1

    val hasDownloadStation: Boolean get() = apis.containsKey(API_DS_INFO)

    /** Loads the API map; required before [login]. */
    suspend fun loadApiInfo() {
        val text = post(
            "query.cgi",
            listOf(
                "api" to API_INFO,
                "version" to "1",
                "method" to "query",
                "query" to "all",
            ),
        )
        apis = decode(text, MapSerializer(String.serializer(), ApiEntry.serializer())).orEmpty()
        if (!hasDownloadStation) throw DownloadStationMissingException()
    }

    /**
     * Logs in and returns the device token (`did`) when the server issued one,
     * so the caller can store it and skip the OTP next time.
     */
    suspend fun login(
        account: String,
        password: String,
        otp: String?,
        trustDevice: Boolean,
        deviceId: String?,
        deviceName: String,
    ): String? {
        if (apis.isEmpty()) loadApiInfo()
        val entry = apis[API_AUTH] ?: throw DownloadStationMissingException()
        val version = minOf(entry.maxVersion, 6).coerceAtLeast(entry.minVersion)
        val nowSeconds = System.currentTimeMillis() / 1000
        val text = post(
            entry.path,
            AuthParams.build(
                account = account,
                password = password,
                otp = otp,
                trustDevice = trustDevice,
                deviceId = deviceId,
                deviceName = deviceName,
                version = version,
                clientTimeSeconds = nowSeconds,
                encryption = fetchEncryption(nowSeconds),
            ),
        )
        val data = decode(text, LoginData.serializer()) ?: throw DsmException(0, "Empty login response")
        sessionId = data.sid
        return data.did
    }

    /**
     * Fetches the NAS public key for login encryption. Returns null when the API is
     * absent or malformed, so older DSM servers keep the plain form login.
     */
    private suspend fun fetchEncryption(nowSeconds: Long): CgiEncryption? {
        val entry = apis[API_ENCRYPTION] ?: return null
        val data = runCatching {
            decode(
                post(entry.path, listOf("api" to API_ENCRYPTION, "version" to "1", "method" to "getinfo")),
                EncryptionData.serializer(),
            )
        }.getOrNull() ?: return null
        val bias = if (data.server_time > 0) data.server_time - nowSeconds.toInt() else 0
        return CgiEncryption(data.public_key, data.cipherkey, data.ciphertoken, bias)
    }

    /** Cheap authenticated call; throws [DsmException] when the session expired. */
    suspend fun checkSession() {
        val entry = apis[API_SESSION_CHECK] ?: return
        val text = post(
            entry.path,
            listOf(
                "api" to API_SESSION_CHECK,
                "version" to entry.minVersion.toString(),
                "method" to "check",
            ),
        )
        decode(text, JsonObject.serializer())
    }

    suspend fun logout() {
        val entry = apis[API_AUTH] ?: return
        post(
            entry.path,
            listOf(
                "api" to API_AUTH,
                "version" to minOf(entry.maxVersion, 6).toString(),
                "method" to "logout",
                "session" to "DownloadStation",
            ),
        )
        sessionId = null
    }

    /** Live task list with transfer counters. */
    suspend fun listTasks(): List<DsTask> {
        val entry = apiEntry(API_DS_TASK)
        val text = post(
            entry.path,
            listOf(
                "api" to API_DS_TASK,
                "version" to TASK_API_VERSION.toString(),
                "method" to "list",
                "additional" to "detail,transfer",
            ),
        )
        return decode(text, TaskListData.serializer())?.tasks.orEmpty()
    }

    /** Runs pause, resume or delete for the given task ids. */
    suspend fun taskAction(method: String, ids: List<String>, forceComplete: Boolean = false) {
        require(ids.isNotEmpty()) { "No task id given" }
        val entry = apiEntry(API_DS_TASK)
        val params = mutableListOf(
            "api" to API_DS_TASK,
            "version" to TASK_API_VERSION.toString(),
            "method" to method,
            "id" to ids.joinToString(","),
        )
        if (method == "delete") params += "force_complete" to forceComplete.toString()
        decode(post(entry.path, params), JsonObject.serializer())
    }

    /** Changes the destination folder of one task (Task API v2, method edit). */
    /**
     * Changes one task's transfer priority: auto, high, normal, low or skip.
     * Same edit endpoint as the destination, different field.
     */
    suspend fun setTaskPriority(id: String, priority: String) {
        val entry = apiEntry(API_DS_TASK)
        decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS_TASK,
                    "version" to "2",
                    "method" to "edit",
                    "id" to id,
                    "priority" to priority,
                ),
            ),
            JsonObject.serializer(),
        )
    }

    suspend fun editDestination(id: String, destination: String) {
        val entry = apiEntry(API_DS_TASK)
        decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS_TASK,
                    "version" to "2",
                    "method" to "edit",
                    "id" to id,
                    "destination" to destination.asTaskPath().orEmpty(),
                ),
            ),
            JsonObject.serializer(),
        )
    }

    /** Adds URL tasks (http, ftp, magnet, ...). */
    suspend fun createUrlTasks(
        urls: List<String>,
        destination: String?,
        username: String? = null,
        password: String? = null,
    ) {
        require(urls.isNotEmpty()) { "No URL given" }
        val entry = apiEntry(API_DS_TASK)
        val params = mutableListOf(
            "api" to API_DS_TASK,
            "version" to entry.maxVersion.coerceAtMost(3).coerceAtLeast(1).toString(),
            "method" to "create",
            // The v1 create method reads links from "uri"; "type"/"url" are DS2 fields.
            "uri" to urls.joinToString(","),
        )
        destination?.asTaskPath()?.takeIf { it.isNotEmpty() }?.let { params += "destination" to it }
        username?.trim()?.takeIf { it.isNotEmpty() }?.let { params += "username" to it }
        password?.takeIf { it.isNotEmpty() }?.let { params += "password" to it }
        decode(post(entry.path, params), JsonObject.serializer())
    }

    /**
     * Adds one .torrent or .nzb.
     *
     * DSM 7 only uploads on DownloadStation2.Task, where the string parameters are
     * JSON literals and the session has to ride in the query string (a "_sid" in a
     * multipart body answers 119). The part is declared by name in "file", so it has
     * to be last, and DSM refuses the upload without a destination.
     */
    suspend fun createFileTask(name: String, bytes: ByteArray, destination: String?): String? {
        val entry = apiEntry(API_DS2_TASK)
        val safeName = name.filter { it != '"' && it != '\n' && it != '\r' }.ifBlank { "upload.torrent" }
        val target = destination?.asTaskPath()?.takeIf { it.isNotEmpty() }
            ?: config()?.default_destination?.trim()?.trimStart('/')?.takeIf { it.isNotEmpty() }
        val parts = mutableListOf(
            "api" to API_DS2_TASK,
            "version" to entry.maxVersion.coerceAtMost(FILE_TASK_API_VERSION)
                .coerceAtLeast(1).toString(),
            "method" to "create",
            "type" to "\"file\"",
            "file" to "[\"$UPLOAD_PART\"]",
            "create_list" to "false",
        )
        target?.let { parts += "destination" to "\"$it\"" }
        val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            parts.forEach { (key, value) -> addFormDataPart(key, value) }
            addFormDataPart(UPLOAD_PART, safeName, bytes.toRequestBody("application/octet-stream".toMediaType()))
        }.build()
        val url = (address.baseUrl + "/webapi/" + entry.path.trimStart('/')).toHttpUrlOrNull()
            ?.newBuilder()
            ?.apply { sessionId?.let { addQueryParameter("_sid", it) } }
            ?.build()
            ?: throw DsmException(0, "Bad NAS address")
        val request = Request.Builder().url(url).post(body).build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val text = response.body.bytes().toString(Charsets.UTF_8)
                if (!response.isSuccessful) throw DsmException(-response.code, text.take(200))
                decode(text, TaskListDownloadData.serializer())?.task_id?.firstOrNull()
            }
        }
    }

    /** Files inside a torrent task, so the user can drop the ones they do not want. */
    suspend fun listBtFiles(taskId: String): List<BtFile> {
        val entry = apiEntry(API_DS2_BT_FILE)
        val data = decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS2_BT_FILE,
                    "version" to "1",
                    "method" to "list",
                    "task_id" to taskId,
                ),
            ),
            BtFileData.serializer(),
        )
        return data?.items.orEmpty()
    }

    /**
     * Asks the NAS to fetch the chosen files of a finished task again as new tasks.
     * Returns the ids of the tasks it created.
     */
    suspend fun downloadTaskFiles(taskId: String, indices: List<Int>, destination: String?): List<String> {
        if (indices.isEmpty()) return emptyList()
        val entry = apiEntry(API_DS2_TASK_LIST)
        val params = mutableListOf(
            "api" to API_DS2_TASK_LIST,
            "version" to "1",
            "method" to "download",
            "list_id" to taskId,
            "selected" to indices.joinToString(",", "[", "]"),
        )
        destination?.asTaskPath()?.takeIf { it.isNotEmpty() }?.let { params += "destination" to "\"$it\"" }
        val data = decode(post(entry.path, params), TaskListDownloadData.serializer())
        return data?.task_id.orEmpty()
    }

    /** Changes the priority of the listed files of a torrent task. */
    suspend fun setBtFilesPriority(taskId: String, indices: List<Int>, priority: String) {
        if (indices.isEmpty()) return
        val entry = apiEntry(API_DS2_BT_FILE)
        decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS2_BT_FILE,
                    "version" to "1",
                    "method" to "set",
                    "task_id" to taskId,
                    "index" to indices.joinToString(",", "[", "]"),
                    "priority" to priority,
                ),
            ),
            JsonObject.serializer(),
        )
    }

    /** Downloads only the listed files when [wanted] is true; the rest keep their flag. */
    suspend fun setBtFilesWanted(taskId: String, indices: List<Int>, wanted: Boolean) {
        if (indices.isEmpty()) return
        val entry = apiEntry(API_DS2_BT_FILE)
        decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS2_BT_FILE,
                    "version" to "1",
                    "method" to "set",
                    "task_id" to taskId,
                    "index" to indices.joinToString(",", "[", "]"),
                    "wanted" to wanted.toString(),
                ),
            ),
            JsonObject.serializer(),
        )
    }

    suspend fun info(): DsInfo? = decode(
        post(apiEntry(API_DS_INFO).path, listOf("api" to API_DS_INFO, "version" to "1", "method" to "getinfo")),
        DsInfo.serializer(),
    )

    suspend fun config(): DsConfig? = decode(
        post(
            apiEntry(API_DS_INFO).path,
            listOf(
                "api" to API_DS_INFO,
                "version" to infoVersion().toString(),
                "method" to "getconfig",
                "additional" to "transfer,file",
            ),
        ),
        DsConfig.serializer(),
    )

    suspend fun schedule(): DsSchedule? = decode(
        post(
            apiEntry(API_DS_SCHEDULE).path,
            listOf("api" to API_DS_SCHEDULE, "version" to "1", "method" to "getconfig"),
        ),
        DsSchedule.serializer(),
    )

    /** Writes one Download Station setting, e.g. "bt_max_download" to "0" for unlimited. */
    suspend fun setServerConfig(key: String, value: String) {
        decode(
            post(
                apiEntry(API_DS_INFO).path,
                listOf(
                    "api" to API_DS_INFO,
                    "version" to infoVersion().toString(),
                    "method" to "setserverconfig",
                    key to value,
                ),
            ),
            JsonObject.serializer(),
        )
    }

    /** Writes one schedule flag: "enabled" or "emule_enabled", value "yes" or "no". */
    suspend fun setSchedule(key: String, value: String) {
        decode(
            post(
                apiEntry(API_DS_SCHEDULE).path,
                listOf(
                    "api" to API_DS_SCHEDULE,
                    "version" to "1",
                    "method" to "setconfig",
                    key to value,
                ),
            ),
            JsonObject.serializer(),
        )
    }

    /** RSS sites the Download Station follows. */
    suspend fun rssSites(): List<RssSite> {
        val entry = apiEntry(API_DS_RSS_SITE)
        return decode(
            post(entry.path, listOf("api" to API_DS_RSS_SITE, "version" to "1", "method" to "list")),
            RssSiteData.serializer(),
        )?.sites.orEmpty()
    }

    /**
     * RSS feeds, with the time each was last refreshed.
     *
     * Reads the site list: `RSS.Feed` list without an id answers error 101 on
     * DSM 7, while every site is one subscription with the same id as its feed.
     */
    suspend fun rssFeeds(): List<RssFeed> =
        rssSites().map { site ->
            RssFeed(
                id = site.id,
                title = site.title,
                is_updating = site.is_updating,
                last_update = site.last_update,
                site_link = site.url,
            )
        }

    /** Lists the entries (download links) of one feed. */
    suspend fun rssFeedItems(feedId: String): List<RssItem> {
        val entry = apiEntry(API_DS_RSS_FEED)
        return decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS_RSS_FEED,
                    "version" to "1",
                    "method" to "list",
                    "id" to feedId,
                ),
            ),
            RssItemData.serializer(),
        )?.feeds.orEmpty()
    }

    /**
     * Directories under [path], for picking a destination folder.
     *
     * Version 1 answers a bare array of shares (`data: [...]`), which this
     * decoder cannot read; version 2 answers `{files, total}` with the
     * share-relative paths Download Station accepts as a task destination.
     */
    suspend fun listFolders(path: String): List<CoreFile> {
        val entry = apiEntry(API_CORE_FILE)
        return decode(
            post(
                entry.path,
                listOf(
                    "api" to API_CORE_FILE,
                    "version" to "2",
                    "method" to "list",
                    "folder_path" to path,
                    "filetype" to "dir",
                ),
            ),
            CoreFileData.serializer(),
        )?.files.orEmpty()
    }

    /** Creates a folder under [path] with the same JSON parameters DS get sends. */
    suspend fun createFolder(path: String, name: String) {
        val entry = apiEntry(API_CORE_FILE)
        val dest = path.ifBlank { "/" }
        decode(
            post(
                entry.path,
                listOf(
                    "api" to API_CORE_FILE,
                    "version" to "1",
                    "method" to "create",
                    "type" to JsonPrimitive("folder").toString(),
                    "name" to JsonPrimitive(name).toString(),
                    "dest" to JsonPrimitive(dest).toString(),
                ),
            ),
            JsonObject.serializer(),
        )
    }

    /**
     * Adds an RSS feed by its site URL; Download Station follows one feed per site.
     *
     * DSM 7 has no add on RSS.Site (answers 103); the site is a DownloadStation2 feed.
     */
    suspend fun addRssSite(url: String) {
        rssFeedAction("add", "url" to url)
    }

    /** Removes a feed, which drops its filters with it. */
    suspend fun removeRssSite(id: Int) {
        rssFeedAction("delete", "id" to id.toString())
    }

    /** Refreshes one feed; DSM 7 takes no "refresh every feed" call. */
    suspend fun updateRssFeed(id: String) {
        rssFeedAction("update", "id" to id)
    }

    private suspend fun rssFeedAction(method: String, vararg params: Pair<String, String>) {
        val entry = apiEntry(API_DS2_RSS_FEED)
        decode(
            post(
                entry.path,
                listOf("api" to API_DS2_RSS_FEED, "version" to "1", "method" to method) + params,
            ),
            JsonObject.serializer(),
        )
    }

    /** Download filters of one feed; they create tasks for entries they match. */
    suspend fun rssFilters(feedId: Int): List<RssFilter> {
        val api = rssFilterApi()
        return decode(
            post(
                apiEntry(api).path,
                listOf(
                    "api" to api,
                    "version" to "1",
                    "method" to "list",
                    "feed_id" to feedId.toString(),
                ),
            ),
            RssFilterData.serializer(),
        )?.items.orEmpty()
    }

    suspend fun addRssFilter(
        feedId: Int,
        name: String,
        match: String,
        notMatch: String,
        destination: String,
        isRegex: Boolean,
    ) {
        val api = rssFilterApi()
        decode(
            post(
                apiEntry(api).path,
                listOf(
                    "api" to api,
                    "version" to "1",
                    "method" to "add",
                    "feed_id" to feedId.toString(),
                    "name" to name,
                    "match" to match,
                    "not_match" to notMatch,
                    "destination" to destination,
                    "is_regex" to isRegex.toString(),
                ),
            ),
            JsonObject.serializer(),
        )
    }

    suspend fun setRssFilter(
        id: Int,
        feedId: Int,
        name: String,
        match: String,
        notMatch: String,
        destination: String,
        isRegex: Boolean,
        enable: Boolean = true,
    ) {
        val api = rssFilterApi()
        decode(
            post(
                apiEntry(api).path,
                listOf(
                    "api" to api,
                    "version" to "1",
                    "method" to "set",
                    "id" to id.toString(),
                    "feed_id" to feedId.toString(),
                    "name" to name,
                    "match" to match,
                    "not_match" to notMatch,
                    "destination" to destination,
                    "is_regex" to isRegex.toString(),
                    "enable" to enable.toString(),
                ),
            ),
            JsonObject.serializer(),
        )
    }

    suspend fun deleteRssFilter(id: Int) {
        val api = rssFilterApi()
        decode(
            post(
                apiEntry(api).path,
                listOf("api" to api, "version" to "1", "method" to "delete", "id" to id.toString()),
            ),
            JsonObject.serializer(),
        )
    }

    /** DSM 7 names the filter API with a 2; DSM 6 has only the old name. */
    private fun rssFilterApi(): String =
        listOf(API_DS2_RSS_FILTER, API_DS_RSS_FILTER).firstOrNull { apis.containsKey(it) }
            ?: throw DsmException(103, "RSS download filters are not supported by this NAS")

    /** Task destinations are share-relative; Download Station rejects a leading slash. */
    private fun String?.asTaskPath(): String? = this?.trim()?.trimStart('/')

    private fun infoVersion(): Int =
        apiEntry(API_DS_INFO).maxVersion.coerceAtMost(2).coerceAtLeast(1)

    /** One task with its file list. */    suspend fun taskDetail(id: String): DsTask? {
        val entry = apiEntry(API_DS_TASK)
        val data = decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS_TASK,
                    "version" to TASK_API_VERSION.toString(),
                    "method" to "getinfo",
                    "id" to id,
                    "additional" to "detail,transfer,file,tracker,peer",
                ),
            ),
            TaskListData.serializer(),
        )
        return data?.tasks?.firstOrNull()
    }

    /**
     * Download Station 2 asks for a human code on some tasks; fetch the image,
     * then hand the typed code back with [submitCaptcha].
     */
    suspend fun captchaImage(taskId: String): ByteArray {
        val entry = apiEntry(API_DS2_CAPTCHA)
        return postBytes(
            entry.path,
            listOf(
                "api" to API_DS2_CAPTCHA,
                "version" to "1",
                "method" to "download",
                "task_id" to taskId,
            ),
        )
    }

    suspend fun submitCaptcha(taskId: String, code: String) {
        val entry = apiEntry(API_DS2_CAPTCHA)
        decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS2_CAPTCHA,
                    "version" to "1",
                    "method" to "set",
                    "task_id" to taskId,
                    "code" to code.trim(),
                ),
            ),
            JsonObject.serializer(),
        )
    }

    private fun apiEntry(name: String): ApiEntry =
        apis[name] ?: throw DsmException(103, "$name is not supported by this NAS")

    /**
     * BT search runs on the NAS: start a keyword search, then poll [btSearchList] with
     * the returned task id. Results carry a download_uri Download Station can take.
     */
    suspend fun btSearchStart(keyword: String): String {
        val entry = apiEntry(API_DS_BTSEARCH)
        val data = decode(
            post(entry.path, listOf("api" to API_DS_BTSEARCH, "version" to "1", "method" to "start", "keyword" to keyword)),
            BtStartData.serializer(),
        )
        return data?.taskid?.takeIf { it.isNotBlank() } ?: throw DsmException(0, "Search did not start")
    }

    suspend fun btSearchList(
        taskId: String,
        sortBy: String = "SEEDS",
        sortDirection: String = "DESC",
        offset: Int = 0,
        limit: Int = 100,
        filterCategory: String? = null,
    ): BtListData? {
        val entry = apiEntry(API_DS_BTSEARCH)
        return decode(
            post(
                entry.path,
                listOf(
                    "api" to API_DS_BTSEARCH,
                    "version" to "1",
                    "method" to "list",
                    "taskid" to taskId,
                    "sort_by" to sortBy,
                    "sort_direction" to sortDirection,
                    "offset" to offset.toString(),
                    "limit" to limit.toString(),
                ) + listOfNotNull(filterCategory?.let { "filter_category" to it }),
            ),
            BtListData.serializer(),
        )
    }

    suspend fun btSearchModules(): List<BtModule> {
        val entry = apiEntry(API_DS_BTSEARCH)
        val text = post(entry.path, listOf("api" to API_DS_BTSEARCH, "version" to "1", "method" to "getModule"))
        return decode(text, BtModuleData.serializer())?.modules.orEmpty()
    }

    /** Categories of a running search; `filter_category` takes one of these ids. */
    suspend fun btSearchCategories(taskId: String): List<BtCategory> {
        val entry = apiEntry(API_DS_BTSEARCH)
        val text = post(
            entry.path,
            listOf("api" to API_DS_BTSEARCH, "version" to "1", "method" to "getCategory", "taskid" to taskId),
        )
        return decode(text, BtCategoryData.serializer())?.categories.orEmpty()
    }

    suspend fun btSearchClean(taskId: String) {
        val entry = apiEntry(API_DS_BTSEARCH)
        decode(
            post(entry.path, listOf("api" to API_DS_BTSEARCH, "version" to "1", "method" to "clean", "taskid" to taskId)),
            JsonObject.serializer(),
        )
    }

    private suspend fun post(path: String, params: List<Pair<String, String>>): String =
        withContext(Dispatchers.IO) {
            val body = formBody(params)
            val request = Request.Builder()
                .url(address.baseUrl + "/webapi/" + path.trimStart('/'))
                .post(body)
                .build()
            http.newCall(request).execute().use { response ->
                // DSM may omit the charset; its JSON is UTF-8 and OkHttp would fall back to Latin-1.
                val text = response.body.bytes().toString(Charsets.UTF_8)
                if (!response.isSuccessful) throw DsmException(-response.code, text.take(200))
                text
            }
        }

    private fun formBody(params: List<Pair<String, String>>): FormBody =
        FormBody.Builder().apply {
            params.forEach { (name, value) -> add(name, value) }
            // DSM also accepts the session as a form field; send it so calls never
            // depend on the cookie surviving redirects or a cookie-less client.
            sessionId?.let { add("_sid", it) }
        }.build()

    /** Raw bytes, for endpoints that answer with an image instead of JSON. */
    private suspend fun postBytes(path: String, params: List<Pair<String, String>>): ByteArray =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(address.baseUrl + "/webapi/" + path.trimStart('/'))
                .post(formBody(params))
                .build()
            http.newCall(request).execute().use { response ->
                val bytes = response.body.bytes()
                if (!response.isSuccessful) throw DsmException(-response.code, "Request failed")
                bytes
            }
        }

    private fun <T> decode(text: String, serializer: KSerializer<T>): T? {
        val envelope = json.decodeFromString(Envelope.serializer(serializer), text)
        envelope.error?.let { throw DsmException(it.code) }
        if (!envelope.success) throw DsmException(0, "Request failed")
        return envelope.data
    }

    private companion object {
        const val API_INFO = "SYNO.API.Info"
        const val API_AUTH = "SYNO.API.Auth"
        const val API_ENCRYPTION = "SYNO.API.Encryption"
        const val API_DS_INFO = "SYNO.DownloadStation.Info"
        const val API_SESSION_CHECK = "SYNO.Core.Desktop.Timeout"
        const val API_DS_SCHEDULE = "SYNO.DownloadStation.Schedule"
        const val API_DS2_TASK = "SYNO.DownloadStation2.Task"
        const val API_DS_TASK = "SYNO.DownloadStation.Task"
        const val API_DS_RSS_SITE = "SYNO.DownloadStation.RSS.Site"
        const val API_DS_RSS_FEED = "SYNO.DownloadStation.RSS.Feed"
        const val API_DS2_RSS_FEED = "SYNO.DownloadStation2.RSS.Feed"
        const val API_DS2_RSS_FILTER = "SYNO.DownloadStation2.RSS.Filter"
        const val API_DS_RSS_FILTER = "SYNO.DownloadStation.RSS.Filter"
        const val API_DS_BTSEARCH = "SYNO.DownloadStation.BTSearch"
        const val API_CORE_FILE = "SYNO.Core.File"
        const val API_DS2_BT_FILE = "SYNO.DownloadStation2.Task.BT.File"
        const val API_DS2_CAPTCHA = "SYNO.DownloadStation2.Captcha"
        const val API_DS2_TASK_LIST = "SYNO.DownloadStation2.Task.List"
        const val TASK_API_VERSION = 1
        const val FILE_TASK_API_VERSION = 2
        const val UPLOAD_PART = "fileData"
    }
}
