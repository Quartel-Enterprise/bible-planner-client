package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.entity.SyncedPreferenceEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeSyncedPreferenceDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeSeriesAchievementRepositoryImplTest {
    private lateinit var repository: EpisodeSeriesAchievementRepositoryImpl
    private lateinit var dao: FakeSyncedPreferenceDao

    @Test
    fun `GIVEN no celebration stored WHEN observing the count THEN returns null`() = runTest {
        // Given
        prepareScenario(values = emptyMap())

        // When
        val count = repository.observeCelebratedEpisodeCount(BookId.GEN).first()

        // Then
        assertNull(count)
    }

    @Test
    fun `GIVEN a count stored under the book slug WHEN observing it THEN returns the count`() = runTest {
        // Given
        prepareScenario(values = mapOf("episode_series_celebrated_genesis" to "16"))

        // When
        val count = repository.observeCelebratedEpisodeCount(BookId.GEN).first()

        // Then
        assertEquals(16, count)
    }

    @Test
    fun `GIVEN a stored value that is not a number WHEN observing the count THEN returns null`() = runTest {
        // Given
        prepareScenario(values = mapOf("episode_series_celebrated_genesis" to "sixteen"))

        // When
        val count = repository.observeCelebratedEpisodeCount(BookId.GEN).first()

        // Then
        assertNull(count)
    }

    @Test
    fun `GIVEN the count of another book WHEN observing a book THEN returns null`() = runTest {
        // Given
        prepareScenario(values = mapOf("episode_series_celebrated_exodus" to "12"))

        // When
        val count = repository.observeCelebratedEpisodeCount(BookId.GEN).first()

        // Then
        assertNull(count)
    }

    @Test
    fun `GIVEN a finished series WHEN marking it celebrated THEN writes a local synced preference with the clock`() =
        runTest {
            // Given
            prepareScenario(values = emptyMap())

            // When
            repository.markCelebrated(
                bookId = BookId.FIRST_SA,
                episodeCount = 9,
            )

            // Then
            assertEquals(
                listOf(
                    SyncedPreferenceEntity(
                        key = "episode_series_celebrated_1-samuel",
                        value = "9",
                        updatedAt = NOW,
                        pendingSync = true,
                    ),
                ),
                dao.localWrites,
            )
        }

    @Test
    fun `GIVEN a series celebrated before WHEN marking a new count THEN observing returns the new count`() = runTest {
        // Given
        prepareScenario(values = mapOf("episode_series_celebrated_genesis" to "4"))

        // When
        repository.markCelebrated(
            bookId = BookId.GEN,
            episodeCount = 16,
        )

        // Then
        assertEquals(16, repository.observeCelebratedEpisodeCount(BookId.GEN).first())
    }

    private fun prepareScenario(values: Map<String, String>) {
        dao = FakeSyncedPreferenceDao(values)
        repository = EpisodeSeriesAchievementRepositoryImpl(
            syncedPreferenceDao = dao,
            bookSlugMapper = BookSlugMapper(),
            currentTimestampProvider = { NOW },
        )
    }

    private companion object {
        const val NOW = 1_765_000_000_000L
    }
}
