package dev.betterdsget.dsm.net

import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Trust on first use: the first certificate seen for a NAS is pinned (also when it is
 * self-signed), later connections must present the same fingerprint.
 */
class TofuTrustManager(
    private val readPin: () -> String?,
    private val savePin: (String) -> Unit,
) : X509TrustManager {

    private val system = systemTrustManager()

    override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) {
        system.checkClientTrusted(chain, authType)
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
        val leaf = chain.firstOrNull() ?: throw CertificateException("Empty certificate chain")
        val pin = fingerprint(leaf)
        val saved = readPin()
        if (saved != null) {
            if (saved != pin) throw CertificateChangedException(saved, pin)
            return
        }
        try {
            system.checkServerTrusted(chain, authType)
        } catch (_: CertificateException) {
            // Self-signed NAS certificate: pin it on first sight instead of refusing.
        }
        savePin(pin)
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = system.acceptedIssuers

    companion object {
        fun fingerprint(certificate: X509Certificate): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
            return "sha256/" + digest.joinToString("") { "%02x".format(it) }
        }

        private fun systemTrustManager(): X509TrustManager {
            val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            factory.init(null as java.security.KeyStore?)
            return factory.trustManagers.filterIsInstance<X509TrustManager>().first()
        }
    }
}

class CertificateChangedException(
    val pinned: String,
    val presented: String,
) : CertificateException("Server certificate changed")
