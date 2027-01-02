package com.quare.bibleplanner.core.books.data.datasource

import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class BibleTextFailuresTest {
    @Test
    fun `GIVEN a connection error or a timeout WHEN classifying it THEN the server is unavailable`() {
        // Given
        val failures = listOf(
            HttpRequestException(
                message = "offline",
                request = HttpRequestBuilder(),
            ),
            HttpRequestTimeoutException(
                url = "https://project.supabase.co",
                timeoutMillis = 10L,
            ),
        )

        // When
        val classifications = failures.map { throwable -> throwable.isServerUnavailable() }

        // Then
        assertTrue(classifications.all { it })
    }

    @Test
    fun `GIVEN an error about one file WHEN classifying it THEN the server is not unavailable`() {
        // Given
        val failures = listOf(
            SerializationException("truncated"),
            IllegalArgumentException("unexpected"),
            IllegalStateException("unexpected"),
        )

        // When
        val classifications = failures.map { throwable -> throwable.isServerUnavailable() }

        // Then
        assertFalse(classifications.any { it })
    }
}
