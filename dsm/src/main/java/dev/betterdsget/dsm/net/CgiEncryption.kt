package dev.betterdsget.dsm.net

import java.net.URLEncoder
import java.security.KeyFactory
import java.security.PublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import kotlinx.serialization.Serializable

/** `SYNO.API.Encryption getinfo` data. */
@Serializable
internal data class EncryptionData(
    val cipherkey: String = "",
    val ciphertoken: String = "",
    val public_key: String = "",
    val server_time: Int = 0,
)

/**
 * Encrypts the login form with the NAS public key the way DS get does:
 * `ciphertoken=<server time>&<url encoded account and password>`.
 */
internal class CgiEncryption(
    publicKeyBase64: String,
    private val cipherKey: String,
    private val cipherToken: String,
    private val timeBias: Int,
) {
    private val publicKey: PublicKey? = runCatching {
        val spec = X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64))
        KeyFactory.getInstance("RSA").generatePublic(spec)
    }.getOrNull()

    fun encrypt(params: List<Pair<String, String>>, nowSeconds: Long): Pair<String, String>? {
        val key = publicKey ?: return null
        if (cipherKey.isBlank() || cipherToken.isBlank()) return null
        val encoded = params.joinToString("&") { (name, value) ->
            "$name=${URLEncoder.encode(value, "UTF-8")}"
        }
        val plaintext = "$cipherToken=${nowSeconds + timeBias}&$encoded"
        val encrypted = runCatching {
            Cipher.getInstance("RSA/ECB/PKCS1Padding")
                .apply { init(Cipher.ENCRYPT_MODE, key) }
                .doFinal(plaintext.toByteArray(Charsets.UTF_8))
        }.getOrNull() ?: return null
        return cipherKey to Base64.getEncoder().encodeToString(encrypted)
    }
}
