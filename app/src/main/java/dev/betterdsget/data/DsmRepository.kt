package dev.betterdsget.data

import dev.betterdsget.dsm.DsmClient
import dev.betterdsget.dsm.SynoAddress
import dev.betterdsget.dsm.net.DsmHttp

/**
 * Holds the live DSM session. Survives screen changes; dropped on sign-out.
 */
class DsmRepository(private val profiles: ProfileStore) {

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
        deviceName: String,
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

    suspend fun signOut() {
        runCatching { client?.logout() }
        client = null
        profiles.clear()
    }
}
