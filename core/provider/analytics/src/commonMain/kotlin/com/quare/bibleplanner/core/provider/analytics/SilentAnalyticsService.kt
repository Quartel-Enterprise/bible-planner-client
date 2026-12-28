package com.quare.bibleplanner.core.provider.analytics

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService

/*
 * Why: the web and the JVM (tests and tools only) don't ship Firebase, and the Mac and watch apps only send with a
 * GoogleService-Info.plist in their build, so their events go nowhere otherwise.
 */
object SilentAnalyticsService : AnalyticsService {
    override fun setUserProperty(
        name: String,
        value: String?,
    ) {}

    override fun logEvent(
        name: String,
        params: Map<String, Any>,
    ) {}

    override suspend fun getAppInstanceId(): String? = null
}
