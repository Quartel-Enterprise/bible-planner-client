package com.quare.bibleplanner.core.provider.room.transaction

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class RoomDatabaseTransactionRunnerTest {
    private lateinit var database: AppDatabase
    private lateinit var runInTransaction: RoomDatabaseTransactionRunner

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        runInTransaction = RoomDatabaseTransactionRunner(database)
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN writes across DAOs WHEN the block completes THEN commits them`() = runTest {
        // When
        runInTransaction {
            database.bookDao().insertBooks(listOf(book(BOOK_ID)))
        }

        // Then
        assertEquals(
            expected = BOOK_ID,
            actual = database.bookDao().getBookById(BOOK_ID)?.id,
        )
    }

    @Test
    fun `GIVEN a block that fails after writing WHEN running it THEN rolls the writes back`() = runTest {
        // When
        suspendRunCatching {
            runInTransaction {
                database.bookDao().insertBooks(listOf(book(BOOK_ID)))
                error("seeding interrupted")
            }
        }

        // Then
        assertNull(database.bookDao().getBookById(BOOK_ID))
    }

    @Test
    fun `GIVEN observed pending rows WHEN clearing them in a transaction THEN observers are told only once`() =
        runTest {
            // Given
            val chapterDao = database.chapterDao()
            database.bookDao().insertBooks(listOf(book(BOOK_ID)))
            chapterDao.insertChapters(List(CHAPTERS) { index -> pendingChapter(number = index + 1) })
            val isObserving = CompletableDeferred<Unit>()
            val pendingCounts = async {
                chapterDao
                    .getPendingReadSyncChaptersFlow()
                    .map { it.size }
                    .distinctUntilChanged()
                    .onEach { isObserving.complete(Unit) }
                    .transformWhile { count ->
                        emit(count)
                        count > 0
                    }.toList()
            }
            isObserving.await()

            // When
            runInTransaction {
                chapterDao.getPendingReadSyncChapters().forEach { chapter ->
                    chapterDao.markChapterReadSynced(
                        bookId = chapter.bookId,
                        chapterNumber = chapter.number,
                        syncedUpdatedAt = UPDATED_AT,
                    )
                }
            }

            // Then
            assertEquals(
                expected = listOf(CHAPTERS, 0),
                actual = pendingCounts.await(),
            )
        }

    private fun pendingChapter(number: Int): ChapterEntity = ChapterEntity(
        id = 0,
        number = number,
        bookId = BOOK_ID,
        isRead = true,
        readUpdatedAt = UPDATED_AT,
        isReadPendingSync = true,
    )

    private fun book(id: String): BookEntity = BookEntity(
        id = id,
        isRead = false,
        isFavorite = false,
        favoriteUpdatedAt = null,
        isFavoritePendingSync = false,
    )

    private companion object {
        const val BOOK_ID = "GEN"
        const val CHAPTERS = 1_189
        const val UPDATED_AT = 1_000L
    }
}
