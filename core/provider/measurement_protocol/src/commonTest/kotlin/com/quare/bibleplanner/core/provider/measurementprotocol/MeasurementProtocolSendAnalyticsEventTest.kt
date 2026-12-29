package com.quare.bibleplanner.core.provider.measurementprotocol

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class MeasurementProtocolSendAnalyticsEventTest {
    private val timeout = 10.seconds
    private val event = AnalyticsEvent(
        name = "chapter_read",
        params = emptyMap(),
        userProperties = emptyMap(),
        happenedAt = Instant.fromEpochMilliseconds(1_700_000_123_456),
    )
    private val requests = mutableListOf<HttpRequestData>()
    private val bodies = mutableListOf<JsonObject>()
    private val logWriter = RecordingLogWriter()
    private val originalLogWriters = Logger.config.logWriterList
    private lateinit var installId: AnalyticsInstallId
    private lateinit var sendEvent: MeasurementProtocolSendAnalyticsEvent

    @AfterTest
    fun tearDown() {
        Logger.setLogWriters(originalLogWriters)
    }

    @Test
    fun `GIVEN both keys WHEN sending an event THEN posts JSON to GA4 with them in the query`() = runTest {
        // Given
        prepareScenario()

        // When
        sendEvent(event)

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("https://www.google-analytics.com/mp/collect", request.url.toString().substringBefore('?'))
        assertEquals(MEASUREMENT_ID, request.url.parameters["measurement_id"])
        assertEquals(API_SECRET, request.url.parameters["api_secret"])
        assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
    }

    @Test
    fun `GIVEN an event WHEN sending it THEN the body has the install id and when it happened`() = runTest {
        // Given
        prepareScenario()

        // When
        sendEvent(event)

        // Then
        val body = bodies.single()
        assertEquals(JsonPrimitive(installId.load()), body["client_id"])
        assertEquals(
            1_700_000_123_456_000,
            body
                .getValue("timestamp_micros")
                .jsonPrimitive.content
                .toLong(),
        )
    }

    @Test
    fun `GIVEN user properties WHEN sending an event THEN each goes in a value beside the platform`() = runTest {
        // Given
        prepareScenario()

        // When
        sendEvent(event.copy(userProperties = mapOf("plan" to "pro")))

        // Then
        assertEquals(
            Json.parseToJsonElement("""{"plan":{"value":"pro"},"platform":{"value":"windows"}}"""),
            bodies.single()["user_properties"],
        )
    }

    @Test
    fun `GIVEN the config of a watch WHEN sending an event THEN its platform is the one of the config`() = runTest {
        // Given
        prepareScenario(platform = "watchos")

        // When
        sendEvent(event)

        // Then
        assertEquals(
            Json.parseToJsonElement("""{"platform":{"value":"watchos"}}"""),
            bodies.single()["user_properties"],
        )
    }

    @Test
    fun `GIVEN a network WHEN sending an event THEN answers that it went out`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Sent, result)
    }

    @Test
    fun `GIVEN a server that answers with an error WHEN sending an event THEN answers that it went out`() = runTest {
        // Given
        prepareScenario(answers = listOf(ServerAnswer.Refuse))

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Sent, result)
    }

    @Test
    fun `GIVEN no network WHEN sending an event THEN answers that it did not go out`() = runTest {
        // Given
        prepareScenario(answers = listOf(ServerAnswer.Fail))

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Unreachable, result)
    }

    @Test
    fun `GIVEN a request that never answers WHEN sending an event THEN answers that it did not go out`() = runTest {
        // Given
        prepareScenario(answers = listOf(ServerAnswer.Hang))

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Unreachable, result)
    }

    @Test
    fun `GIVEN params of several types WHEN sending an event THEN numbers stay numbers and the rest is text`() =
        runTest {
            // Given
            prepareScenario()

            // When
            sendEvent(
                event.copy(
                    params = mapOf(
                        "count" to 3,
                        "ratio" to 0.5,
                        "book" to "GEN",
                        "is_read" to true,
                    ),
                ),
            )

            // Then
            assertEquals(JsonPrimitive("chapter_read"), getLastEvent()["name"])
            val params = getLastParams()
            assertEquals("3", params["count"].toString())
            assertEquals("0.5", params["ratio"].toString())
            assertEquals(JsonPrimitive("GEN"), params["book"])
            assertEquals(JsonPrimitive("true"), params["is_read"])
        }

    @Test
    fun `GIVEN texts around the limit WHEN sending an event THEN only what passes 100 characters is cut`() = runTest {
        // Given
        prepareScenario()

        // When
        sendEvent(
            event.copy(
                params = mapOf(
                    "whole" to "a".repeat(100),
                    "cut" to "b".repeat(101),
                ),
            ),
        )

        // Then
        val params = getLastParams()
        assertEquals(JsonPrimitive("a".repeat(100)), params["whole"])
        assertEquals(JsonPrimitive("b".repeat(100)), params["cut"])
    }

    @Test
    fun `GIVEN an event WHEN sending it THEN the params have the session and a positive engagement time`() = runTest {
        // Given
        prepareScenario()

        // When
        sendEvent(event)

        // Then
        val params = getLastParams()
        assertEquals("1700000123", params.getValue("session_id").jsonPrimitive.content)
        assertTrue(
            params
                .getValue("engagement_time_msec")
                .jsonPrimitive.content
                .toLong() > 0,
        )
    }

    @Test
    fun `GIVEN an event that failed for the network WHEN sending the next THEN it goes`() = runTest {
        // Given
        prepareScenario(answers = listOf(ServerAnswer.Fail, ServerAnswer.Accept))
        sendEvent(event.copy(name = "offline"))

        // When
        sendEvent(event.copy(name = "online"))

        // Then
        assertEquals(2, requests.size)
        assertEquals(JsonPrimitive("online"), getLastEvent()["name"])
    }

    @Test
    fun `GIVEN a network failure that names the address WHEN sending THEN the log is no error and has no secret`() =
        runTest {
            // Given
            prepareScenario(answers = listOf(ServerAnswer.Fail))

            // When
            sendEvent(event)

            // Then
            val log = logWriter.logs.single()
            assertTrue(log.severity < Severity.Error, "The severity is ${log.severity}")
            assertFalse(API_SECRET in log.text, "The log is '${log.text}'")
        }

    @Test
    fun `GIVEN a request that never answers WHEN sending THEN gives up after 10 seconds and the next event goes`() =
        runTest {
            // Given
            prepareScenario(answers = listOf(ServerAnswer.Hang, ServerAnswer.Accept))

            // When
            sendEvent(event.copy(name = "stuck"))
            val givenUpAt = currentTime
            sendEvent(event.copy(name = "next"))

            // Then
            assertEquals(timeout.inWholeMilliseconds, givenUpAt)
            assertEquals(JsonPrimitive("next"), getLastEvent()["name"])
            assertTrue(logWriter.logs.none { log -> log.severity >= Severity.Error })
        }

    @Test
    fun `GIVEN a request under way WHEN its coroutine is cancelled THEN the cancellation goes through`() = runTest {
        // Given
        prepareScenario(answers = listOf(ServerAnswer.Hang))
        var hasGoneOn = false
        val job = launch {
            sendEvent(event)
            hasGoneOn = true
        }
        runCurrent()

        // When
        job.cancelAndJoin()

        // Then
        assertEquals(1, requests.size)
        assertFalse(hasGoneOn)
    }

    @Test
    fun `GIVEN a storage that fails WHEN sending an event THEN it fails without a request`() = runTest {
        // Given
        prepareScenario(dataStore = FailingPreferencesDataStore())

        // When
        val result = sendEvent(event)

        // Then
        assertEquals(SendAnalyticsEventResult.Failed, result)
        assertEquals(emptyList(), requests)
        assertTrue(logWriter.logs.none { log -> log.severity >= Severity.Error })
    }

    private fun getLastEvent(): JsonObject = bodies
        .last()
        .getValue("events")
        .jsonArray
        .single()
        .jsonObject

    private fun getLastParams(): JsonObject = getLastEvent().getValue("params").jsonObject

    private fun TestScope.prepareScenario(
        answers: List<ServerAnswer> = listOf(ServerAnswer.Accept),
        platform: String = "windows",
        dataStore: DataStore<Preferences> = InMemoryPreferencesDataStore(),
    ) {
        Logger.setLogWriters(logWriter)
        installId = AnalyticsInstallId(
            platform = platform,
            dataStore = dataStore,
            clock = FakeClock(event.happenedAt),
        )
        val remainingAnswers = ArrayDeque(answers)
        val engine = MockEngine(
            MockEngineConfig().apply {
                // Why: on another thread the virtual clock would reach the timeout before the answer.
                dispatcher = StandardTestDispatcher(testScheduler)
                addHandler { request ->
                    requests += request
                    when (remainingAnswers.removeFirst()) {
                        ServerAnswer.Fail -> throw IOException("No route to ${request.url}")

                        ServerAnswer.Hang -> awaitCancellation()

                        ServerAnswer.Refuse -> respond(
                            content = "",
                            status = HttpStatusCode.InternalServerError,
                        )

                        ServerAnswer.Accept -> {
                            bodies += Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                            respond(
                                content = "",
                                status = HttpStatusCode.NoContent,
                            )
                        }
                    }
                }
            },
        )
        sendEvent = MeasurementProtocolSendAnalyticsEvent(
            config = MeasurementProtocolConfig(
                measurementId = MEASUREMENT_ID,
                apiSecret = API_SECRET,
                platform = platform,
            ),
            installId = installId,
            session = AnalyticsSession(
                platform = platform,
                dataStore = dataStore,
            ),
            httpClient = HttpClient(engine) {
                // Why: as the app's shared client does.
                install(HttpTimeout) {
                    requestTimeoutMillis = timeout.inWholeMilliseconds
                }
            },
        )
    }

    private companion object {
        const val MEASUREMENT_ID = "G-TEST"
        const val API_SECRET = "very-secret"
    }
}

private class RecordingLogWriter : LogWriter() {
    val logs = mutableListOf<RecordedLog>()

    override fun log(
        severity: Severity,
        message: String,
        tag: String,
        throwable: Throwable?,
    ) {
        logs += RecordedLog(
            severity = severity,
            text = "$message ${throwable?.stackTraceToString().orEmpty()}",
        )
    }
}

private class FailingPreferencesDataStore : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow { throw IOException("No space left") }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        throw IOException("No space left")
}
