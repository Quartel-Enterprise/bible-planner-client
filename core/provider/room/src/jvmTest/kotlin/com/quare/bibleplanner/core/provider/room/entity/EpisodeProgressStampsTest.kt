package com.quare.bibleplanner.core.provider.room.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodeProgressStampsTest {
    @Test
    fun `GIVEN no stamps WHEN merging a finish THEN is finished at it`() {
        // Given
        val row = row(
            finishedAt = null,
            unfinishedAt = null,
        )

        // When
        val merged = row.withMergedStamps(
            finishedAt = OLDER,
            unfinishedAt = null,
        )

        // Then
        assertEquals(
            row(
                finishedAt = OLDER,
                unfinishedAt = null,
            ).copy(isFinished = true),
            merged,
        )
    }

    @Test
    fun `GIVEN no stamps WHEN merging no stamps THEN is not finished`() {
        // Given
        val row = row(
            finishedAt = null,
            unfinishedAt = null,
        ).copy(isFinished = true)

        // When
        val merged = row.withMergedStamps(
            finishedAt = null,
            unfinishedAt = null,
        )

        // Then
        assertFalse(merged.isFinished)
    }

    @Test
    fun `GIVEN equal finished and unfinished stamps WHEN merging THEN is not finished`() {
        // Given
        val row = row(
            finishedAt = OLDER,
            unfinishedAt = null,
        )

        // When
        val merged = row.withMergedStamps(
            finishedAt = null,
            unfinishedAt = OLDER,
        )

        // Then
        assertFalse(merged.isFinished)
    }

    @Test
    fun `GIVEN newer stamps WHEN merging older ones THEN keeps the newer stamps`() {
        // Given
        val row = row(
            finishedAt = NEWEST,
            unfinishedAt = NEWER,
        )

        // When
        val merged = row.withMergedStamps(
            finishedAt = OLDER,
            unfinishedAt = OLDER,
        )

        // Then
        assertEquals(
            row(
                finishedAt = NEWEST,
                unfinishedAt = NEWER,
            ).copy(isFinished = true),
            merged,
        )
    }

    @Test
    fun `GIVEN an unfinished stamp WHEN merging a finish older than it THEN stays not finished`() {
        // Given
        val row = row(
            finishedAt = null,
            unfinishedAt = NEWER,
        )

        // When
        val merged = row.withMergedStamps(
            finishedAt = OLDER,
            unfinishedAt = null,
        )

        // Then
        assertEquals(
            row(
                finishedAt = OLDER,
                unfinishedAt = NEWER,
            ),
            merged,
        )
    }

    @Test
    fun `GIVEN a finish older than the unfinished stamp WHEN merging a newer finish THEN is finished`() {
        // Given
        val row = row(
            finishedAt = OLDER,
            unfinishedAt = NEWER,
        )

        // When
        val merged = row.withMergedStamps(
            finishedAt = NEWEST,
            unfinishedAt = null,
        )

        // Then
        assertTrue(merged.isFinished)
    }

    @Test
    fun `GIVEN the same two rows WHEN merging them in either order THEN ends with the same stamps`() {
        // Given
        val first = row(
            finishedAt = NEWEST,
            unfinishedAt = OLDER,
        )
        val second = row(
            finishedAt = OLDER,
            unfinishedAt = NEWER,
        )

        // When
        val firstThenSecond = first.withMergedStamps(
            finishedAt = second.finishedAtEpochMillis,
            unfinishedAt = second.unfinishedAtEpochMillis,
        )

        // Then
        assertEquals(
            firstThenSecond,
            second.withMergedStamps(
                finishedAt = first.finishedAtEpochMillis,
                unfinishedAt = first.unfinishedAtEpochMillis,
            ),
        )
    }

    private fun row(
        finishedAt: Long?,
        unfinishedAt: Long?,
    ): EpisodeProgressEntity = EpisodeProgressEntity(
        book = "genesis",
        episode = 1,
        language = "pt-BR",
        positionSeconds = 0.0,
        isFinished = false,
        updatedAtEpochMillis = OLDER,
        finishedAtEpochMillis = finishedAt,
        unfinishedAtEpochMillis = unfinishedAt,
        isPendingSync = false,
    )

    private companion object {
        const val OLDER = 1_000L
        const val NEWER = 2_000L
        const val NEWEST = 3_000L
    }
}
