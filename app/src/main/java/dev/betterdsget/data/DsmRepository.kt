package dev.betterdsget.data

import dev.betterdsget.dsm.DsmClient
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.SynoAddress
import dev.betterdsget.dsm.SynoAddressParser
import dev.betterdsget.dsm.api.BtFile
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.net.DsmHttp
import kotlinx.coroutines.flow.first

/** The stored profile cannot sign in without the user (missing password, OTP, ...). */
class NotSignedInException : Exception("Sign in required")

/**
 * Holds the live DSM session. Survives screen changes; dropped on sign-out.
 */
class DsmRepository(
    private val profiles: ProfileStore,
    private val deviceName: String,
) {

    @Volatile
    private var client: DsmClient? = null

    /** Profile the live [client] belongs to, so switching profiles drops the old session. */
    @Volatile
    private var clientProfileId: String? = null

    /** Drops the live session; the next call signs in with whichever profile is active. */
    fun dropSession() {
        client = null
        clientProfileId = null
    }

    /** Session opened by the last successful login, if any. */
    fun current(): DsmClient? = client

    /**
     * Probes the API map and logs in. Returns the device token the server issued,
     * if the login was trusted.
     */
    suspend fun connect(
        address: SynoAddress,
        account: String,
        password: String,
        otp: String?,
        trustDevice: Boolean,
        deviceId: String?,
        deviceName: String = this.deviceName,
    ): String? {
        val dsm = DsmClient(
            address = address,
            http = DsmHttp.client(
                address = address,
                pinKey = DsmHttp.pinKey(address),
                readPin = profiles::readPin,
                savePin = profiles::savePin,
            ),
        )
        dsm.loadApiInfo()
        val did = dsm.login(
            account = account,
            password = password,
            otp = otp,
            trustDevice = trustDevice,
            deviceId = deviceId,
            deviceName = deviceName,
        )
        client = dsm
        profiles.setSid(dsm.sessionId)
        return did
    }

    /**
     * Probes the address without signing in: TLS (TOFU pin included), the DSM API map
     * and the Download Station package. Leaves the live session untouched.
     */
    suspend fun testConnection(address: SynoAddress) {
        newClient(address).loadApiInfo()
    }

    /**
     * Returns the live session, signing in again from the saved profile when the
     * process was restarted. Throws [NotSignedInException] when that is not possible.
     */
    suspend fun ensureClient(): DsmClient {
        val profile = profiles.profile.first() ?: throw NotSignedInException()
        client?.let { live ->
            // The first call after a login adopts the active profile; a different one drops the session.
            if (clientProfileId == null) clientProfileId = profile.id
            if (clientProfileId == profile.id) return live
            dropSession()
        }
        val address = SynoAddressParser.parse(profile.address, profile.secure)

        // The stored session keeps the app signed in after a restart, even when the
        // password was not remembered; DSM answers 119 when the NAS dropped it.
        profile.sid?.let { sid ->
            val dsm = newClient(address)
            dsm.loadApiInfo()
            dsm.resumeSession(sid)
            client = dsm
            clientProfileId = profile.id
            return dsm
        }

        val password = profile.password ?: throw NotSignedInException()
        connect(
            address = address,
            account = profile.account,
            password = password,
            otp = null,
            trustDevice = false,
            deviceId = profile.deviceId,
        )
        clientProfileId = profile.id
        return client ?: throw NotSignedInException()
    }

    private fun newClient(address: SynoAddress) = DsmClient(
        address = address,
        http = DsmHttp.client(
            address = address,
            pinKey = DsmHttp.pinKey(address),
            readPin = profiles::readPin,
            savePin = profiles::savePin,
        ),
    )

    /**
     * Runs [block] on the live session, signing in once more when DSM reports the
     * session expired (119) — the NAS drops idle sessions long before the app does.
     */
    private suspend fun <T> withSession(block: suspend (DsmClient) -> T): T {
        try {
            return block(ensureClient())
        } catch (e: DsmException) {
            if (e.code != DsmException.SESSION_EXPIRED) throw e
            client = null
            profiles.setSid(null)
            return block(ensureClient())
        }
    }

    suspend fun tasks(): List<DsTask> = withSession { it.listTasks() }

    suspend fun taskAction(method: String, ids: List<String>, forceComplete: Boolean = false) =
        withSession { it.taskAction(method, ids, forceComplete) }

    suspend fun taskDetail(id: String) = withSession { it.taskDetail(id) }

    suspend fun editDestination(id: String, destination: String) =
        withSession { it.editDestination(id, destination) }

    suspend fun setTaskPriority(id: String, priority: String) =
        withSession { it.setTaskPriority(id, priority) }

    suspend fun createTasks(
        urls: List<String>,
        destination: String?,
        username: String? = null,
        password: String? = null,
    ) = withSession { it.createUrlTasks(urls, destination, username, password) }

    suspend fun createFileTask(name: String, bytes: ByteArray, destination: String?): String? =
        withSession { it.createFileTask(name, bytes, destination) }

    suspend fun listBtFiles(taskId: String): List<BtFile> = withSession { it.listBtFiles(taskId) }

    suspend fun setBtFilesWanted(taskId: String, indices: List<Int>, wanted: Boolean) =
        withSession { it.setBtFilesWanted(taskId, indices, wanted) }

    suspend fun downloadTaskFiles(taskId: String, indices: List<Int>, destination: String?): List<String> =
        withSession { it.downloadTaskFiles(taskId, indices, destination) }

    suspend fun setBtFilesPriority(taskId: String, indices: List<Int>, priority: String) =
        withSession { it.setBtFilesPriority(taskId, indices, priority) }

    suspend fun captchaImage(taskId: String): ByteArray = withSession { it.captchaImage(taskId) }

    suspend fun submitCaptcha(taskId: String, code: String) =
        withSession { it.submitCaptcha(taskId, code) }

    suspend fun info() = withSession { it.info() }

    suspend fun config() = withSession { it.config() }

    suspend fun schedule() = withSession { it.schedule() }

    suspend fun setServerConfig(key: String, value: String) =
        withSession { it.setServerConfig(key, value) }

    suspend fun setSchedule(key: String, value: String) =
        withSession { it.setSchedule(key, value) }

    suspend fun rssFeeds() = withSession { it.rssFeeds() }

    suspend fun updateRssFeed(id: String) = withSession { it.updateRssFeed(id) }

    suspend fun addRssSite(url: String) = withSession { it.addRssSite(url) }

    suspend fun removeRssSite(id: Int) = withSession { it.removeRssSite(id) }

    suspend fun rssFeedItems(feedId: String) = withSession { it.rssFeedItems(feedId) }

    suspend fun rssFilters(feedId: Int) = withSession { it.rssFilters(feedId) }

    suspend fun addRssFilter(
        feedId: Int,
        name: String,
        match: String,
        notMatch: String,
        destination: String,
        isRegex: Boolean,
    ) = withSession { it.addRssFilter(feedId, name, match, notMatch, destination, isRegex) }

    suspend fun setRssFilter(
        id: Int,
        feedId: Int,
        name: String,
        match: String,
        notMatch: String,
        destination: String,
        isRegex: Boolean,
        enable: Boolean = true,
    ) = withSession { it.setRssFilter(id, feedId, name, match, notMatch, destination, isRegex, enable) }

    suspend fun deleteRssFilter(id: Int) = withSession { it.deleteRssFilter(id) }

    suspend fun listFolders(path: String) = withSession { it.listFolders(path) }

    suspend fun createFolder(path: String, name: String) = withSession { it.createFolder(path, name) }

    suspend fun btSearchStart(keyword: String): String =
        withSession { it.btSearchStart(keyword) }

    suspend fun btSearchList(
        taskId: String,
        sortBy: String = "SEEDS",
        sortDirection: String = "DESC",
        filterCategory: String? = null,
    ) = withSession { it.btSearchList(taskId, sortBy, sortDirection, filterCategory = filterCategory) }

    suspend fun btSearchModules() = withSession { it.btSearchModules() }

    suspend fun btSearchCategories(taskId: String) = withSession { it.btSearchCategories(taskId) }

    suspend fun btSearchClean(taskId: String) = withSession { it.btSearchClean(taskId) }

    /** Signs out of the NAS but keeps the profile list, so the account can be picked again. */
    suspend fun signOut() {
        runCatching { client?.logout() }
        dropSession()
        profiles.setSid(null)
        profiles.setActive(null)
    }
}
