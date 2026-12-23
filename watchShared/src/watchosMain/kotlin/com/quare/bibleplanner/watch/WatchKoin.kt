package com.quare.bibleplanner.watch

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import com.quare.bibleplanner.watch.phone.PairedIphone
import com.quare.bibleplanner.watch.startup.InitializeWatchContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform

// Why: Koin starts only once per process, so a second call is ignored.
fun initializeKoinForWatch() {
    if (KoinPlatform.getKoinOrNull() != null) return
    // Why: an exception that reaches Swift ends the app with nothing in the log.
    try {
        val koin = startKoin {
            modules(watchModules + watchPlatformModule)
        }.koin
        koin.get<PairedIphone>().start()
        koin.get<InitializeWatchContent>()(CoroutineScope(SupervisorJob() + Dispatchers.Default))
    } catch (e: Exception) {
        Logger.e(e) { "Failed to initialize Koin" }
    }
}
