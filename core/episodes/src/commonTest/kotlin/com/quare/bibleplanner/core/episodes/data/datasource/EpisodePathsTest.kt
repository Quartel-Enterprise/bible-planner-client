package com.quare.bibleplanner.core.episodes.data.datasource

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class EpisodePathsTest {
    @Test
    fun `GIVEN a Windows path WHEN building its URL path THEN the drive follows a slash`() {
        // Given
        val path = "C:\\Users\\ana\\episodes"

        // When
        val urlPath = path.toFileUrlPath(systemSeparator = '\\')

        // Then
        assertEquals("/C:/Users/ana/episodes", urlPath)
    }

    @Test
    fun `GIVEN a Unix path WHEN building its URL path THEN keeps it as it is`() {
        // Given
        val path = "/home/ana/a\\b/episodes"

        // When
        val urlPath = path.toFileUrlPath(systemSeparator = '/')

        // Then
        assertEquals("/home/ana/a\\b/episodes", urlPath)
    }

    @Test
    fun `GIVEN a relative path WHEN splitting it THEN drops the empty and current folders`() {
        // Given
        val path = "podcasts//genesis/./audio.m4a"

        // When
        val segments = path.toEpisodePathSegments(systemSeparator = '/')

        // Then
        assertEquals(
            listOf(
                "podcasts",
                "genesis",
                "audio.m4a",
            ),
            segments,
        )
    }

    @Test
    fun `GIVEN a path climbing out through backslashes WHEN splitting it on Windows THEN refuses`() {
        // Given
        val path = "podcasts/..\\..\\escaped.txt"

        // When
        val result = runCatching { path.toEpisodePathSegments(systemSeparator = '\\') }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a path climbing out through slashes WHEN splitting it THEN refuses on every system`() {
        // Given
        val path = "podcasts/../../escaped.txt"

        // When
        val results = listOf('/', '\\').map { separator ->
            runCatching { path.toEpisodePathSegments(systemSeparator = separator) }
        }

        // Then
        results.forEach { result -> assertIs<IllegalArgumentException>(result.exceptionOrNull()) }
    }
}
