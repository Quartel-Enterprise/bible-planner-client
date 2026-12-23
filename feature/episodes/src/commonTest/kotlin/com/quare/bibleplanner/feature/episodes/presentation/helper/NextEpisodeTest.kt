package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.series
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class NextEpisodeTest {
    @Test
    fun `GIVEN consecutive episodes WHEN finding the one after an episode THEN returns the following number`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1), episode(2)),
        )

        // When
        val next = genesis.findEpisodeAfterOrNull(1)

        // Then
        assertEquals(2, next?.number)
    }

    @Test
    fun `GIVEN a series that skips numbers WHEN finding the next THEN returns the lowest number after it`() {
        // Given
        val jude = series(
            bookId = BookId.JUD,
            episodes = listOf(episode(5), episode(1), episode(3)),
        )

        // When
        val next = jude.findEpisodeAfterOrNull(1)

        // Then
        assertEquals(3, next?.number)
    }

    @Test
    fun `GIVEN a number not in the series WHEN finding the next THEN returns the next existing one`() {
        // Given
        val jude = series(
            bookId = BookId.JUD,
            episodes = listOf(episode(1), episode(2)),
        )

        // When
        val next = jude.findEpisodeAfterOrNull(0)

        // Then
        assertEquals(1, next?.number)
    }

    @Test
    fun `GIVEN the last episode WHEN finding the one after it THEN returns null`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
        )

        // When
        val next = genesis.findEpisodeAfterOrNull(1)

        // Then
        assertNull(next)
    }

    @Test
    fun `GIVEN consecutive episodes WHEN finding the one before an episode THEN returns the preceding number`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1), episode(2)),
        )

        // When
        val previous = genesis.findEpisodeBeforeOrNull(2)

        // Then
        assertEquals(1, previous?.number)
    }

    @Test
    fun `GIVEN a series that skips numbers WHEN finding the previous THEN returns the highest number before it`() {
        // Given
        val jude = series(
            bookId = BookId.JUD,
            episodes = listOf(episode(1), episode(5), episode(3)),
        )

        // When
        val previous = jude.findEpisodeBeforeOrNull(5)

        // Then
        assertEquals(3, previous?.number)
    }

    @Test
    fun `GIVEN a number not in the series WHEN finding the previous THEN returns the previous existing one`() {
        // Given
        val jude = series(
            bookId = BookId.JUD,
            episodes = listOf(episode(1), episode(2)),
        )

        // When
        val previous = jude.findEpisodeBeforeOrNull(4)

        // Then
        assertEquals(2, previous?.number)
    }

    @Test
    fun `GIVEN the introduction WHEN finding the one before it THEN returns null`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
        )

        // When
        val previous = genesis.findEpisodeBeforeOrNull(0)

        // Then
        assertNull(previous)
    }

    @Test
    fun `GIVEN a series without an introduction WHEN finding the one before its first episode THEN returns null`() {
        // Given
        val jude = series(
            bookId = BookId.JUD,
            episodes = listOf(episode(1), episode(2)),
        )

        // When
        val previous = jude.findEpisodeBeforeOrNull(1)

        // Then
        assertNull(previous)
    }
}
