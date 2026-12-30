package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import com.quare.bibleplanner.core.provider.supabase.functions.AppCheckFetchedByCaller
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class WindowsAppCheckDataSourceImplTest {
    private val ticketAnswer = """{"ticket":"the.store.ticket"}"""
    private val tokenAnswer = """{"token":"real-token","expires_at":"2030-01-01T13:00:00.000Z"}"""
    private val anHourBeforeTheEnd = "Tue, 01 Jan 2030 12:00:00 GMT"
    private val requests = mutableListOf<HttpRequestData>()
    private lateinit var dataSource: WindowsAppCheckDataSourceImpl

    @Test
    fun `GIVEN the function WHEN fetching a ticket THEN posts the action to it`() = runTest {
        // Given
        prepareScenario(answer = ticketAnswer)

        // When
        dataSource.fetchTicket()

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/functions/v1/get-windows-app-check", request.url.encodedPath)
        assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
        assertEquals("""{"action":"ticket"}""", request.body.toByteArray().decodeToString())
    }

    @Test
    fun `GIVEN an answer with a ticket WHEN fetching a ticket THEN has it`() = runTest {
        // Given
        prepareScenario(answer = ticketAnswer)

        // When
        val ticket = dataSource.fetchTicket()

        // Then
        assertEquals("the.store.ticket", ticket)
    }

    @Test
    fun `GIVEN every other call waits for a token WHEN fetching a ticket THEN this one is marked not to`() = runTest {
        // Given
        prepareScenario(answer = ticketAnswer)

        // When
        dataSource.fetchTicket()

        // Then
        assertTrue(requests.single().attributes.contains(AppCheckFetchedByCaller))
    }

    @Test
    fun `GIVEN a server that refuses WHEN fetching a ticket THEN fails`() = runTest {
        // Given
        prepareScenario(
            answer = "{}",
            status = HttpStatusCode.Forbidden,
        )

        // When
        val result = runCatching { dataSource.fetchTicket() }

        // Then
        assertIs<RestException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a key WHEN exchanging it THEN posts it to the function`() = runTest {
        // Given
        prepareScenario(answer = tokenAnswer)

        // When
        dataSource.exchangeOrNull("the.store.key")

        // Then
        val request = requests.single()
        assertEquals("/functions/v1/get-windows-app-check", request.url.encodedPath)
        assertEquals(
            """{"action":"exchange","store_id_key":"the.store.key"}""",
            request.body.toByteArray().decodeToString(),
        )
    }

    @Test
    fun `GIVEN every other call waits for a token WHEN exchanging a key THEN this one is marked not to`() = runTest {
        // Given
        prepareScenario(answer = tokenAnswer)

        // When
        dataSource.exchangeOrNull("the.store.key")

        // Then
        assertTrue(requests.single().attributes.contains(AppCheckFetchedByCaller))
    }

    @Test
    fun `GIVEN a computer years away from the server time WHEN exchanging a key THEN the lifetime is the real one`() =
        runTest {
            // Given
            prepareScenario(
                answer = tokenAnswer,
                date = anHourBeforeTheEnd,
            )

            // When
            val token = dataSource.exchangeOrNull("the.store.key")

            // Then
            assertEquals(
                AppCheckToken(
                    token = "real-token",
                    lifetime = 1.hours,
                ),
                token,
            )
        }

    @Test
    fun `GIVEN an answer without the server time WHEN exchanging a key THEN counts from the clock of the computer`() =
        runTest {
            // Given
            val end = Clock.System.now() + 1.hours
            prepareScenario(answer = """{"token":"real-token","expires_at":"$end"}""")

            // When
            val token = dataSource.exchangeOrNull("the.store.key")

            // Then
            // The time the call itself takes is off the hour.
            val lifetime = assertNotNull(token).lifetime
            assertTrue(lifetime in 55.minutes..1.hours, "Lifetime: $lifetime")
        }

    @Test
    fun `GIVEN a key the Store does not vouch for WHEN exchanging it THEN there is no token`() = runTest {
        // Given
        prepareScenario(
            answer = """{"error":"refused","code":"STORE_APP_NOT_VERIFIED"}""",
            status = HttpStatusCode.Forbidden,
        )

        // When
        val token = dataSource.exchangeOrNull("the.store.key")

        // Then
        assertNull(token)
    }

    @Test
    fun `GIVEN a refusal that is not about the key WHEN exchanging it THEN fails instead of taking it as refused`() =
        runTest {
            // Given
            prepareScenario(
                answer = """{"error":"blocked"}""",
                status = HttpStatusCode.Forbidden,
            )

            // When
            val result = runCatching { dataSource.exchangeOrNull("the.store.key") }

            // Then
            assertEquals(403, assertIs<RestException>(result.exceptionOrNull()).statusCode)
        }

    @Test
    fun `GIVEN a server time that is not a date WHEN exchanging a key THEN counts from the clock of the computer`() =
        runTest {
            // Given
            val end = Clock.System.now() + 1.hours
            prepareScenario(
                answer = """{"token":"real-token","expires_at":"$end"}""",
                date = "yesterday",
            )

            // When
            val token = dataSource.exchangeOrNull("the.store.key")

            // Then
            assertTrue(assertNotNull(token).lifetime in 55.minutes..1.hours)
        }

    @Test
    fun `GIVEN a server that fails WHEN exchanging a key THEN fails instead of taking the key as refused`() = runTest {
        // Given
        prepareScenario(
            answer = """{"error":"store_unavailable"}""",
            status = HttpStatusCode.BadGateway,
        )

        // When
        val result = runCatching { dataSource.exchangeOrNull("the.store.key") }

        // Then
        assertEquals(502, assertIs<RestException>(result.exceptionOrNull()).statusCode)
    }

    private fun prepareScenario(
        answer: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        date: String? = null,
    ) {
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine { request ->
                requests += request
                respond(
                    content = answer,
                    status = status,
                    headers = date?.let { value -> headersOf(HttpHeaders.Date, value) } ?: headersOf(),
                )
            }
            install(Functions)
        }
        dataSource = WindowsAppCheckDataSourceImpl(
            functions = lazy { client.functions },
            json = Json,
        )
    }
}
