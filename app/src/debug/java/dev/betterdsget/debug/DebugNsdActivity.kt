package dev.betterdsget.debug

import android.app.Activity
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.util.Log

/**
 * Debug helper: advertises a fake NAS over Bonjour so the "Find NAS" dialog can be
 * exercised on an emulator with no real NAS on the network. The registration stays
 * alive while the app process lives.
 */
class DebugNsdActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nsd = getSystemService(NsdManager::class.java)
        val info = NsdServiceInfo().apply {
            serviceName = "Mock NAS"
            serviceType = "_http._tcp."
            port = 8123
        }
        nsd.registerService(
            info,
            NsdManager.PROTOCOL_DNS_SD,
            object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {
                    Log.w("BetterDSGet", "debug nsd registered ${info.serviceName}")
                }

                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                    Log.w("BetterDSGet", "debug nsd failed $errorCode")
                }

                override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
            },
        )
        finish()
    }
}
