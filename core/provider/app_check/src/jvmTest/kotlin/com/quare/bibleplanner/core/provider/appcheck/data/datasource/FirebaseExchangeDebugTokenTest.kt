package com.quare.bibleplanner.core.provider.appcheck.data.datasource

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckDebugConfig
import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.hours

internal class FirebaseExchangeDebugTokenTest {
    private val requests = mutableListOf<HttpRequestData>()
    private lateinit var exchangeToken: FirebaseExchangeDebugToken

    @Test
    fun `GIVEN a debug token WHEN exchanging it THEN posts it to the project of the app`() = runTest {
        // Given
        prepareScenario()

        // When
        exchangeToken()

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals(
            "https://firebaseappcheck.googleapis.com/v1/projects/123/apps/1:123:web:abc:exchangeDebugToken",
            request.url.toString().replace("%3A", ":"),
        )
        assertEquals("fake-key", request.headers["x-goog-api-key"])
        assertEquals(
            ContentType.Application.Json,
            request.body.contentType?.withoutParameters(),
        )
        assertEquals(
            """{"debug_token":"fake-debug-token"}""",
            assertIs<TextContent>(request.body).text,
        )
    }

    @Test
    fun `GIVEN an accepted token WHEN exchanging it THEN has the new one with its lifetime`() = runTest {
        // Given
        prepareScenario()

        // When
        val token = exchangeToken()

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
    fun `GIVEN a refusal that repeats the token WHEN exchanging it THEN fails without it in the message`() = runTest {
        // Given
        prepareScenario(
            status = HttpStatusCode.Forbidden,
            answer = """{"error":"fake-debug-token is unknown"}""",
        )

        // When
        val failure = runCatching { exchangeToken() }.exceptionOrNull()

        // Then
        assertIs<IllegalStateException>(failure)
        assertFalse(failure.message.orEmpty().contains("fake-debug-token"))
    }

    private fun prepareScenario(
        status: HttpStatusCode = HttpStatusCode.OK,
        answer: String = """{"token":"real-token","ttl":"3600s"}""",
    ) {
        exchangeToken = FirebaseExchangeDebugToken(
            config = AppCheckDebugConfig(
                appId = "1:123:web:abc",
                apiKey = "fake-key",
                debugToken = "fake-debug-token",
            ),
            httpClient = HttpClient(
                MockEngine { request ->
                    requests += request
                    respond(
                        content = answer,
                        status = status,
                    )
                },
            ),
            json = Json,
        )
    }
}
