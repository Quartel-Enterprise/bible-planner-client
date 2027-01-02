package com.quare.bibleplanner.core.provider.supabase.session

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.isTemporaryHttpFailure
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.discardRemaining
import io.ktor.http.encodedPath
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow

private const val PLUGIN_NAME = "TemporaryRefreshFailure"
private const val TOKEN_PATH_SUFFIX = "/auth/v1/token"
private const val GRANT_TYPE_PARAMETER = "grant_type"
private const val REFRESH_TOKEN_GRANT = "refresh_token"
private const val RETRY_MESSAGE = "Couldn't renew the session for now; it is kept and the renewal is retried"

/*
 * Why: supabase-kt (3.9.0) clears the session on a renewal answered with any status outside a short list of server
 * errors, so a rate limit (429) or a database that times out (544) signed the person out. Thrown as a failed request,
 * the renewal is retried with the session kept. The other 4xx still reach supabase-kt, since they are the server
 * refusing the token. Check on a version bump whether the library does this itself.
 */
internal val TemporaryRefreshFailurePlugin: ClientPlugin<Unit> = createClientPlugin(PLUGIN_NAME) {
    val logger = Logger.withTag(PLUGIN_NAME)
    val isOutageReported = MutableStateFlow(false)
    on(Send) { request ->
        val call = proceed(request)
        if (!request.isSessionRenewal()) return@on call
        val statusCode = call.response.status.value
        if (!isTemporaryHttpFailure(statusCode)) {
            isOutageReported.value = false
            return@on call
        }
        // Why: Ktor only closes the calls it returns, so this one would hold its connection's resources.
        try {
            call.response.discardRemaining()
        } finally {
            call.cancel()
        }
        val failure = TemporaryRefreshFailureException(statusCode)
        // Why: every error becomes a Crashlytics report and the renewal is retried every few seconds, so one per outage.
        if (isOutageReported.compareAndSet(
                expect = false,
                update = true,
            )
        ) {
            logger.e(failure) { RETRY_MESSAGE }
        } else {
            logger.w(failure) { RETRY_MESSAGE }
        }
        throw failure
    }
}

private fun HttpRequestBuilder.isSessionRenewal(): Boolean =
    url.encodedPath.endsWith(TOKEN_PATH_SUFFIX) && url.parameters[GRANT_TYPE_PARAMETER] == REFRESH_TOKEN_GRANT
