package com.quare.bibleplanner.core.episodes.data.datasource

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeMediaOriginTest {
    private lateinit var mediaOrigin: EpisodeMediaOrigin

    @BeforeTest
    fun setUp() {
        mediaOrigin = EpisodeMediaOrigin()
    }

    @Test
    fun `GIVEN no answer named the origin WHEN reading it THEN it is unknown`() {
        // When
        val baseUrl = mediaOrigin.baseUrl

        // Then
        assertNull(baseUrl)
    }

    @Test
    fun `GIVEN an origin without a trailing slash WHEN updating THEN keeps it as sent`() {
        // Given
        val baseUrl = "https://media.bibleplanner.app"

        // When
        mediaOrigin.update(baseUrl)

        // Then
        assertEquals("https://media.bibleplanner.app", mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN an origin with a trailing slash WHEN updating THEN keeps it without the slash`() {
        // Given
        val baseUrl = "https://media.bibleplanner.app/"

        // When
        mediaOrigin.update(baseUrl)

        // Then
        assertEquals("https://media.bibleplanner.app", mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a known origin WHEN an answer names another THEN keeps the newer one`() {
        // Given
        mediaOrigin.update("https://media.bibleplanner.app")

        // When
        mediaOrigin.update("https://media2.bibleplanner.app/")

        // Then
        assertEquals("https://media2.bibleplanner.app", mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a known origin WHEN an answer names none THEN keeps the known one`() {
        // Given
        mediaOrigin.update("https://media.bibleplanner.app")

        // When
        mediaOrigin.update(null)

        // Then
        assertEquals("https://media.bibleplanner.app", mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN no known origin WHEN an answer names none THEN it stays unknown`() {
        // Given
        val baseUrl: String? = null

        // When
        mediaOrigin.update(baseUrl)

        // Then
        assertNull(mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a known origin WHEN an answer names a blank one THEN keeps the known origin`() {
        // Given
        mediaOrigin.update("https://media.bibleplanner.app")

        // When
        mediaOrigin.update(" / ")

        // Then
        assertEquals("https://media.bibleplanner.app", mediaOrigin.baseUrl)
    }
}
