package com.quare.bibleplanner.core.provider.supabase.download

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.prepareGet
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.readByteArray
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class CopyBodyToTest {
    private val body = ByteArray(150 * 1024) { index -> (index % 7).toByte() }
    private lateinit var client: HttpClient

    @Test
    fun `GIVEN a body with its length WHEN copying it THEN writes it all and reports the bytes against the length`() =
        runTest {
            // Given
            prepareScenario(headers = headersOf(HttpHeaders.ContentLength, body.size.toString()))
            val destination = Buffer()
            val reports = mutableListOf<Pair<Long, Long?>>()

            // When
            copy(
                destination = destination,
                onBytes = { written, expected -> reports += written to expected },
            )

            // Then
            assertContentEquals(body, destination.readByteArray())
            assertEquals(body.size.toLong() to body.size.toLong(), reports.last())
            assertTrue(reports.size > 1)
        }

    @Test
    fun `GIVEN a compressed body WHEN copying it THEN reports no expected length`() = runTest {
        // Given
        prepareScenario(
            headers = headersOf(
                HttpHeaders.ContentLength to listOf(body.size.toString()),
                HttpHeaders.ContentEncoding to listOf("identity"),
            ),
        )
        val reports = mutableListOf<Long?>()

        // When
        copy(
            destination = Buffer(),
            onBytes = { _, expected -> reports += expected },
        )

        // Then
        assertTrue(reports.all { expected -> expected == null })
    }

    @Test
    fun `GIVEN a body shorter than announced WHEN copying it THEN fails as a cut download`() = runTest {
        // Given
        prepareScenario(headers = headersOf(HttpHeaders.ContentLength, (body.size + 10).toString()))

        // When
        val result = runCatching {
            copy(
                destination = Buffer(),
                onBytes = { _, _ -> },
            )
        }

        // Then
        assertIs<IOException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a store that wraps each write WHEN copying THEN every chunk goes through it`() = runTest {
        // Given
        prepareScenario(headers = headersOf())
        var storedChunks = 0

        // When
        client.prepareGet("https://media.test/file").execute { response ->
            response.copyBodyTo(
                destination = Buffer(),
                storeChunk = { write ->
                    storedChunks++
                    write()
                },
                onBytes = { _, _ -> },
            )
        }

        // Then
        assertTrue(storedChunks > 0)
    }

    private suspend fun copy(
        destination: Buffer,
        onBytes: (Long, Long?) -> Unit,
    ) {
        client.prepareGet("https://media.test/file").execute { response ->
            response.copyBodyTo(
                destination = destination,
                storeChunk = { write -> write() },
                onBytes = onBytes,
            )
        }
    }

    private fun prepareScenario(headers: Headers) {
        client = HttpClient(
            MockEngine {
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers = headers,
                )
            },
        )
    }
}
