package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.measurementprotocol.MeasurementProtocolConfig
import com.quare.bibleplanner.core.provider.measurementprotocol.di.createMeasurementProtocolAnalyticsService
import com.quare.bibleplanner.windows.bridge.reporting.HideHomeFolder
import com.quare.bibleplanner.windows.bridge.reporting.ReportingConfig
import com.quare.bibleplanner.windows.bridge.reporting.SentryCrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: a development build keeps the shared silent services, so nobody's testing reaches the reports.
internal fun createWindowsReportingModule(isDevelopment: Boolean): Module = module {
    if (isDevelopment) return@module
    val config = ReportingConfig.read()
    val measurementProtocolConfig = MeasurementProtocolConfig(
        measurementId = config.measurementId,
        apiSecret = config.apiSecret,
        platform = "windows",
    )
    // Why: a build without the GA4 keys keeps the shared silent service, instead of a queue of events nobody sends.
    if (measurementProtocolConfig.isComplete) {
        single<AnalyticsService> {
            createMeasurementProtocolAnalyticsService(
                config = measurementProtocolConfig,
                dataStore = get(),
                httpClient = get(),
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
                isOnline = null,
            )
        }
    }
    single<CrashReporter> {
        SentryCrashReporter(
            config = config,
            hideHomeFolder = HideHomeFolder(System.getProperty("user.home").orEmpty()),
        )
    }
}
