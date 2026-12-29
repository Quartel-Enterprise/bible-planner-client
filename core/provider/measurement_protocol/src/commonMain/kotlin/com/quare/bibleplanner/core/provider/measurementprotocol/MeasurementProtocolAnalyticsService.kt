package com.quare.bibleplanner.core.provider.measurementprotocol

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class MeasurementProtocolAnalyticsService internal constructor(
    private val clock: Clock,
    sendEvent: SendAnalyticsEvent,
    scope: CoroutineScope,
) : AnalyticsService {
    // Why: a user property is set from the background while events are logged from the main thread.
    private val userProperties = MutableStateFlow<Map<String, String>>(emptyMap())

    // Why: one at a time, so GA4 gets the events in the order they happened.
    private val events = Channel<AnalyticsEvent>(Channel.UNLIMITED)

    private val sending: Job = scope.launch {
        for (event in events) sendEvent(event)
    }

    // Why: the process ends right after the window closes, and would take the events still waiting with it.
    suspend fun finish() {
        events.close()
        sending.join()
    }

    override fun setUserProperty(
        name: String,
        value: String?,
    ) {
        userProperties.update { properties -> if (value == null) properties - name else properties + (name to value) }
    }

    override fun logEvent(
        name: String,
        params: Map<String, Any>,
    ) {
        events.trySend(
            AnalyticsEvent(
                name = name,
                params = params,
                userProperties = userProperties.value,
                happenedAt = clock.now(),
            ),
        )
    }

    // Why: only Firebase's SDKs have one. RevenueCat asks for it to report the stores' revenue, which no app here sells through.
    override suspend fun getAppInstanceId(): String? = null
}
