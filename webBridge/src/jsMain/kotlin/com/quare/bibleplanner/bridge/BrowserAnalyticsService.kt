package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import kotlinx.coroutines.await
import kotlin.js.Promise

// Why: the web's Analytics SDK lives in the React page.
internal class BrowserAnalyticsService(
    private val logPageEvent: (String, dynamic) -> Unit,
    private val setPageUserProperty: (String, String?) -> Unit,
    private val getPageAppInstanceId: () -> Promise<String?>,
) : AnalyticsService {
    override fun setUserProperty(
        name: String,
        value: String?,
    ) {
        setPageUserProperty(name, value)
    }

    override fun logEvent(
        name: String,
        params: Map<String, Any>,
    ) {
        logPageEvent(name, params.toJsObject())
    }

    override suspend fun getAppInstanceId(): String? = getPageAppInstanceId().await()

    private fun Map<String, Any>.toJsObject(): dynamic {
        val jsObject: dynamic = js("({})")
        /*
         * Why: as the other services send them, numbers stay numbers and the rest (a Boolean, an enum) goes as its
         * text. A Long is an object in JavaScript, which Analytics would drop, and every GA4 number is a double anyway.
         */
        forEach { (key, value) ->
            jsObject[key] = when (value) {
                is Long -> value.toDouble()
                is Number -> value
                else -> value.toString()
            }
        }
        return jsObject
    }
}
