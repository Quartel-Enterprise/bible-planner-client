package com.quare.bibleplanner.core.provider.appcheck

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.utils.suspendRunCatching

// Why: the web gets its token from the page's Firebase SDK; a failure there leaves the token out, the request goes on.
class CallbackAppCheckTokenProvider(
    private val fetchToken: suspend () -> String?,
) : AppCheckTokenProvider {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun getToken(): String? = suspendRunCatching { fetchToken() }
        .onFailure { failure -> logger.w(failure) { "No App Check token" } }
        .getOrNull()

    private companion object {
        const val LOG_TAG = "AppCheck"
    }
}
