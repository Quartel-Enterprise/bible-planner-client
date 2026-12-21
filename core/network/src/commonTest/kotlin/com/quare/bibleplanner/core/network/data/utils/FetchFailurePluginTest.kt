package com.quare.bibleplanner.core.network.data.utils

import com.quare.bibleplanner.core.network.data.fake.FakeHttpEngine
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class FetchFailurePluginTest {
    @Test
    fun `GIVEN the browser fails a fetch WHEN requesting THEN throws an IOException`() = runTest {
        // Given
        // Why: what Ktor's browser engine throws for a request with no network or refused by CORS.
        val client = clientFailingWith(Error("Fail to fetch"))

        // When
        val failure = assertFailsWith<IOException> { client.get(URL) }

        // Then
        assertEquals("Fail to fetch", failure.message)
        client.close()
    }

    @Test
    fun `GIVEN any other error WHEN requesting THEN it goes on as it is`() = runTest {
        // Given
        val client = clientFailingWith(Error("Out of memory"))

        // When
        val failure = assertFailsWith<Error> { client.get(URL) }

        // Then
        assertEquals("Out of memory", failure.message)
        client.close()
    }

    private fun clientFailingWith(error: Error): HttpClient = HttpClient(FakeHttpEngine { throw error }) {
        install(FetchFailurePlugin)
    }

    private companion object {
        const val URL = "https://media.example/timeline.json"
    }
}
