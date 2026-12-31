package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class CoversRemoteDataSourceImplTest {
    private lateinit var dataSource: CoversRemoteDataSourceImpl
    private lateinit var requests: MutableList<HttpRequestData>

    @Test
    fun `GIVEN a grant WHEN fetching a file THEN asks for it under the base address with the grant`() = runTest {
        // Given
        prepareScenario(body = "olá")

        // When
        val text = dataSource.fetchText(
            location = location(grant = "a+b/c="),
            path = "book-headers/ruth.json",
        )

        // Then
        assertEquals("olá", text)
        assertEquals("/art/v3/book-headers/ruth.json", requests.single().url.encodedPath)
        assertEquals("a+b/c=", requests.single().url.parameters["grant"])
    }

    @Test
    fun `GIVEN no grant WHEN fetching a file THEN its address carries none`() = runTest {
        // Given
        prepareScenario(body = "{}")

        // When
        dataSource.fetchText(
            location = location(grant = null),
            path = "index.json",
        )

        // Then
        assertEquals("https://media.test/art/v3/index.json", requests.single().url.toString())
    }

    @Test
    fun `GIVEN a pack WHEN fetching its lines THEN hands them over in order without the empty ones`() = runTest {
        // Given
        prepareScenario(body = "one\ntwo\n\nthree\n")
        val lines = mutableListOf<String>()

        // When
        dataSource.fetchLines(
            location = location(grant = null),
            path = "covers.txt",
            onLine = lines::add,
        )

        // Then
        assertEquals(listOf("one", "two", "three"), lines)
    }

    @Test
    fun `GIVEN a server error WHEN fetching a pack THEN fails and hands over nothing`() = runTest {
        // Given
        prepareScenario(
            body = "Forbidden",
            status = HttpStatusCode.Forbidden,
        )
        val lines = mutableListOf<String>()

        // When
        val result = runCatching {
            dataSource.fetchLines(
                location = location(grant = "expired"),
                path = "covers.txt",
                onLine = lines::add,
            )
        }

        // Then
        assertTrue(result.isFailure)
        assertEquals(emptyList(), lines)
    }

    private fun location(grant: String?): CoverFilesLocation = CoverFilesLocation(
        version = "v3",
        baseUrl = "https://media.test/art/v3/",
        grant = grant,
        expiresAtEpochMillis = null,
    )

    private fun prepareScenario(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) {
        requests = mutableListOf()
        val recorded = requests
        dataSource = CoversRemoteDataSourceImpl(
            HttpClient(
                MockEngine { request ->
                    recorded += request
                    respond(
                        content = body,
                        status = status,
                    )
                },
            ),
        )
    }
}
