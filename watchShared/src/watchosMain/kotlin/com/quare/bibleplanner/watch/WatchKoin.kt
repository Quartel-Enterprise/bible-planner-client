package com.quare.bibleplanner.watch

import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform

// Why: Koin starts only once per process, so a second call is ignored.
fun initializeKoinForWatch() {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        modules(watchModules + watchPlatformModule)
    }
}
