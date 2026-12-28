package com.quare.bibleplanner.core.provider.measurementprotocol

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Instant

// Why: Firebase Analytics has no SDK for Windows nor watchOS, so their events go to GA4 by its own HTTP address.
internal class MeasurementProtocolSendAnalyticsEvent(
    private val config: MeasurementProtocolConfig,
    private val installId: AnalyticsInstallId,
    private val session: AnalyticsSession,
    private val httpClient: HttpClient,
) : SendAnalyticsEvent {
    private val logger = Logger.withTag("Analytics")
    private val epoch: Instant = Instant.fromEpochSeconds(0)

    override suspend fun invoke(event: AnalyticsEvent): SendAnalyticsEventResult {
        val payload = suspendRunCatching {
            event.toPayload(
                clientId = installId.load(),
                sessionId = session.loadIdFor(event.happenedAt),
            )
        }.onFailure { failure -> event.logNotSent(failure) }
            .getOrElse { return SendAnalyticsEventResult.Failed }
        return suspendRunCatching {
            // Why: the shared client gives up on a request after 10 seconds, so a stuck one never holds the next events.
            httpClient.post(COLLECT_URL) {
                parameter("measurement_id", config.measurementId)
                parameter("api_secret", config.apiSecret)
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            logger.d { "Sent the event ${event.name}" }
        }.onFailure { failure -> event.logNotSent(failure) }
            .fold(
                onSuccess = { SendAnalyticsEventResult.Sent },
                onFailure = { SendAnalyticsEventResult.Unreachable },
            )
    }

    /*
     * Why: only the kind of failure, whose text could repeat the address and its secret. Never as an error, which would
     * send a crash report for every event of a device that is offline.
     */
    private fun AnalyticsEvent.logNotSent(failure: Throwable) {
        logger.w { "The event $name wasn't sent: ${failure::class.simpleName}" }
    }

    private fun AnalyticsEvent.toPayload(
        clientId: String,
        sessionId: Long,
    ): JsonObject = buildJsonObject {
        put("client_id", clientId)
        put("timestamp_micros", (happenedAt - epoch).inWholeMicroseconds)
        putJsonObject("user_properties") {
            (userProperties + (PLATFORM_PROPERTY to config.platform)).forEach { (name, value) ->
                putJsonObject(name) { put("value", value) }
            }
        }
        putJsonArray("events") {
            addJsonObject {
                put("name", name)
                putJsonObject("params") {
                    params.forEach { (key, value) ->
                        if (value is Number) {
                            put(key, value)
                        } else {
                            put(key, value.toString().take(MAX_VALUE_LENGTH))
                        }
                    }
                    put("session_id", sessionId)
                    // Why: GA4 counts someone as active only with some time on the event, which nothing here measures.
                    put("engagement_time_msec", 1)
                }
            }
        }
    }

    private companion object {
        const val COLLECT_URL = "https://www.google-analytics.com/mp/collect"
        const val PLATFORM_PROPERTY = "platform"

        // Why: GA4's limit, past which it drops the whole parameter.
        const val MAX_VALUE_LENGTH = 100
    }
}
