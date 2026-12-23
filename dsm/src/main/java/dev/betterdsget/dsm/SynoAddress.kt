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
            if (!(secure && port == SynoAddressParser.STANDARD_HTTPS_PORT) &&
                !(!secure && port == SynoAddressParser.STANDARD_HTTP_PORT)
            ) {
                append(':')
                append(port)
            }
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
    const val STANDARD_HTTP_PORT = 80
    const val STANDARD_HTTPS_PORT = 443

    /**
     * Accepts `nas`, `nas:5001`, `https://nas:5001/dsm`, `[fe80::1]:5000` and bare IPv6.
     * The scheme in the text wins over [secure]; a missing port falls back to the DSM
     * default for local names and IPs, or the standard web port for public hostnames.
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
        var explicitPort: Int? = null
        when {
            authority.startsWith("[") -> {
                val end = authority.indexOf(']')
                host = authority.substring(1, end)
                explicitPort = authority.substring(end + 1).removePrefix(":").toIntOrNull()
            }

            authority.count { it == ':' } > 1 -> {
                host = authority
            }

            else -> {
                val separator = authority.lastIndexOf(':')
                host = if (separator >= 0) authority.substring(0, separator) else authority
                explicitPort = if (separator >= 0) {
                    authority.substring(separator + 1).toIntOrNull()?.takeIf { it in 1..65535 }
                } else {
                    null
                }
            }
        }
        val port = explicitPort ?: defaultPort(host, isSecure)

        // A typed standard or DSM port beats the toggle: 443/5001/8001 mean HTTPS, 80/5000/8000 HTTP.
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

    private fun defaultPort(host: String, secure: Boolean): Int = when {
        usesStandardWebPorts(host) -> if (secure) STANDARD_HTTPS_PORT else STANDARD_HTTP_PORT
        secure -> DEFAULT_HTTPS_PORT
        else -> DEFAULT_HTTP_PORT
    }

    /** Public hostnames use 80/443 (reverse proxy); local names and IPs keep DSM's 5000/5001. */
    private fun usesStandardWebPorts(host: String): Boolean {
        val name = host.trim().trimEnd('.').lowercase()
        if (name.isEmpty() || ':' in name || !name.contains('.')) return false
        if (name.endsWith(".local") || name.endsWith(".localhost")) return false
        val parts = name.split('.')
        val ipv4 = parts.size == 4 && parts.all { part ->
            part.isNotEmpty() && part.length <= 3 && part.all(Char::isDigit) && part.toInt() in 0..255
        }
        return !ipv4
    }

    private fun secureForPort(port: Int?): Boolean? = when (port) {
        STANDARD_HTTPS_PORT, DEFAULT_HTTPS_PORT, SRM_HTTPS_PORT -> true
        STANDARD_HTTP_PORT, DEFAULT_HTTP_PORT, SRM_HTTP_PORT -> false
        else -> null
    }

    /**
     * Rewrites the typed workaround for a protocol toggle: updates a typed scheme and
     * swaps DSM's default HTTP/HTTPS ports, so the selected protocol always wins.
     */
    fun withProtocol(input: String, secure: Boolean): String {
        val text = input.trim()
        val schemeSeparator = text.indexOf("://")
        val hasScheme = schemeSeparator > 0
        val rest = if (hasScheme) text.substring(schemeSeparator + 3) else text
        val slash = rest.indexOf('/')
        val authority = if (slash >= 0) rest.substring(0, slash) else rest
        val path = if (slash >= 0) rest.substring(slash) else ""
        val host: String
        val portText: String?
        when {
            authority.startsWith("[") -> {
                val end = authority.indexOf(']')
                if (end < 0) return text
                host = authority.substring(0, end + 1)
                portText = authority.substring(end + 1).removePrefix(":").takeIf { it.isNotEmpty() }
            }

            authority.count { it == ':' } > 1 -> {
                host = authority
                portText = null
            }

            else -> {
                val separator = authority.lastIndexOf(':')
                host = if (separator >= 0) authority.substring(0, separator) else authority
                portText = if (separator >= 0) {
                    authority.substring(separator + 1).takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            }
        }
        val mappedPort = when (portText?.toIntOrNull()) {
            STANDARD_HTTP_PORT, STANDARD_HTTPS_PORT ->
                if (secure) STANDARD_HTTPS_PORT else STANDARD_HTTP_PORT
            DEFAULT_HTTP_PORT, DEFAULT_HTTPS_PORT -> if (secure) DEFAULT_HTTPS_PORT else DEFAULT_HTTP_PORT
            SRM_HTTP_PORT, SRM_HTTPS_PORT -> if (secure) SRM_HTTPS_PORT else SRM_HTTP_PORT
            else -> null
        }
        val authorityOut = if (mappedPort != null) "$host:$mappedPort" else authority
        val schemeOut = if (hasScheme) (if (secure) "https" else "http") + "://" else ""
        return schemeOut + authorityOut + path
    }
}
