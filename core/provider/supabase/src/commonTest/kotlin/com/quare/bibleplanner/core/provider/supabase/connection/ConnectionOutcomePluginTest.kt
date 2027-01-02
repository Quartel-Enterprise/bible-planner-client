package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration

private const val ANSWER = "answer"
private const val SERVER_TROUBLE = "server_trouble"
private const val NO_ANSWER = "no_answer"

internal class ConnectionOutcomePluginTest {
    private val outcomes = mutableListOf<String>()
    private lateinit var client: HttpClient

    @AfterTest
    fun tearDown() {
        client.close()
    }

    @Test
    fun `GIVEN a server in trouble WHEN it answers an error THEN records the trouble each time`() = runTest {
        listOf(500, 503, 504, 544, 429).forEach { status ->
            // Given
            outcomes.clear()
            prepareScenario {
                respond(
                    content = "",
                    status = HttpStatusCode.fromValue(status),
                )
            }

            // When
            client.get(REST_URL)

            // Then
            assertEquals(
                expected = listOf(SERVER_TROUBLE),
                actual = outcomes,
                message = "status $status",
            )
        }
    }

    @Test
    fun `GIVEN a person who asked a function too much WHEN it refuses THEN records nothing`() = runTest {
        // Given
        prepareScenario {
            respond(
                content = "",
                status = HttpStatusCode.TooManyRequests,
            )
        }

        // When
        client.get(FUNCTION_URL)

        // Then
        assertEquals(emptyList(), outcomes)
    }

    @Test
    fun `GIVEN a healthy server WHEN it answers THEN records the answer`() = runTest {
        listOf(200, 400, 404).forEach { status ->
            // Given
            outcomes.clear()
            prepareScenario {
                respond(
                    content = "",
                    status = HttpStatusCode.fromValue(status),
                )
            }

            // When
            client.get(REST_URL)

            // Then
            assertEquals(
                expected = listOf(ANSWER),
                actual = outcomes,
                message = "status $status",
            )
        }
    }

    @Test
    fun `GIVEN answers that prove nothing WHEN they arrive THEN records nothing`() = runTest {
        // Given
        prepareScenario { request ->
            val isStorage = request.url.encodedPath.startsWith("/storage/")
            respond(
                content = "",
                status = if (isStorage) HttpStatusCode.OK else HttpStatusCode.Unauthorized,
            )
        }

        // When
        client.get(STORAGE_URL)
        client.get(FUNCTION_URL)

        // Then
        assertEquals(emptyList(), outcomes)
    }

    @Test
    fun `GIVEN a broken connection WHEN requesting THEN records that nobody answered`() = runTest {
        // Given
        prepareScenario { throw IOException("reset") }

        // When
        assertFailsWith<IOException> { client.get(REST_URL) }

        // Then
        assertEquals(listOf(NO_ANSWER), outcomes)
    }

    @Test
    fun `GIVEN a server that hangs WHEN the request times out THEN records that nobody answered`() = runTest {
        // Given
        prepareScenario { awaitCancellation() }

        // When
        assertFailsWith<HttpRequestTimeoutException> { client.get(REST_URL) }

        // Then
        assertEquals(listOf(NO_ANSWER), outcomes)
    }

    @Test
    fun `GIVEN a request under way WHEN the app gives up on it THEN records nothing`() = runTest {
        // Given
        prepareScenario { awaitCancellation() }
        val request = launch { client.get(REST_URL) }
        runCurrent()

        // When
        request.cancelAndJoin()

        // Then
        assertEquals(emptyList(), outcomes)
    }

    private fun prepareScenario(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
        client = HttpClient(MockEngine(handler)) {
            install(createConnectionOutcomePlugin(RecordingConnectionOutcomeRecorder(outcomes)))
            install(HttpTimeout) { requestTimeoutMillis = 200 }
        }
    }

    private companion object {
        const val REST_URL = "https://project.example/rest/v1/chapter_reads"
        const val STORAGE_URL = "https://project.example/storage/v1/object/public/content/versions.json"
        const val FUNCTION_URL = "https://project.example/functions/v1/get-day-study-status"
    }
}

private class RecordingConnectionOutcomeRecorder(
    private val outcomes: MutableList<String>,
) : ConnectionOutcomeRecorder {
    override fun recordAnswer(duration: Duration) {
        outcomes += ANSWER
    }

    override fun recordReached() {
    }

    override fun recordServerTrouble() {
        outcomes += SERVER_TROUBLE
    }

    override fun recordNoAnswer() {
        outcomes += NO_ANSWER
    }

    override fun recordWrongClock() {
        outcomes += WRONG_CLOCK
    }

    private companion object {
        const val WRONG_CLOCK = "wrong_clock"
    }
}
