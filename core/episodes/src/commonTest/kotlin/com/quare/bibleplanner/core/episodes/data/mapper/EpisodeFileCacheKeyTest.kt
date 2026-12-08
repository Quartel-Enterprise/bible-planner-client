package com.quare.bibleplanner.core.episodes.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeFileCacheKeyTest {
    @Test
    fun `GIVEN two URLs of a file with different grants WHEN keying them THEN both get the same key`() {
        // Given
        val first = "https://media.example/gen/00/pt-BR/scene%201.webp?grant=abc"
        val second = "https://media.example/gen/00/pt-BR/scene%201.webp?grant=xyz"

        // When
        val keys = listOf(first, second).map(String::toEpisodeFileCacheKey)

        // Then
        assertEquals(
            listOf(
                "https://media.example/gen/00/pt-BR/scene%201.webp",
                "https://media.example/gen/00/pt-BR/scene%201.webp",
            ),
            keys,
        )
    }

    @Test
    fun `GIVEN a URL with other parameters around the grant WHEN keying it THEN keeps them`() {
        // Given
        val url = "https://media.example/a.webp?v=2&grant=abc&size=large"

        // When
        val key = url.toEpisodeFileCacheKey()

        // Then
        assertEquals("https://media.example/a.webp?v=2&size=large", key)
    }
}
