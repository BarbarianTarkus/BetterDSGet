package dev.betterdsget.dsm

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.Base64
import javax.crypto.Cipher

class DsmClientTest {

    private lateinit var server: HttpServer
    private lateinit var client: DsmClient
    private var authResponse = """{"success":true,"data":{"sid":"sid-1","did":"did-1"}}"""
    private val requestBodies = mutableListOf<String>()
    private val requestUris = mutableListOf<String>()

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/webapi/") { exchange ->
            val body = route(exchange)
            if (body == CAPTCHA_BYTES) {
                val bytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } else {
                exchange.respond(body)
            }
        }
        server.start()
        client = DsmClient(
            address = SynoAddress(secure = false, host = "127.0.0.1", port = server.address.port, path = ""),
            http = OkHttpClient(),
        )
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun route(exchange: HttpExchange): String {
        val body = exchange.requestBody.readBytes().decodeToString()
        requestBodies += body
        requestUris += exchange.requestURI.toString()
        return when (exchange.requestURI.path) {
            "/webapi/query.cgi" -> ApiInfoJson
            "/webapi/auth.cgi" -> {
                exchange.responseHeaders.add("Set-Cookie", "id=sid-1; Path=/")
                authResponse
            }
            "/webapi/DownloadStation/task.cgi" ->
                if (body.contains("method=getinfo")) TaskDetailJson else TaskListJson
            "/webapi/entry.cgi" -> when {
                body.contains("api=SYNO.API.Encryption") -> {
                    val key = encryptionKeyPair?.public?.encoded ?: error("no test key")
                    """{"success":true,"data":{"cipherkey":"securepass","ciphertoken":"time","public_key":"${Base64.getEncoder().encodeToString(key)}","server_time":1700000000}}"""
                }
                body.contains("api=SYNO.Core.File") && body.contains("method=list") -> CoreFileJson
                body.contains("api=SYNO.DownloadStation.RSS.Site") &&
                    body.contains("method=list") -> RssSitesJson
                body.contains("api=SYNO.DownloadStation.RSS.Site") -> """{"success":true}"""
                body.contains("api=SYNO.DownloadStation.RSS.Feed") &&
                    body.contains("method=list") -> RssItemsJson
                body.contains("RSS.Filter") && body.contains("method=list") -> RssFiltersJson
                body.contains("RSS.Filter") -> """{"success":true}"""
                body.contains("api=SYNO.DownloadStation.BTSearch") && body.contains("method=start") -> BtStartJson
                body.contains("api=SYNO.DownloadStation.BTSearch") && body.contains("method=list") -> BtListJson
                body.contains("api=SYNO.DownloadStation.BTSearch") && body.contains("method=getModule") -> BtModulesJson
            body.contains("method=getCategory") -> BtCategoriesJson
                body.contains("api=SYNO.DownloadStation.BTSearch") -> """{"success":true}"""
                body.contains("api=SYNO.DownloadStation2.Captcha") &&
                    body.contains("method=download") -> CAPTCHA_BYTES
                body.contains("api=SYNO.DownloadStation2.Captcha") -> """{"success":true}"""
                body.contains("api=SYNO.DownloadStation2.Task.BT.File") &&
                    body.contains("method=list") -> BtFilesJson
                body.contains("api=SYNO.DownloadStation2.Task.BT.File") -> """{"success":true}"""
                body.contains("api=SYNO.DownloadStation2.Task.List") &&
                    body.contains("method=download") -> """{"success":true,"data":{"task_id":["dbid_copy_9"]}}"""
                body.contains("SYNO.DownloadStation2.Task") && body.contains("create_list") ->
                    """{"success":true,"data":{"task_id":["dbid_upload"],"list_id":[]}}"""
                body.contains("api=SYNO.DownloadStation.Schedule") -> ScheduleJson
                body.contains("method=getconfig") -> ConfigJson
                body.contains("method=getinfo") -> """{"success":true,"data":{"version":3,"version_string":"3.10.1","is_manager":$infoIsManager}}"""
                else -> """{"success":true,"data":{}}"""
            }
            else -> """{"success":true,"data":{}}"""
        }
    }

    @Test
    fun `bt search starts polls and cleans`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null, trustDevice = true, deviceId = null, deviceName = "Pixel")

        val taskId = client.btSearchStart("ubuntu")
        val list = client.btSearchList(taskId)
        client.btSearchClean(taskId)

        assertEquals("btsearch_mock", taskId)
        assertTrue(list!!.finished)
        assertEquals("Ubuntu 24.04", list.items.single().title)
        val start = requestBodies.first { it.contains("method=start") }
        val poll = requestBodies.first { it.contains("method=list") && it.contains("BTSearch") }
        assertTrue(start.contains("keyword=ubuntu"))
        assertTrue(poll.contains("taskid=btsearch_mock"))
        assertTrue(poll.contains("sort_by=SEEDS"))
    }

    private val BtStartJson = """{"success":true,"data":{"taskid":"btsearch_mock"}}"""
    private val BtListJson = """{"success":true,"data":{"taskid":"btsearch_mock","finished":true,"offset":0,"total":1,"items":[{"id":"bt_1","title":"Ubuntu 24.04","size":"5.9 GB","seeds":812,"leechs":34,"date":"2026-04-25","module_title":"Mock","download_uri":"magnet:?xt=urn:btih:1","external_link":""}]}}"""
    private val BtCategoriesJson = "{\"success\":true,\"data\":{\"categories\":[{\"id\":\"_allcat_\",\"title\":\"All categories\"},{\"id\":\"movie\",\"title\":\"Movies\"}]}}"

    @Test
    fun `login encrypts account and password when the nas offers encryption`() = runTest {
        val keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        encryptionKeyPair = keys
        client.loadApiInfo()

        val did = client.login(
            account = "nas",
            password = "p@ss word",
            otp = null,
            trustDevice = true,
            deviceId = null,
            deviceName = "Pixel - BetterDSGet",
        )

        assertEquals("did-1", did)
        val encryptionCall = requestBodies.first { it.contains("api=SYNO.API.Encryption") }
        assertTrue(encryptionCall.contains("method=getinfo"))
        val login = requestBodies.last()
        assertTrue(login.contains("api=SYNO.API.Auth"))
        assertTrue(!login.contains("account=nas"))
        assertTrue(!login.contains("passwd="))
        val fields = login.split("&").associate { pair ->
            URLDecoder.decode(pair.substringBefore('='), "UTF-8") to
                URLDecoder.decode(pair.substringAfter('='), "UTF-8")
        }
        val encrypted = fields["securepass"] ?: error("missing encrypted form field")
        val plain = Cipher.getInstance("RSA/ECB/PKCS1Padding")
            .apply { init(Cipher.DECRYPT_MODE, keys.private) }
            .doFinal(Base64.getDecoder().decode(encrypted))
            .toString(Charsets.UTF_8)
        assertEquals("time=1700000000&account=nas&passwd=p%40ss+word", plain)
    }

    @Test
    fun `folder is created under the selected path`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null, trustDevice = true, deviceId = null, deviceName = "Pixel")

        client.createFolder("/volume1/video", "Movies")

        val create = requestBodies.first { it.contains("SYNO.Core.File") && it.contains("method=create") }
        assertTrue(create.contains("version=1"))
        assertTrue(create.contains("type=%22folder%22"))
        assertTrue(create.contains("name=%22Movies%22"))
        assertTrue(create.contains("dest=%22%2Fvolume1%2Fvideo%22"))
    }

    @Test
    fun `info exposes the manager flag`() = runTest {
        infoIsManager = false
        client.loadApiInfo()

        assertEquals(false, client.info()?.is_manager)
    }

    private val BtModulesJson =
        """{"success":true,"data":{"modules":[{"id":"dmhy","title":"DMHY","enabled":true},{"id":"off","title":"Off","enabled":false}]}}"""

    private val CoreFileJson = """{"success":true,"data":{"files":[{"path":"/volume1/video","name":"video","isdir":true}],"total":1}}"""
    private val BtFilesJson = """{"success":true,"data":{"items":[{"index":0,"name":"ubuntu.iso","size":1024,"priority":"normal","wanted":true},{"index":1,"name":"README.txt","size":12,"priority":"normal","wanted":true}],"total":2}}"""
    private val RssItemsJson = """{"success":true,"data":{"feeds":[{"title":"Ubuntu 24.04","size":"5.9 GB","time":1764203600,"download_uri":"magnet:?xt=urn:btih:1","external_link":""}],"total":1}}"""

    private val RssSitesJson = """{"success":true,"data":{"offset":0,"sites":[{"id":7,"title":"Linux distros","url":"https://example.invalid/rss","is_updating":false,"last_update":1764200000}],"total":1}}"""

    private val RssFiltersJson =
        """{"success":true,"data":{"items":[{"id":3,"name":"Grand Blue","match":"Grand Blue","not_match":"480p","destination":"/volume1/anime","is_regex":false}],"total":1}}"""

    @Test
    fun `rss filters are listed added changed and deleted for the feed`() = runTest {
        client.loadApiInfo()

        val filters = client.rssFilters(7)
        client.addRssFilter(7, "Grand Blue", "Grand Blue", "480p", "/volume1/anime", false)
        client.setRssFilter(3, 7, "Grand Blue", "Grand Blue", "", "/volume1/anime", true, false)
        client.deleteRssFilter(3)

        assertEquals("Grand Blue", filters.single().name)
        assertEquals("480p", filters.single().not_match)
        assertEquals("/volume1/anime", filters.single().destination)
        val list = requestBodies.first { it.contains("RSS.Filter") && it.contains("method=list") }
        assertTrue(list.contains("api=SYNO.DownloadStation2.RSS.Filter"))
        assertTrue(list.contains("feed_id=7"))
        val add = requestBodies.first { it.contains("RSS.Filter") && it.contains("method=add") }
        assertTrue(add.contains("name=Grand+Blue"))
        assertTrue(add.contains("match=Grand+Blue"))
        assertTrue(add.contains("not_match=480p"))
        assertTrue(add.contains("destination=%2Fvolume1%2Fanime"))
        assertTrue(add.contains("is_regex=false"))
        val set = requestBodies.first { it.contains("RSS.Filter") && it.contains("method=set") }
        assertTrue(set.contains("id=3"))
        assertTrue(set.contains("is_regex=true"))
        assertTrue(set.contains("enable=false"))
        val delete = requestBodies.first { it.contains("RSS.Filter") && it.contains("method=delete") }
        assertTrue(delete.contains("id=3"))
    }

    @Test
    fun `rss filters fall back to the dsm 6 api name`() = runTest {
        filterApiV1Only = true
        client.loadApiInfo()

        val filters = client.rssFilters(7)

        assertEquals(1, filters.size)
        assertTrue(requestBodies.last().contains("api=SYNO.DownloadStation.RSS.Filter&"))
    }

    @Test
    fun `a nas without the rss filter api reports 103`() = runTest {
        withoutFilterApi = true
        client.loadApiInfo()

        val failure = runCatching { client.rssFilters(7) }.exceptionOrNull()

        assertEquals(103, (failure as DsmException).code)
    }

    @Test
    fun `rss feed items are listed for the feed id`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null, trustDevice = true, deviceId = null, deviceName = "Pixel")

        val items = client.rssFeedItems("0")

        assertEquals("Ubuntu 24.04", items.single().title)
        val request = requestBodies.first { it.contains("RSS.Feed") && it.contains("method=list") }
        assertTrue(request.contains("id=0"))
    }

    @Test
    fun `folders are listed for the destination picker`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null, trustDevice = true, deviceId = null, deviceName = "Pixel")

        val folders = client.listFolders("/volume1")

        assertEquals("video", folders.single().name)
        val request = requestBodies.first { it.contains("SYNO.Core.File") }
        assertTrue(request.contains("folder_path=%2Fvolume1"))
        assertTrue(request.contains("filetype=dir"))
        assertTrue(request.contains("version=2"))
    }

    @Test
    fun `rss feeds are added refreshed and removed through the dsm 7 api`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null, trustDevice = true, deviceId = null, deviceName = "Pixel")

        client.addRssSite("http://feed.example/rss")
        client.updateRssFeed("7")
        client.removeRssSite(7)

        // RSS.Site add/remove and RSS.Feed update do not exist on DSM 7 and answer 103.
        val add = requestBodies.first { it.contains("method=add") }
        assertTrue(add.contains("api=SYNO.DownloadStation2.RSS.Feed"))
        assertTrue(add.contains("url=http%3A%2F%2Ffeed.example%2Frss"))
        val update = requestBodies.first { it.contains("method=update") }
        assertTrue(update.contains("api=SYNO.DownloadStation2.RSS.Feed"))
        assertTrue(update.contains("id=7"))
        val delete = requestBodies.first { it.contains("method=delete") }
        assertTrue(delete.contains("api=SYNO.DownloadStation2.RSS.Feed"))
        assertTrue(delete.contains("id=7"))
    }

    @Test
    fun `rss feeds are read from the site list and a feed can be removed`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null, trustDevice = true, deviceId = null, deviceName = "Pixel")

        val feeds = client.rssFeeds()
        client.removeRssSite(7)

        assertEquals(1, feeds.size)
        assertEquals("Linux distros", feeds.first().title)
        assertEquals(1764200000L, feeds.first().last_update)
        assertEquals("https://example.invalid/rss", feeds.first().site_link)
        val remove = requestBodies.first { it.contains("method=delete") }
        assertTrue(remove.contains("api=SYNO.DownloadStation2.RSS.Feed"))
        assertTrue(remove.contains("id=7"))
        val list = requestBodies.first { it.contains("RSS.Site") && it.contains("method=list") }
        assertTrue(!list.contains("RSS.Feed"))
    }

    @Test
    fun `probe then login returns the device token`() = runTest {
        client.loadApiInfo()
        val did = client.login(
            account = "nas",
            password = "secret",
            otp = null,
            trustDevice = true,
            deviceId = null,
            deviceName = "Pixel - BetterDSGet",
        )

        assertEquals("did-1", did)
        assertEquals("sid-1", client.sessionId)
        assertTrue(client.hasDownloadStation)
        assertEquals(6, client.authMaxVersion)
        assertTrue(requestBodies.last().contains("enable_device_token=yes"))
    }

    @Test
    fun `login errors surface their dsm code`() = runTest {
        authResponse = """{"success":false,"error":{"code":400}}"""

        val failure = runCatching {
            client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")
        }.exceptionOrNull()

        assertEquals(DsmException.AUTH_INVALID_CREDENTIALS, (failure as DsmException).code)
    }

    @Test
    fun `address without download station is reported`() = runTest {
        withoutDownloadStation = true

        val failure = runCatching { client.loadApiInfo() }.exceptionOrNull()

        assertTrue(failure is DownloadStationMissingException)
    }

    @Test
    fun `file task uploads the file as the declared multipart part`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null,
            trustDevice = true, deviceId = null, deviceName = "Pixel")

        val taskId = client.createFileTask("movie.torrent", byteArrayOf(1, 2, 3), "downloads")

        assertEquals("dbid_upload", taskId)
        val body = requestBodies.last()
        // DSM 7 wants JSON literals here and the part named in "file".
        assertTrue(body.contains("name=\"type\"\r\n\r\n\"file\""))
        assertTrue(body.contains("name=\"file\"\r\n\r\n[\"fileData\"]"))
        assertTrue(body.contains("name=\"destination\"\r\n\r\n\"downloads\""))
        assertTrue(body.contains("name=\"create_list\"\r\n\r\nfalse"))
        assertTrue(body.contains("name=\"fileData\"; filename=\"movie.torrent\""))
        // A "_sid" inside a multipart body answers 119, so it rides in the query.
        assertTrue(requestUris.last().contains("_sid=sid-1"))
        assertTrue(!body.contains("name=\"_sid\""))
    }

    @Test
    fun `file task falls back to the nas default destination`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null,
            trustDevice = true, deviceId = null, deviceName = "Pixel")

        client.createFileTask("movie.torrent", byteArrayOf(1, 2, 3), destination = null)

        assertTrue(requestBodies.last().contains("name=\"destination\"\r\n\r\n\"downloads\""))
    }

    @Test
    fun `config decodes limits and destination`() = runTest {
        client.loadApiInfo()
        val config = client.config()
        assertEquals(1000, config?.bt_max_download)
        assertEquals(2000, config?.http_max_download)
        assertEquals("downloads", config?.default_destination)
        assertTrue(requestBodies.last().contains("additional=transfer%2Cfile"))
    }

    @Test
    fun `schedule decodes both flags`() = runTest {
        client.loadApiInfo()
        val schedule = client.schedule()
        assertEquals(false, schedule?.enabled)
        assertEquals(true, schedule?.emule_enabled)
    }

    @Test
    fun `set server config sends the key at version 2`() = runTest {
        client.loadApiInfo()
        client.setServerConfig("bt_max_download", "4096")
        val body = requestBodies.last()
        assertTrue(body.contains("method=setserverconfig"))
        assertTrue(body.contains("version=2"))
        assertTrue(body.contains("bt_max_download=4096"))
    }

    @Test
    fun `task detail decodes the tracker list`() = runTest {
        client.loadApiInfo()
        client.login(account = "nas", password = "secret", otp = null,
            trustDevice = true, deviceId = null, deviceName = "Pixel")

        val task = client.taskDetail("dbid_42") ?: error("no task")
        val tracker = task.additional?.tracker?.single() ?: error("no tracker")

        assertEquals(1, task.additional?.tracker?.size)
        assertEquals("http://tracker.test/announce", tracker.url)
        assertEquals(812, tracker.seeds)
        assertEquals(34, tracker.peers)
        val peer = task.additional?.peer?.single() ?: error("no peer")
        assertEquals("10.0.0.2:51413", peer.address)
        assertEquals(0.87, peer.progress, 0.001)
        assertEquals(640000, peer.speed_download)
        assertTrue(requestBodies.last().contains("additional=detail%2Ctransfer%2Cfile%2Ctracker%2Cpeer"))
    }

    @Test
    fun `task list decodes progress and transfer counters`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        val tasks = client.listTasks()

        assertEquals(1, tasks.size)
        val task = tasks.first()
        assertEquals("dbid_42", task.id)
        assertEquals("downloading", task.status)
        assertEquals(0.25f, task.progress)
        assertEquals(42, task.additional?.detail?.connected_seeders)
        assertEquals(128, task.additional?.detail?.total_peers)
        assertEquals(2_500, task.downloadSpeed)
        assertEquals("/volume1/downloads", task.destination)
        assertTrue(requestBodies.last().contains("additional=detail%2Ctransfer"))
    }

    @Test
    fun `delete sends force_complete false`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        client.taskAction("delete", listOf("dbid_42", "dbid_43"))

        val body = requestBodies.last()
        assertTrue(body.contains("method=delete"))
        assertTrue(body.contains("id=dbid_42%2Cdbid_43"))
        assertTrue(body.contains("force_complete=false"))
    }

    @Test
    fun `bulk pause sends every selected id in one request`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        client.taskAction("pause", listOf("dbid_1", "dbid_3", "dbid_5"))

        val body = requestBodies.last()
        assertTrue(body.contains("method=pause"))
        assertTrue(body.contains("id=dbid_1%2Cdbid_3%2Cdbid_5"))
        assertTrue(!body.contains("force_complete"))
    }

    @Test
    fun `authenticated calls resend the session id`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        client.listTasks()

        assertTrue(requestBodies.last().contains("_sid=sid-1"))
    }

    @Test
    fun `torrent files can be listed and unwanted ones dropped`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        val files = client.listBtFiles("dbid_upload")
        client.setBtFilesWanted("dbid_upload", listOf(1), wanted = false)

        assertEquals(listOf("ubuntu.iso", "README.txt"), files.map { it.name })
        assertEquals(1024L, files.first().size)
        val list = requestBodies.first { it.contains("BT.File") && it.contains("method=list") }
        val set = requestBodies.first { it.contains("BT.File") && it.contains("method=set") }
        assertTrue(list.contains("task_id=dbid_upload"))
        assertTrue(set.contains("index=%5B1%5D"))
        assertTrue(set.contains("wanted=false"))
    }

    @Test
    fun `a single file priority is sent through the file set method`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        client.setBtFilesPriority("dbid_upload", listOf(0), "high")

        val set = requestBodies.first { it.contains("BT.File") && it.contains("method=set") }
        assertTrue(set.contains("index=%5B0%5D"))
        assertTrue(set.contains("priority=high"))
    }

    @Test
    fun `a protected url sends its credentials`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        client.createUrlTasks(listOf("https://example.test/file.zip"), "/volume1/downloads", "user1", "p@ss word")

        val create = requestBodies.first { it.contains("method=create") && it.contains("uri=") }
        assertTrue(create.contains("uri=https%3A%2F%2Fexample.test%2Ffile.zip"))
        assertTrue(create.contains("destination=volume1%2Fdownloads"))
        assertTrue(create.contains("username=user1"))
        assertTrue(create.contains("password=p%40ss+word"))
        // DSM answers 101 when the v1 create method is given DS2's type/url fields.
        assertTrue(!create.contains("type=url"))
        assertTrue(!create.contains("url=https"))
    }

    @Test
    fun `bt modules are listed and a category filters the search`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        val modules = client.btSearchModules()
        val categories = client.btSearchCategories("btsearch_1")
        val list = client.btSearchList("btsearch_1", filterCategory = "movie")

        assertTrue(modules.any { it.id == "dmhy" })
        assertTrue(categories.any { it.id == "movie" && it.title == "Movies" })
        assertTrue(list != null)
        val call = requestBodies.first { it.contains("method=list") && it.contains("filter_category") }
        assertTrue(call.contains("filter_category=movie"))
        val categoryCall = requestBodies.first { it.contains("method=getCategory") }
        assertTrue(categoryCall.contains("taskid=btsearch_1"))
    }

    @Test
    fun `task priority is sent through the edit method`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        client.setTaskPriority("dbid_42", "high")

        val edit = requestBodies.first { it.contains("method=edit") && it.contains("priority") }
        assertTrue(edit.contains("id=dbid_42"))
        assertTrue(edit.contains("priority=high"))
        assertTrue(edit.contains("version=2"))
    }

    @Test
    fun `captcha image comes back as bytes and the code is posted`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        val image = client.captchaImage("dbid_5")
        client.submitCaptcha("dbid_5", " ABCD ")

        assertEquals(4, image.size)
        assertEquals(0x89, image[0].toInt() and 0xFF)
        val set = requestBodies.first { it.contains("Captcha") && it.contains("method=set") }
        assertTrue(set.contains("task_id=dbid_5"))
        assertTrue(set.contains("code=ABCD"))
    }

    @Test
    fun `downloading a task file posts the list id and selection`() = runTest {
        client.loadApiInfo()
        client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")

        val created = client.downloadTaskFiles("dbid_42", listOf(1, 3), "/volume1/video")

        assertEquals(listOf("dbid_copy_9"), created)
        val body = requestBodies.first { it.contains("DownloadStation2.Task.List") }
        assertTrue(body.contains("list_id=dbid_42"))
        assertTrue(body.contains("selected=%5B1%2C3%5D"))
        assertTrue(body.contains("destination=%22volume1%2Fvideo%22"))
    }

    /** Sentinel meaning "reply with the captcha image bytes". */
    private val CAPTCHA_BYTES = "\u0000captcha"

    private fun HttpExchange.respond(text: String) {
        val bytes = text.toByteArray()
        sendResponseHeaders(200, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }

    private var withoutDownloadStation = false
    private var filterApiV1Only = false
    private var withoutFilterApi = false
    private var infoIsManager = true
    private var encryptionKeyPair: KeyPair? = null

    private val encryptionApiJson: String
        get() = if (encryptionKeyPair != null) {
            ""","SYNO.API.Encryption":{"path":"entry.cgi","minVersion":1,"maxVersion":1}"""
        } else {
            ""
        }

    private val filterApiJson: String
        get() = when {
            withoutFilterApi -> ""
            filterApiV1Only -> ""","SYNO.DownloadStation.RSS.Filter":{"path":"entry.cgi","minVersion":1,"maxVersion":1}"""
            else -> ""","SYNO.DownloadStation2.RSS.Filter":{"path":"entry.cgi","minVersion":1,"maxVersion":1}"""
        }

    private val ConfigJson =
        """{"success":true,"data":{"bt_max_download":1000,"bt_max_upload":500,
          "ftp_max_download":0,"http_max_download":2000,"nzb_max_download":0,
          "emule_max_download":0,"emule_max_upload":0,
          "default_destination":"downloads","emule_enabled":false,
          "unzip_service_enabled":true}}"""

    private val ScheduleJson =
        """{"success":true,"data":{"enabled":false,"emule_enabled":true}}"""

    private val TaskDetailJson = """{"success":true,"data":{"total":1,"tasks":[
        {"id":"dbid_42","title":"ubuntu.iso","type":"bt","status":"downloading","size":10000,
         "additional":{"detail":{"destination":"/volume1/downloads"},
                       "tracker":[{"url":"http://tracker.test/announce","status":"Success",
                                   "seeds":812,"peers":34}],
                       "peer":[{"address":"10.0.0.2:51413","agent":"qBittorrent",
                                "progress":0.87,"speed_download":640000,"speed_upload":12000}]}}]}}"""

    private val TaskListJson = """{"success":true,"data":{"total":1,"offset":0,"tasks":[
        {"id":"dbid_42","title":"ubuntu.iso","type":"bt","status":"downloading","size":10000,
         "additional":{"detail":{"destination":"/volume1/downloads",
                                 "connected_seeders":42,"connected_leechers":7,"total_peers":128},
                       "transfer":{"size_downloaded":2500,"size_uploaded":0,
                                   "speed_download":2500,"speed_upload":0}}}
    ]}}"""

    private val ApiInfoJson: String
        get() = if (withoutDownloadStation) {
            """{"success":true,"data":{"SYNO.API.Auth":{"path":"auth.cgi","minVersion":1,"maxVersion":6}}}"""
        } else {
            """{"success":true,"data":{
                "SYNO.API.Auth":{"path":"auth.cgi","minVersion":1,"maxVersion":6},
                "SYNO.DownloadStation.Info":{"path":"entry.cgi","minVersion":1,"maxVersion":8},
                "SYNO.Core.Desktop.Timeout":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
                "SYNO.DownloadStation.Task":{"path":"DownloadStation/task.cgi","minVersion":1,"maxVersion":3},
            "SYNO.DownloadStation.Schedule":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation2.Task":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation2.Task.BT.File":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation2.Task.List":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation2.Captcha":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
                "SYNO.DownloadStation.BTSearch":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation.RSS.Feed":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation2.RSS.Feed":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.DownloadStation.RSS.Site":{"path":"entry.cgi","minVersion":1,"maxVersion":1},
            "SYNO.Core.File":{"path":"entry.cgi","minVersion":1,"maxVersion":2}$filterApiJson$encryptionApiJson
            }}"""
        }
}
