package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ListeningAudioSourceTest {
    @Test
    fun `GIVEN a cached file WHEN reading its location THEN is the file path`() {
        // Given
        val source = ListeningAudioSource.File(path = "/cache/GEN_1.mp3")

        // When
        val location = source.location

        // Then
        assertEquals("/cache/GEN_1.mp3", location)
    }

    @Test
    fun `GIVEN a stream WHEN reading its location THEN is the stream url`() {
        // Given
        val source = ListeningAudioSource.Stream(url = "https://cdn.example/episode-1.mp3")

        // When
        val location = source.location

        // Then
        assertEquals("https://cdn.example/episode-1.mp3", location)
    }
}
