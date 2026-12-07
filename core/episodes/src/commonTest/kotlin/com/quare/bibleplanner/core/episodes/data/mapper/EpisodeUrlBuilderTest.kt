package com.quare.bibleplanner.core.episodes.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeUrlBuilderTest {
    private val builder = EpisodeUrlBuilder()

    @Test
    fun `GIVEN a base URL with a trailing slash WHEN building the language folder THEN appends the tag`() {
        // Given
        val baseUrl = "https://media.test/podcasts/genesis/01/v1/"

        // When
        val directory = builder.buildLanguageDirectory(
            baseUrl = baseUrl,
            languageTag = "pt-BR",
        )

        // Then
        assertEquals("https://media.test/podcasts/genesis/01/v1/pt-BR/", directory)
    }

    @Test
    fun `GIVEN a base URL without a trailing slash WHEN building the language directory THEN adds the slash`() {
        // Given
        val baseUrl = "https://media.test/podcasts/genesis/01/v1"

        // When
        val directory = builder.buildLanguageDirectory(
            baseUrl = baseUrl,
            languageTag = "en",
        )

        // Then
        assertEquals("https://media.test/podcasts/genesis/01/v1/en/", directory)
    }

    @Test
    fun `GIVEN a file in the directory WHEN resolving it THEN is appended to the directory`() {
        // Given
        val directory = "https://media.test/podcasts/genesis/01/v1/pt-BR"

        // When
        val url = builder.resolve(
            directory = directory,
            relativePath = "audio.m4a",
        )

        // Then
        assertEquals("https://media.test/podcasts/genesis/01/v1/pt-BR/audio.m4a", url)
    }

    @Test
    fun `GIVEN a path to the parent folder WHEN resolving it THEN goes up one folder`() {
        // Given
        val directory = "https://media.test/podcasts/genesis/01/v1/pt-BR/"

        // When
        val url = builder.resolve(
            directory = directory,
            relativePath = "../images/lamp.webp",
        )

        // Then
        assertEquals("https://media.test/podcasts/genesis/01/v1/images/lamp.webp", url)
    }

    @Test
    fun `GIVEN a path two folders up WHEN resolving it THEN goes up two folders`() {
        // Given
        val directory = "https://media.test/podcasts/genesis/01/v1/pt-BR/"

        // When
        val url = builder.resolve(
            directory = directory,
            relativePath = "../../shared/cover.jpg",
        )

        // Then
        assertEquals("https://media.test/podcasts/genesis/01/shared/cover.jpg", url)
    }

    @Test
    fun `GIVEN a grant with reserved characters WHEN adding it to a URL THEN goes encoded in the grant parameter`() {
        // Given
        val url = "https://media.test/podcasts/genesis/01/v1/pt-BR/audio.m4a"

        // When
        val withGrant = builder.withGrant(
            url = url,
            grant = "a+b/c=d&e",
        )

        // Then
        assertEquals("$url?grant=a%2Bb%2Fc%3Dd%26e", withGrant)
    }
}
