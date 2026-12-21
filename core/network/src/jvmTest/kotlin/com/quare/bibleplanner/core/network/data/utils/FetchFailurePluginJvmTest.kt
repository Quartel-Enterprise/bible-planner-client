package com.quare.bibleplanner.core.network.data.utils

import com.quare.bibleplanner.core.network.data.fake.FakeHttpEngine
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class FetchFailurePluginJvmTest {
    private lateinit var client: HttpClient

    @AfterTest
    fun tearDown() {
        client.close()
    }

    @Test
    fun `GIVEN the desktop engine WHEN an error is thrown while sending THEN it goes on as it is`() = runTest {
        // Given
        prepareScenario(Error("Out of memory"))

        // When
        val failure = assertFailsWith<Error> { client.get("https://media.example/timeline.json") }

        // Then
        assertEquals("Out of memory", failure.message)
    }

    private fun prepareScenario(error: Error) {
        client = HttpClient(FakeHttpEngine { throw error }) {
            install(FetchFailurePlugin)
        }
    }
}
