package com.quare.bibleplanner.watch.di

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.measurementprotocol.MeasurementProtocolConfig
import com.quare.bibleplanner.core.provider.measurementprotocol.di.createMeasurementProtocolAnalyticsService
import com.quare.bibleplanner.watch.WatchFirebaseServices
import com.quare.bibleplanner.watch.generated.WatchBuildKonfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
import software.quare.connectivity.NetworkConnectivityObserver

/*
 * Why: takes the place of watchPlatformModule's silent services. The events don't go through Firebase, which has no
 * Analytics for watchOS, but wait for it all the same, so a checkout without the watch's file sends nothing.
 */
internal fun createWatchReportingModule(firebaseServices: WatchFirebaseServices): Module = module {
    single<AppCheckTokenProvider> { firebaseServices.appCheckTokenProvider }
    single<CrashReporter> { firebaseServices.crashReporter }
    val config = MeasurementProtocolConfig(
        measurementId = WatchBuildKonfig.GA_MEASUREMENT_ID,
        apiSecret = WatchBuildKonfig.GA_MEASUREMENT_API_SECRET,
        platform = "watchos",
    )
    if (config.isComplete) {
        single<AnalyticsService> {
            createMeasurementProtocolAnalyticsService(
                config = config,
                dataStore = get(),
                httpClient = get(),
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                isOnline = get<NetworkConnectivityObserver>().observe(),
            )
        }
    }
}
