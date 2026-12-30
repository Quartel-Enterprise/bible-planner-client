package com.quare.bibleplanner.core.plan.testing

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.books.data.mapper.BooksWithChapterMapper
import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateSpecificRangeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeBookReadStatusIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.room.dao.BookDao
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.db.DatabaseConstructor
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.coroutines.CoroutineContext

class InMemoryBibleDatabase(
    queryContext: CoroutineContext,
) {
    val database: AppDatabase = Room
        .inMemoryDatabaseBuilder<AppDatabase>(DatabaseConstructor::initialize)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .build()

    val booksRepository: BooksRepository = DaoBooksRepository(database.bookDao())

    suspend fun insertBook(
        bookId: BookId,
        versesPerChapter: List<Int>,
    ) {
        database.bookDao().insertBook(
            BookEntity(
                id = bookId.name,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
                isRead = false,
                isFavorite = false,
            ),
        )
        versesPerChapter.forEachIndexed { index, verseCount ->
            val chapterId = database.chapterDao().insertChapter(
                ChapterEntity(
                    number = index + 1,
                    bookId = bookId.name,
                    id = 0,
                    isRead = false,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                ),
            )
            database.verseDao().upsertVerses(
                (1..verseCount).map { verseNumber ->
                    VerseEntity(
                        id = 0,
                        number = verseNumber,
                        chapterId = chapterId,
                        isRead = false,
                        readUpdatedAt = null,
                        isReadPendingSync = false,
                    )
                },
            )
        }
    }

    fun updatePassageReadStatus(
        currentTimestampProvider: CurrentTimestampProvider,
        trackEvent: TrackEvent,
    ): UpdatePassageReadStatusUseCase {
        val bookDao = database.bookDao()
        val chapterDao = database.chapterDao()
        val verseDao = database.verseDao()
        val updateWholeBookReadStatusIfNeeded = UpdateWholeBookReadStatusIfNeededUseCase(
            bookDao = bookDao,
            chapterDao = chapterDao,
            trackEvent = trackEvent,
            bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
        )
        return UpdatePassageReadStatusUseCase(
            updateBookReadStatus = UpdateBookReadStatusUseCase(
                bookDao = bookDao,
                chapterDao = chapterDao,
                verseDao = verseDao,
                currentTimestampProvider = currentTimestampProvider,
                trackEvent = trackEvent,
                ownReadingMarks = FakeOwnReadingMarks(),
                bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
            ),
            updateWholeChapterReadStatus = UpdateWholeChapterReadStatusUseCase(
                chapterDao = chapterDao,
                verseDao = verseDao,
                updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                currentTimestampProvider = currentTimestampProvider,
                ownReadingMarks = FakeOwnReadingMarks(),
            ),
            updateSpecificRangeChapterReadStatus = UpdateSpecificRangeChapterReadStatusUseCase(
                chapterDao = chapterDao,
                verseDao = verseDao,
                updateWholeBookReadStatusIfNeeded = updateWholeBookReadStatusIfNeeded,
                currentTimestampProvider = currentTimestampProvider,
                ownReadingMarks = FakeOwnReadingMarks(),
            ),
        )
    }

    fun close() {
        database.close()
    }
}

// Why: the books and their favorites are in the database; the preferences behave as in the shared fake.
private class DaoBooksRepository(
    private val bookDao: BookDao,
) : BooksRepository by FakeBooksRepository(emptyList()) {
    private val mapper = BooksWithChapterMapper()

    override fun getBooksFlow(): Flow<List<BookDataModel>> = bookDao
        .getAllBooksWithChaptersFlow()
        .map(mapper::mapList)

    override fun getBookByIdFlow(bookId: BookId): Flow<BookDataModel?> =
        getBooksFlow().map { books -> books.find { book -> book.id == bookId } }

    override suspend fun getBooks(): List<BookDataModel> = getBooksFlow().first()

    override suspend fun isDatabaseInitialized(): Boolean = getBooks().isNotEmpty()

    override suspend fun updateBookFavoriteStatus(
        bookId: BookId,
        isFavorite: Boolean,
    ) {
        bookDao.updateBookFavoriteStatus(
            bookId = bookId.name,
            isFavorite = isFavorite,
            updatedAt = 0L,
        )
    }
}
