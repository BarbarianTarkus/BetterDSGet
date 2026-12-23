package dev.betterdsget.dsm.api

import dev.betterdsget.dsm.net.CgiEncryption

/**
 * Parameters of `SYNO.API.Auth` `login`, matching what DSM expects:
 * device trust (2FA skip) only exists from auth version 6.
 */
internal object AuthParams {

    fun build(
        account: String,
        password: String,
        otp: String?,
        trustDevice: Boolean,
        deviceId: String?,
        deviceName: String,
        version: Int,
        clientTimeSeconds: Long,
        encryption: CgiEncryption? = null,
    ): List<Pair<String, String>> = buildList {
        add("api" to "SYNO.API.Auth")
        add("version" to version.toString())
        add("method" to "login")
        val encrypted = encryption?.encrypt(
            listOf("account" to account, "passwd" to password),
            clientTimeSeconds,
        )
        if (encrypted != null) {
            add(encrypted)
        } else {
            add("account" to account)
            add("passwd" to password)
        }
        add("session" to "DownloadStation")
        add("format" to "sid")
        add("client_time" to clientTimeSeconds.toString())
        if (!otp.isNullOrBlank()) add("otp_code" to otp.trim())
        if (version >= 6) {
            if (trustDevice) add("enable_device_token" to "yes")
            deviceId?.takeIf { it.isNotBlank() }?.let { add("device_id" to it) }
            add("device_name" to deviceName)
        }
    }
}
