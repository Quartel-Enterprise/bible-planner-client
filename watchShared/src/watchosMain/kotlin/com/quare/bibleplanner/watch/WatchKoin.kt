package com.quare.bibleplanner.watch

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.ObserveTesterUserProperty
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.watch.domain.startup.InitializeWatchContent
import com.quare.bibleplanner.watch.di.createWatchReportingModule
import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import com.quare.bibleplanner.watch.phone.PairedIphone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi

/*
 * Why: Koin starts only once per process, so a second call is ignored. Without its Firebase file the app gives no
 * services: no function that needs an App Check token answers it, and no event nor error is sent.
 */
@OptIn(ExperimentalNativeApi::class)
fun initializeKoinForWatch(firebaseServices: WatchFirebaseServices?) {
    if (KoinPlatform.getKoinOrNull() != null) return
    // Why: an exception that reaches Swift ends the app with nothing in the log.
    try {
        val koin = startKoin {
            modules(
                watchModules + watchPlatformModule + listOfNotNull(firebaseServices?.let(::createWatchReportingModule)),
            )
        }.koin
        // Why: before anything runs, so what fails from here on is reported.
        koin.get<CrashReporter>().configure(isDebug = Platform.isDebugBinary || firebaseServices == null)
        koin.get<PairedIphone>().start()
        val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        koin.get<InitializeWatchContent>()(coroutineScope)
        val observeTesterUserProperty = koin.get<ObserveTesterUserProperty>()
        coroutineScope.launch { observeTesterUserProperty() }
    } catch (e: Exception) {
        Logger.e(e) { "Failed to initialize Koin" }
    }
}

/*
 * Why: called from Swift, after Koin starts, only by a Debug build of the watch app launched with
 * `-TestAccount free|pro` (docs/getting-started.md), so whoever tests the watch starts it signed in with no tap and no
 * phone. KeepWatchAccount then saves the session as connected, as it does one a phone approved.
 */
fun signInToTestAccountAtLaunch(accountName: String) {
    val koin = KoinPlatform.getKoinOrNull() ?: return
    // Why: an exception that reaches Swift ends the app with nothing in the log.
    try {
        koin.get<SignInToTestAccountAtLaunch>()(accountName)
    } catch (e: Exception) {
        Logger.e(e) { "Failed to sign in to the test account at launch" }
    }
}
