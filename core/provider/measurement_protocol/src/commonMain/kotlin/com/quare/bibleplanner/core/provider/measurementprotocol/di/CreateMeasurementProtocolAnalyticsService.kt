package com.quare.bibleplanner.core.provider.measurementprotocol.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.quare.bibleplanner.core.provider.measurementprotocol.AnalyticsInstallId
import com.quare.bibleplanner.core.provider.measurementprotocol.AnalyticsSession
import com.quare.bibleplanner.core.provider.measurementprotocol.MeasurementProtocolAnalyticsService
import com.quare.bibleplanner.core.provider.measurementprotocol.MeasurementProtocolConfig
import com.quare.bibleplanner.core.provider.measurementprotocol.MeasurementProtocolSendAnalyticsEvent
import com.quare.bibleplanner.core.provider.measurementprotocol.RetryingSendAnalyticsEvent
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

// Why: isOnline is given by an app that keeps the events that failed to send them later. Without it they are dropped.
fun createMeasurementProtocolAnalyticsService(
    config: MeasurementProtocolConfig,
    dataStore: DataStore<Preferences>,
    httpClient: HttpClient,
    scope: CoroutineScope,
    isOnline: Flow<Boolean>?,
): MeasurementProtocolAnalyticsService {
    require(config.isComplete) { "The measurement id or the API secret is missing" }
    val clock = Clock.System
    val sendEvent = MeasurementProtocolSendAnalyticsEvent(
        config = config,
        installId = AnalyticsInstallId(
            dataStore = dataStore,
            clock = clock,
            platform = config.platform,
        ),
        session = AnalyticsSession(
            dataStore = dataStore,
            platform = config.platform,
        ),
        httpClient = httpClient,
    )
    return MeasurementProtocolAnalyticsService(
        clock = clock,
        sendEvent = isOnline?.let {
            RetryingSendAnalyticsEvent(
                sendEvent = sendEvent,
                clock = clock,
                isOnline = isOnline,
            )
        } ?: sendEvent,
        scope = scope,
    )
}
