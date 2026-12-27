package com.quare.bibleplanner.windows.bridge.reporting

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

internal class WindowsAnalyticsService(
    private val clock: Clock,
    sendEvent: SendAnalyticsEvent,
    scope: CoroutineScope,
) : AnalyticsService {
    private val session = AnalyticsSession(clock)

    // Why: a user property is set from the background while events are logged from the main thread.
    private val userProperties = MutableStateFlow<Map<String, String>>(emptyMap())

    // Why: one at a time, so GA4 gets the events in the order they happened.
    private val events = Channel<AnalyticsEvent>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (event in events) sendEvent(event)
        }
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
                sessionId = synchronized(session) { session.getId() },
                happenedAt = clock.now(),
            ),
        )
    }

    // Why: only Firebase's SDKs have one. RevenueCat asks for it to report the stores' revenue, which Windows doesn't use.
    override suspend fun getAppInstanceId(): String? = null
}
