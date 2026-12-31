package com.quare.bibleplanner.core.covers.data.repository

import com.quare.bibleplanner.core.covers.fixture.bookSlugs
import com.quare.bibleplanner.core.covers.fixture.findTestBookId
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.entity.SyncedPreferenceEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeSyncedPreferenceDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookFinaleRepositoryImplTest {
    private lateinit var repository: BookFinaleRepositoryImpl
    private lateinit var dao: FakeSyncedPreferenceDao

    @Test
    fun `GIVEN finales seen WHEN observing them THEN gives when each book was completed`() = runTest {
        // Given
        prepareScenario(
            values = mapOf(
                "book_finale_seen_ruth" to "100",
                "book_finale_seen_amos" to "200",
                "episode_series_celebrated_judges" to "300",
            ),
        )

        // When
        val completions = repository.observeSeenCompletions().first()

        // Then
        assertEquals(
            mapOf(
                BookId.RUT to 100L,
                BookId.AMO to 200L,
            ),
            completions,
        )
    }

    @Test
    fun `GIVEN an unknown book and an unreadable value WHEN observing the finales THEN leaves them out`() = runTest {
        // Given
        prepareScenario(
            values = mapOf(
                "book_finale_seen_enoch" to "100",
                "book_finale_seen_ruth" to "yesterday",
                "book_finale_seen_amos" to "200",
            ),
        )

        // When
        val completions = repository.observeSeenCompletions().first()

        // Then
        assertEquals(mapOf(BookId.AMO to 200L), completions)
    }

    @Test
    fun `GIVEN a finished book WHEN marking its finale as seen THEN keeps its completion to be synced`() = runTest {
        // Given
        prepareScenario(values = emptyMap())

        // When
        repository.markSeen(
            bookId = BookId.RUT,
            completedAt = 100L,
        )

        // Then
        assertEquals(
            listOf(
                SyncedPreferenceEntity(
                    key = "book_finale_seen_ruth",
                    value = "100",
                    updatedAt = NOW,
                    pendingSync = true,
                ),
            ),
            dao.localWrites,
        )
    }

    @Test
    fun `GIVEN a later completion already seen WHEN an older one is marked THEN keeps the later`() = runTest {
        // Given
        prepareScenario(values = mapOf("book_finale_seen_ruth" to "200"))

        // When
        repository.markSeen(
            bookId = BookId.RUT,
            completedAt = 100L,
        )

        // Then
        assertEquals(emptyList(), dao.localWrites)
    }

    private fun prepareScenario(values: Map<String, String>) {
        dao = FakeSyncedPreferenceDao(values)
        repository = BookFinaleRepositoryImpl(
            syncedPreferenceDao = dao,
            getBookSlug = bookSlugs::getValue,
            findBookId = ::findTestBookId,
            currentTimestampProvider = { NOW },
        )
    }

    private companion object {
        const val NOW = 5_000L
    }
}
