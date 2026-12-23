package com.quare.bibleplanner.watch

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform

// Why: Koin starts only once per process, so a second call is ignored.
fun initializeKoinForWatch() {
    if (KoinPlatform.getKoinOrNull() != null) return
    // Why: an exception that reaches Swift ends the app with nothing in the log.
    try {
        startKoin {
            modules(watchModules + watchPlatformModule)
        }
    } catch (e: Exception) {
        Logger.e(e) { "Failed to initialize Koin" }
    }
}
