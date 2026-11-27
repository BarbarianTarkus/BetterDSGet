package dev.betterdsget.data

import dev.betterdsget.dsm.DsmClient
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.SynoAddress
import dev.betterdsget.dsm.SynoAddressParser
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
        return did
    }

    /**
     * Returns the live session, signing in again from the saved profile when the
     * process was restarted. Throws [NotSignedInException] when that is not possible.
     */
    suspend fun ensureClient(): DsmClient {
        client?.let { return it }
        val profile = profiles.profile.first() ?: throw NotSignedInException()
        val password = profile.password ?: throw NotSignedInException()
        connect(
            address = SynoAddressParser.parse(profile.address, profile.secure),
            account = profile.account,
            password = password,
            otp = null,
            trustDevice = false,
            deviceId = profile.deviceId,
        )
        return client ?: throw NotSignedInException()
    }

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
            return block(ensureClient())
        }
    }

    suspend fun tasks(): List<DsTask> = withSession { it.listTasks() }

    suspend fun taskAction(method: String, ids: List<String>) =
        withSession { it.taskAction(method, ids) }

    suspend fun taskDetail(id: String) = withSession { it.taskDetail(id) }

    suspend fun createTasks(urls: List<String>, destination: String?) =
        withSession { it.createUrlTasks(urls, destination) }

    suspend fun createFileTask(name: String, bytes: ByteArray, destination: String?) =
        withSession { it.createFileTask(name, bytes, destination) }

    suspend fun info() = withSession { it.info() }

    suspend fun config() = withSession { it.config() }

    suspend fun schedule() = withSession { it.schedule() }

    suspend fun setServerConfig(key: String, value: String) =
        withSession { it.setServerConfig(key, value) }

    suspend fun setSchedule(key: String, value: String) =
        withSession { it.setSchedule(key, value) }

    suspend fun signOut() {
        runCatching { client?.logout() }
        client = null
        profiles.clear()
    }
}
