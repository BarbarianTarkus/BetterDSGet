package dev.betterdsget

import android.app.Application
import dev.betterdsget.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class BetterDSGetApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(
            appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            context = this,
            deviceName = "${android.os.Build.MODEL} - BetterDSGet",
        )
    }
}
