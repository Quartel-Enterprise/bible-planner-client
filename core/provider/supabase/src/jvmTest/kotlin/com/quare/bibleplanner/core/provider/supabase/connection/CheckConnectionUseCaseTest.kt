package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.provider.supabase.testing.createFakeSupabaseClient
import io.github.jan.supabase.auth.MemorySessionManager
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class CheckConnectionUseCaseTest {
    private lateinit var checkConnection: CheckConnectionUseCase
    private val requests = mutableListOf<HttpRequestData>()

    @Test
    fun `GIVEN a healthy server WHEN checking THEN succeeds after asking the database for one row`() = runTest {
        // Given
        prepareScenario(status = HttpStatusCode.OK)

        // When
        val result = checkConnection()

        // Then
        assertTrue(result.isSuccess)
        val url = requests.single().url
        assertEquals("/rest/v1/user_preferences", url.encodedPath)
        assertEquals("1", url.parameters["limit"])
    }

    @Test
    fun `GIVEN a server in trouble WHEN checking THEN fails`() = runTest {
        // Given
        prepareScenario(status = HttpStatusCode.GatewayTimeout)

        // When
        val result = checkConnection()

        // Then
        assertTrue(result.isFailure)
    }

    private fun prepareScenario(status: HttpStatusCode) {
        checkConnection = CheckConnectionUseCase(
            supabaseClient = createFakeSupabaseClient(
                supabaseUrl = "https://project.example",
                supabaseKey = "key",
                engine = MockEngine { request ->
                    requests += request
                    respond(
                        content = "[]",
                        status = status,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                },
                sessionManager = MemorySessionManager(),
            ),
        )
    }
}
