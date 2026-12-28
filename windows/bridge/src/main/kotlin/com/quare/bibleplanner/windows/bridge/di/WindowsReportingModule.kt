package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.windows.bridge.reporting.AnalyticsInstallId
import com.quare.bibleplanner.windows.bridge.reporting.AnalyticsSession
import com.quare.bibleplanner.windows.bridge.reporting.HideHomeFolder
import com.quare.bibleplanner.windows.bridge.reporting.MeasurementProtocolSendAnalyticsEvent
import com.quare.bibleplanner.windows.bridge.reporting.ReportingConfig
import com.quare.bibleplanner.windows.bridge.reporting.SentryCrashReporter
import com.quare.bibleplanner.windows.bridge.reporting.WindowsAnalyticsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Clock

// Why: a development build keeps the shared silent services, so nobody's testing reaches the reports.
internal fun createWindowsReportingModule(isDevelopment: Boolean): Module = module {
    if (isDevelopment) return@module
    val config = ReportingConfig.read()
    // Why: a build without the GA4 keys keeps the shared silent service, instead of a queue of events nobody sends.
    if (config.measurementId.isNotBlank() && config.apiSecret.isNotBlank()) {
        single<AnalyticsService> {
            WindowsAnalyticsService(
                clock = Clock.System,
                sendEvent = MeasurementProtocolSendAnalyticsEvent(
                    config = config,
                    installId = AnalyticsInstallId(
                        dataStore = get(),
                        clock = Clock.System,
                    ),
                    session = AnalyticsSession(get()),
                    httpClient = get(),
                ),
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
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
