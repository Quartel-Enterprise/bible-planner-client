package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.model.NetworkProbeResult
import com.quare.bibleplanner.core.connection.domain.usecase.ProbeNetwork
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/*
 * Why: the site is served by another company than the database, so an outage of ours never takes it down: what it
 * answers is about the person's network alone. The file is a few bytes, and any status proves the network reaches it.
 */
internal class SiteNetworkProbe(
    private val httpClient: HttpClient,
    private val timeSource: TimeSource,
) : ProbeNetwork {
    private val timeout: Duration = 5.seconds
    private val slowAnswer: Duration = 3.seconds

    override suspend fun invoke(): NetworkProbeResult {
        val start = timeSource.markNow()
        val answer = suspendRunCatching {
            httpClient.get(PROBE_URL) {
                // Why: the app's JSON default makes the browser ask the site for permission first, which it refuses.
                contentType(ContentType.Text.Plain)
                timeout { requestTimeoutMillis = timeout.inWholeMilliseconds }
            }
        }
        return when {
            answer.isFailure -> NetworkProbeResult.UNREACHABLE
            start.elapsedNow() >= slowAnswer -> NetworkProbeResult.SLOW
            else -> NetworkProbeResult.GOOD
        }
    }

    private companion object {
        const val PROBE_URL = "https://bibleplanner.app/robots.txt"
    }
}
