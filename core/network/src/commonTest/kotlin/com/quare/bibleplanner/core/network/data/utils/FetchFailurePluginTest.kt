package com.quare.bibleplanner.core.network.data.utils

import com.quare.bibleplanner.core.network.data.fake.FakeHttpEngine
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class FetchFailurePluginTest {
    private lateinit var client: HttpClient

    @AfterTest
    fun tearDown() {
        client.close()
    }

    @Test
    fun `GIVEN the browser fails a fetch WHEN requesting THEN throws an IOException`() = runTest {
        // Given
        // Why: what Ktor's browser engine throws for a request with no network or refused by CORS.
        prepareScenario(Error("Fail to fetch"))

        // When
        val failure = assertFailsWith<IOException> { client.get(URL) }

        // Then
        assertEquals("Fail to fetch", failure.message)
    }

    @Test
    fun `GIVEN any other error WHEN requesting THEN it goes on as it is`() = runTest {
        // Given
        prepareScenario(Error("Out of memory"))

        // When
        val failure = assertFailsWith<Error> { client.get(URL) }

        // Then
        assertEquals("Out of memory", failure.message)
    }

    private fun prepareScenario(error: Error) {
        client = HttpClient(FakeHttpEngine { throw error }) {
            install(FetchFailurePlugin)
        }
    }

    private companion object {
        const val URL = "https://media.example/timeline.json"
    }
}
