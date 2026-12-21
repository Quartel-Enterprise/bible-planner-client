package com.quare.bibleplanner.core.network.data.utils

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import kotlinx.io.IOException

// Why: the message of the Error Ktor's browser engine throws when fetch rejects (offline, DNS, CORS).
private const val BROWSER_FETCH_FAILURE = "Fail to fetch"

/*
 * Why: on the web that failure is a kotlin.Error, which no `catch (e: Exception)` sees (suspendRunCatching's and
 * supabase-kt's included), so the coroutine dies and its screen loads forever. The other engines throw IOException.
 */
val FetchFailurePlugin = createClientPlugin("FetchFailure") {
    on(Send) { request ->
        try {
            proceed(request)
        } catch (error: Error) {
            if (error.message != BROWSER_FETCH_FAILURE) throw error
            throw IOException(BROWSER_FETCH_FAILURE, error)
        }
    }
}
