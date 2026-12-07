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

    @Test
    fun `GIVEN more parent folders than the path has WHEN resolving THEN stops at the origin`() {
        // Given
        val directory = "https://media.test/a/"

        // When
        val url = builder.resolve(
            directory = directory,
            relativePath = "../../../x/y.webp",
        )

        // Then
        assertEquals("https://media.test/x/y.webp", url)
    }

    @Test
    fun `GIVEN an absolute URL WHEN resolving THEN keeps it as it is`() {
        // Given
        val absoluteUrl = "https://cdn.test/images/lamp.webp"

        // When
        val url = builder.resolve(
            directory = "https://media.test/a/",
            relativePath = absoluteUrl,
        )

        // Then
        assertEquals(absoluteUrl, url)
    }

    @Test
    fun `GIVEN a path from the root WHEN resolving THEN resolves it against the origin`() {
        // Given
        val directory = "https://media.test/podcasts/genesis/"

        // When
        val url = builder.resolve(
            directory = directory,
            relativePath = "/shared/lamp.webp",
        )

        // Then
        assertEquals("https://media.test/shared/lamp.webp", url)
    }

    @Test
    fun `GIVEN a URL with a query WHEN adding the grant THEN joins it with an ampersand`() {
        // Given
        val url = "https://media.test/audio.m4a?v=2"

        // When
        val withGrant = builder.withGrant(
            url = url,
            grant = "token",
        )

        // Then
        assertEquals("https://media.test/audio.m4a?v=2&grant=token", withGrant)
    }

    @Test
    fun `GIVEN a file name with reserved characters WHEN encoding it THEN escapes them`() {
        // Given
        val fileName = "adam & eve#2"

        // When
        val encoded = builder.encodeFileName(fileName)

        // Then
        assertEquals("adam%20&%20eve%232", encoded)
    }
}
