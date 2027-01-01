package com.quare.bibleplanner.core.provider.analytics

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService

/*
 * Why: the JVM (tests and tools only) doesn't ship Firebase, the Mac and watch apps only send with a
 * GoogleService-Info.plist in their build, and the web's bridge binds the page's Analytics over it, so events go
 * nowhere otherwise.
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
