package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import com.quare.bibleplanner.core.utils.getCauses
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.Url
import kotlinx.io.IOException
import kotlin.time.TimeSource

private const val PLUGIN_NAME = "ConnectionOutcome"
private const val UNAUTHORIZED_STATUS = 401
private val databasePathPrefixes = listOf("/rest/", "/auth/")

/*
 * Why: every Supabase call goes through the one client, so this is where an outage shows whoever made the request.
 * Storage answers from its CDN and the edge functions answer 401 while the database and the login service are down, so
 * neither says the server is back. An AI function takes its time on a good day too, which says nothing of the network.
 */
internal fun createConnectionOutcomePlugin(recorder: ConnectionOutcomeRecorder): ClientPlugin<Unit> =
    createClientPlugin(PLUGIN_NAME) {
        on(Send) { request ->
            val start = TimeSource.Monotonic.markNow()
            try {
                proceed(request).also { call ->
                    val status = call.response.status.value
                    when {
                        isServerTrouble(
                            url = call.request.url,
                            status = status,
                        ) -> recorder.recordServerTrouble()

                        isProofOfHealth(
                            url = call.request.url,
                            status = status,
                        ) -> recorder.recordAnswer(start.elapsedNow())

                        else -> recorder.recordReached()
                    }
                }
            } catch (error: Throwable) {
                when {
                    error.isWrongClockFailure() -> recorder.recordWrongClock()
                    error.isMissingAnswer() -> recorder.recordNoAnswer()
                }
                throw error
            }
        }
    }

private fun isProofOfHealth(
    url: Url,
    status: Int,
): Boolean = status != UNAUTHORIZED_STATUS && databasePathPrefixes.any(url.encodedPath::startsWith)

// Why: the timeout cancels the request, so it may arrive inside a cancellation; a request the app gave up on does not.
private fun Throwable.isMissingAnswer(): Boolean = getCauses()
    .any { it is HttpRequestTimeoutException || it is IOException }
