package com.quare.bibleplanner.core.network.data.utils

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import kotlinx.io.IOException

class FetchFailureConfig {
    internal var isFailedRequest: (Error) -> Boolean = ::isTransportFailure
}

/*
 * Why: on the web a failed fetch is a kotlin.Error, which no `catch (e: Exception)` sees (suspendRunCatching's and
 * supabase-kt's included), so the coroutine dies and its screen loads forever. The other engines throw IOException.
 */
val FetchFailurePlugin = createClientPlugin("FetchFailure", ::FetchFailureConfig) {
    val isFailedRequest = pluginConfig.isFailedRequest
    on(Send) { request ->
        try {
            proceed(request)
        } catch (error: Error) {
            if (!isFailedRequest(error)) throw error
            throw IOException(error.message, error)
        }
    }
}
