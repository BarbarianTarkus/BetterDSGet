package dev.betterdsget.dsm

/** Where a DSM (or SRM) instance lives, as typed by the user. */
data class SynoAddress(
    val secure: Boolean,
    val host: String,
    val port: Int,
    val path: String,
) {
    /** Base URL without trailing slash, e.g. `https://nas.local:5001/dsm`. */
    val baseUrl: String
        get() = buildString {
            append(if (secure) "https" else "http")
            append("://")
            append(if (':' in host) "[$host]" else host)
            append(':')
            append(port)
            if (path.isNotEmpty()) {
                append('/')
                append(path)
            }
        }
}

object SynoAddressParser {

    const val DEFAULT_HTTP_PORT = 5000
    const val DEFAULT_HTTPS_PORT = 5001
    const val SRM_HTTP_PORT = 8000
    const val SRM_HTTPS_PORT = 8001

    /**
     * Accepts `nas`, `nas:5001`, `https://nas:5001/dsm`, `[fe80::1]:5000` and bare IPv6.
     * The scheme in the text wins over [secure]; a missing port falls back to the DSM default.
     */
    fun parse(input: String, secure: Boolean = true): SynoAddress {
        var text = input.trim()
        var isSecure = secure

        val schemeSeparator = text.indexOf("://")
        if (schemeSeparator > 0) {
            isSecure = text.substring(0, schemeSeparator).equals("https", ignoreCase = true)
            text = text.substring(schemeSeparator + 3)
        }

        val slash = text.indexOf('/')
        val authority = if (slash >= 0) text.substring(0, slash) else text
        val path = if (slash >= 0) text.substring(slash + 1).trim('/') else ""

        val host: String
        val port: Int
        var explicitPort: Int? = null
        when {
            authority.startsWith("[") -> {
                val end = authority.indexOf(']')
                host = authority.substring(1, end)
                explicitPort = authority.substring(end + 1).removePrefix(":").toIntOrNull()
                port = explicitPort ?: defaultPort(isSecure)
            }

            authority.count { it == ':' } > 1 -> {
                host = authority
                port = defaultPort(isSecure)
            }

            else -> {
                val separator = authority.lastIndexOf(':')
                host = if (separator >= 0) authority.substring(0, separator) else authority
                explicitPort = if (separator >= 0) {
                    authority.substring(separator + 1).toIntOrNull()?.takeIf { it in 1..65535 }
                } else {
                    null
                }
                port = explicitPort ?: defaultPort(isSecure)
            }
        }

        // A typed DSM port beats the toggle: 5001/8001 mean HTTPS, 5000/8000 mean HTTP.
        if (schemeSeparator <= 0) {
            secureForPort(explicitPort)?.let { isSecure = it }
        }

        return SynoAddress(
            secure = isSecure,
            host = host,
            port = port,
            path = path,
        )
    }

    private fun defaultPort(secure: Boolean) = if (secure) DEFAULT_HTTPS_PORT else DEFAULT_HTTP_PORT

    private fun secureForPort(port: Int?): Boolean? = when (port) {
        DEFAULT_HTTPS_PORT, SRM_HTTPS_PORT -> true
        DEFAULT_HTTP_PORT, SRM_HTTP_PORT -> false
        else -> null
    }
}
