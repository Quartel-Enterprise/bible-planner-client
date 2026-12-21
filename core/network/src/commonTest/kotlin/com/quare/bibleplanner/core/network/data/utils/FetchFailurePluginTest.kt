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
    fun `GIVEN an engine whose failed requests are errors WHEN one fails THEN throws an IOException`() = runTest {
        // Given
        prepareScenario(
            error = Error("Fail to fetch"),
            isFailedRequest = true,
        )

        // When
        val failure = assertFailsWith<IOException> { client.get(URL) }

        // Then
        assertEquals("Fail to fetch", failure.message)
    }

    @Test
    fun `GIVEN an engine that throws IOException WHEN an error is thrown THEN it goes on as it is`() = runTest {
        // Given
        prepareScenario(
            error = Error("Out of memory"),
            isFailedRequest = false,
        )

        // When
        val failure = assertFailsWith<Error> { client.get(URL) }

        // Then
        assertEquals("Out of memory", failure.message)
    }

    private fun prepareScenario(
        error: Error,
        isFailedRequest: Boolean,
    ) {
        client = HttpClient(FakeHttpEngine { throw error }) {
            install(FetchFailurePlugin) {
                this.isFailedRequest = { isFailedRequest }
            }
        }
    }

    private companion object {
        const val URL = "https://media.example/timeline.json"
    }
}
