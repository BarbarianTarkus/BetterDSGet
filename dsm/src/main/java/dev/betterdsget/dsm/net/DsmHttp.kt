package dev.betterdsget.dsm.net

import dev.betterdsget.dsm.SynoAddress
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext

/**
 * Builds the HTTP client for one NAS. [pinKey] scopes the TOFU pin, so two different
 * servers in the same app do not overwrite each other's trust anchor.
 */
object DsmHttp {

    fun client(
        address: SynoAddress,
        pinKey: String,
        readPin: (String) -> String?,
        savePin: (String, String) -> Unit,
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .cookieJar(InMemoryCookieJar())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)

        if (address.secure) {
            val trustManager = TofuTrustManager(
                readPin = { readPin(pinKey) },
                savePin = { savePin(pinKey, it) },
            )
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, arrayOf(trustManager), null)
            }
            builder.sslSocketFactory(sslContext.socketFactory, trustManager)
            // DSM's built-in certificate names the NAS "synology", so a hostname check would
            // reject every IP or LAN name. The pinned fingerprint is the identity here.
            builder.hostnameVerifier { _, _ -> true }
        }
        return builder.build()
    }

    fun pinKey(address: SynoAddress): String = "${address.host}:${address.port}"
}
