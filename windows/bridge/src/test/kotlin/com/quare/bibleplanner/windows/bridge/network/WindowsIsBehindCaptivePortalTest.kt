package com.quare.bibleplanner.windows.bridge.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

internal class WindowsIsBehindCaptivePortalTest {
    private val expectedText = "Microsoft Connect Test"
    private val answerDelay: Duration = 1.minutes
    private lateinit var isBehindCaptivePortal: WindowsIsBehindCaptivePortal
    private val requests = mutableListOf<HttpRequestData>()

    @Test
    fun `GIVEN several asking at once WHEN checking THEN asks the network once`() = runTest {
        // Given
        prepareScenario {
            delay(1.seconds)
            respond(expectedText)
        }

        // When
        List(3) { async { isBehindCaptivePortal() } }.awaitAll()

        // Then
        assertEquals(1, requests.size)
    }

    @Test
    fun `GIVEN a network WHEN checking it THEN gets the plain address Windows checks`() = runTest {
        // Given
        prepareScenario { respond(expectedText) }

        // When
        isBehindCaptivePortal()

        // Then
        assertEquals(
            listOf(HttpMethod.Get to "http://www.msftconnecttest.com/connecttest.txt"),
            requests.map { request -> request.method to request.url.toString() },
        )
    }

    @Test
    fun `GIVEN the expected text WHEN checking THEN is not behind a portal`() = runTest {
        // Given
        prepareScenario { respond(expectedText) }

        // When
        val isBehind = isBehindCaptivePortal()

        // Then
        assertFalse(isBehind)
    }

    @Test
    fun `GIVEN another text answered with success WHEN checking THEN is behind a portal`() = runTest {
        // Given
        prepareScenario { respond("<html>Sign in to this Wi-Fi</html>") }

        // When
        val isBehind = isBehindCaptivePortal()

        // Then
        assertTrue(isBehind)
    }

    @Test
    fun `GIVEN a redirect to a page with the expected text WHEN checking THEN is behind a portal`() = runTest {
        // Given
        prepareScenario { request ->
            if (request.url.host == "portal.example.com") {
                respond(expectedText)
            } else {
                redirect(HttpStatusCode.Found)
            }
        }

        // When
        val isBehind = isBehindCaptivePortal()

        // Then
        assertTrue(isBehind)
        assertEquals(1, requests.size)
    }

    @Test
    fun `GIVEN each kind of redirect WHEN checking THEN is behind a portal`() = runTest {
        // Given
        val statuses = listOf(
            HttpStatusCode.MovedPermanently,
            HttpStatusCode.Found,
            HttpStatusCode.SeeOther,
            HttpStatusCode.TemporaryRedirect,
            HttpStatusCode.PermanentRedirect,
        )
        var answered = 0
        prepareScenario { redirect(statuses[answered++]) }

        // When
        val answers = statuses.map { isBehindCaptivePortal() }

        // Then
        assertEquals(List(statuses.size) { true }, answers)
    }

    @Test
    fun `GIVEN the status that asks for a sign-in WHEN checking THEN is behind a portal`() = runTest {
        // Given
        prepareScenario {
            respond(
                content = "<html>Sign in to this Wi-Fi</html>",
                status = HttpStatusCode(511, "Network Authentication Required"),
            )
        }

        // When
        val isBehind = isBehindCaptivePortal()

        // Then
        assertTrue(isBehind)
    }

    @Test
    fun `GIVEN an error status WHEN checking THEN is not behind a portal`() = runTest {
        // Given
        val statuses = listOf(
            HttpStatusCode.Forbidden,
            HttpStatusCode.NotFound,
            HttpStatusCode.InternalServerError,
            HttpStatusCode.ServiceUnavailable,
        )
        var answered = 0
        prepareScenario {
            respond(
                content = "An error page",
                status = statuses[answered++],
            )
        }

        // When
        val answers = statuses.map { isBehindCaptivePortal() }

        // Then
        assertEquals(List(statuses.size) { false }, answers)
    }

    @Test
    fun `GIVEN no answer WHEN checking THEN is not behind a portal`() = runTest {
        // Given
        prepareScenario { throw IOException("No route to host") }

        // When
        val isBehind = isBehindCaptivePortal()

        // Then
        assertFalse(isBehind)
    }

    @Test
    fun `GIVEN an answer that takes too long WHEN checking THEN is not behind a portal`() = runTest {
        // Given
        prepareScenario {
            delay(answerDelay)
            redirect(HttpStatusCode.Found)
        }

        // When
        val isBehind = isBehindCaptivePortal()

        // Then
        assertFalse(isBehind)
    }

    private fun MockRequestHandleScope.redirect(status: HttpStatusCode): HttpResponseData = respond(
        content = "",
        status = status,
        headers = headersOf(HttpHeaders.Location, "http://portal.example.com/login"),
    )

    private fun prepareScenario(answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
        isBehindCaptivePortal = WindowsIsBehindCaptivePortal(timeSource = TimeSource.Monotonic) {
            HttpClient(
                MockEngine { request ->
                    requests += request
                    answer(request)
                },
            )
        }
    }
}
