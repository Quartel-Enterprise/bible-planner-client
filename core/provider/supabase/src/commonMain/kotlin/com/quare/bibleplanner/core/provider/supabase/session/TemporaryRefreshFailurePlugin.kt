package com.quare.bibleplanner.core.provider.supabase.session

import co.touchlab.kermit.Logger
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.discardRemaining
import io.ktor.http.encodedPath
import kotlinx.coroutines.cancel

private const val PLUGIN_NAME = "TemporaryRefreshFailure"
private const val TOKEN_PATH_SUFFIX = "/auth/v1/token"
private const val GRANT_TYPE_PARAMETER = "grant_type"
private const val REFRESH_TOKEN_GRANT = "refresh_token"

/*
 * Why: supabase-kt clears the session on a renewal answered with any status outside a short list of server errors, so a
 * rate limit (429) or a database that times out (544) signed the person out. Thrown as a failed request, the renewal is
 * retried with the session kept, and it is logged here since supabase-kt only logs a failed request for debugging. The
 * other 4xx still reach supabase-kt, since they are the server refusing the token.
 */
internal val TemporaryRefreshFailurePlugin: ClientPlugin<Unit> = createClientPlugin(PLUGIN_NAME) {
    val logger = Logger.withTag(PLUGIN_NAME)
    on(Send) { request ->
        val call = proceed(request)
        val statusCode = call.response.status.value
        if (request.isSessionRenewal() && isTemporaryRefreshFailure(statusCode)) {
            // Why: Ktor only closes the calls it returns, so this one would hold its connection's resources.
            try {
                call.response.discardRemaining()
            } finally {
                call.cancel()
            }
            val failure = TemporaryRefreshFailureException(statusCode)
            logger.e(failure) { "Couldn't renew the session for now (status code $statusCode); it is kept and retried" }
            throw failure
        }
        call
    }
}

private fun HttpRequestBuilder.isSessionRenewal(): Boolean =
    url.encodedPath.endsWith(TOKEN_PATH_SUFFIX) && url.parameters[GRANT_TYPE_PARAMETER] == REFRESH_TOKEN_GRANT
