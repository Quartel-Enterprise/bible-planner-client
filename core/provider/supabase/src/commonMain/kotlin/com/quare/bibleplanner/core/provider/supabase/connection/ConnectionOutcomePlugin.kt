package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.Url
import kotlinx.io.IOException

private const val PLUGIN_NAME = "ConnectionOutcome"
private const val UNAUTHORIZED_STATUS = 401
private const val STORAGE_PATH_PREFIX = "/storage/"
private const val MAX_CAUSES = 5

/*
 * Why: every Supabase call goes through the one client, so this is where an outage shows whoever made the request.
 * Storage answers from its CDN and the edge functions answer 401 while the database and the login service are down, so
 * neither says the server is back.
 */
internal fun createConnectionOutcomePlugin(recorder: ConnectionOutcomeRecorder): ClientPlugin<Unit> =
    createClientPlugin(PLUGIN_NAME) {
        on(Send) { request ->
            try {
                proceed(request).also { call ->
                    val status = call.response.status.value
                    when {
                        isServerTroubleStatus(status) -> recorder.recordServerTrouble()
                        isProofOfHealth(url = call.request.url, status = status) -> recorder.recordAnswer()
                    }
                }
            } catch (error: Throwable) {
                if (error.isMissingAnswer()) recorder.recordNoAnswer()
                throw error
            }
        }
    }

private fun isProofOfHealth(
    url: Url,
    status: Int,
): Boolean = status != UNAUTHORIZED_STATUS && !url.encodedPath.startsWith(STORAGE_PATH_PREFIX)

// Why: the timeout cancels the request, so it may arrive inside a cancellation; a request the app gave up on does not.
private fun Throwable.isMissingAnswer(): Boolean = generateSequence(this) { it.cause }
    .take(MAX_CAUSES)
    .any { it is HttpRequestTimeoutException || it is IOException }
