package com.quare.bibleplanner.watch

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.watch.domain.startup.InitializeWatchContent
import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import com.quare.bibleplanner.watch.phone.PairedIphone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

// Why: Koin starts only once per process, so a second call is ignored.
fun initializeKoinForWatch(appCheckTokenProvider: AppCheckTokenProvider?) {
    if (KoinPlatform.getKoinOrNull() != null) return
    // Why: an exception that reaches Swift ends the app with nothing in the log.
    try {
        val koin = startKoin {
            modules(watchModules + watchPlatformModule + createAppCheckModules(appCheckTokenProvider))
        }.koin
        koin.get<PairedIphone>().start()
        koin.get<InitializeWatchContent>()(CoroutineScope(SupervisorJob() + Dispatchers.Default))
    } catch (e: Exception) {
        Logger.e(e) { "Failed to initialize Koin" }
    }
}

// Why: without its Firebase file the app gives no provider, and appCheckModule's, which has no token, stays.
private fun createAppCheckModules(appCheckTokenProvider: AppCheckTokenProvider?): List<Module> =
    listOfNotNull(appCheckTokenProvider?.let { provider -> module { single<AppCheckTokenProvider> { provider } } })
