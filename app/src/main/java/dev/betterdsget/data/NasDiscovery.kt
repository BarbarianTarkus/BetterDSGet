package dev.betterdsget.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** A NAS that answered Bonjour discovery on the local network. */
data class DiscoveredNas(
    val name: String,
    val host: String,
    val port: Int,
) {
    /** What the address field expects: IPv6 hosts need brackets. */
    val address: String get() = if (host.contains(':')) "[$host]:$port" else "$host:$port"

    /** DSM serves TLS on the admin HTTPS port, plain HTTP on the admin port. */
    val secure: Boolean? get() = when (port) {
        5001, 8001 -> true
        5000, 8000 -> false
        else -> null
    }
}

/**
 * Finds NAS devices advertising Bonjour on the local network. DSM publishes its
 * web interface as `_http._tcp` / `_https._tcp`, so both are searched; the user
 * still confirms which entry to sign in to.
 */
class NasDiscovery(private val context: Context) {

    fun discover(): Flow<List<DiscoveredNas>> = callbackFlow {
        val nsd = context.getSystemService(NsdManager::class.java)
        val found = LinkedHashMap<String, DiscoveredNas>()
        // NsdManager resolves one service at a time on older releases, so resolutions queue here.
        val pending = Channel<NsdServiceInfo>(Channel.UNLIMITED)

        val resolver = launch {
            for (info in pending) {
                val nas = resolve(nsd, info) ?: continue
                if (found.put(nas.address, nas) == null) trySend(found.values.sortedBy { it.name })
            }
        }

        val listeners = SERVICE_TYPES.map { type ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (serviceInfo.serviceName.isNotBlank()) pending.trySend(serviceInfo)
                }
            }
            runCatching { nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) }
            listener
        }

        trySend(emptyList())
        awaitClose {
            resolver.cancel()
            pending.close()
            listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
        }
    }

    private suspend fun resolve(nsd: NsdManager, info: NsdServiceInfo): DiscoveredNas? =
        suspendCancellableCoroutine { cont ->
            nsd.resolveService(
                info,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        if (cont.isActive) cont.resume(null)
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress
                        val result = if (host == null) {
                            null
                        } else {
                            DiscoveredNas(
                                name = serviceInfo.serviceName ?: host,
                                host = host.substringBefore('%'),
                                port = serviceInfo.port,
                            )
                        }
                        if (cont.isActive) cont.resume(result)
                    }
                },
            )
        }

    private companion object {
        val SERVICE_TYPES = listOf("_http._tcp.", "_https._tcp.")
    }
}
