package com.quare.bibleplanner.core.books.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.data.datasource.BibleTextLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleTextRemoteDataSource
import com.quare.bibleplanner.core.books.data.datasource.isMissingFile
import com.quare.bibleplanner.core.books.data.datasource.isServerUnavailable
import com.quare.bibleplanner.core.books.data.dto.SyncBookDto
import com.quare.bibleplanner.core.books.data.dto.SyncChapterDto
import com.quare.bibleplanner.core.books.domain.exception.BibleServerUnavailableException
import com.quare.bibleplanner.core.books.domain.repository.BibleTextRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Why: one instance for the whole app, so two callers after the same chapter share one download.
class BibleTextRepositoryImpl(
    private val localDataSource: BibleTextLocalDataSource,
    private val remoteDataSource: BibleTextRemoteDataSource,
) : BibleTextRepository {
    private val chapterLocks = mutableMapOf<Pair<String, Long>, Mutex>()
    private val chapterLocksMutex = Mutex()

    override suspend fun loadStoredChapterIds(
        versionId: String,
        chapterIds: List<Long>,
    ): Set<Long> = localDataSource.getStoredChapterIds(
        versionId = versionId,
        chapterIds = chapterIds,
    )

    override suspend fun downloadBook(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
        chapterIdsByNumber: Map<Int, Long>,
    ): Set<Int> {
        val book = fetchBookOrNull(
            versionId = versionId,
            bookId = bookId,
            contentVersion = contentVersion,
        ) ?: return emptySet()
        val chaptersByNumber = book.chapters
            .filter { it.chapter in chapterIdsByNumber }
            .associateBy(SyncChapterDto::chapter)
        localDataSource.saveChapters(
            versionId = versionId,
            chaptersById = chaptersByNumber.mapKeys { (number, _) -> chapterIdsByNumber.getValue(number) },
        )
        return chaptersByNumber.keys
    }

    // Why: null only for a content version without book files; any other failure is not a reason to ask for its chapters.
    private suspend fun fetchBookOrNull(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
    ): SyncBookDto? = suspendRunCatching {
        remoteDataSource.fetchBook(
            versionId = versionId,
            bookId = bookId,
            contentVersion = contentVersion,
        )
    }.getOrElse { throwable ->
        when {
            throwable.isMissingFile() -> null
            throwable.isServerUnavailable() -> throw BibleServerUnavailableException(throwable)
            else -> throw throwable
        }
    }

    override suspend fun downloadChapters(
        versionId: String,
        bookId: BookId,
        chapterIdsByNumber: Map<Int, Long>,
    ): Set<Int> {
        val results = supervisorScope {
            chapterIdsByNumber.keys
                .map { number ->
                    async {
                        suspendRunCatching {
                            number to remoteDataSource.fetchChapter(
                                versionId = versionId,
                                bookId = bookId,
                                chapterNumber = number,
                                isWholeVersion = true,
                            )
                        }.onFailure { Logger.e(it) { "Error syncing $bookId:$number" } }
                    }
                }.awaitAll()
        }
        val chaptersByNumber = results.mapNotNull { it.getOrNull() }.toMap()
        localDataSource.saveChapters(
            versionId = versionId,
            chaptersById = chaptersByNumber.mapKeys { (number, _) -> chapterIdsByNumber.getValue(number) },
        )
        // Why: after saving, so the chapters that did arrive before the server went down are kept.
        results
            .firstNotNullOfOrNull { result -> result.exceptionOrNull()?.takeIf(Throwable::isServerUnavailable) }
            ?.let { throwable -> throw BibleServerUnavailableException(throwable) }
        return chaptersByNumber.keys
    }

    override suspend fun downloadChapterIfMissing(
        versionId: String,
        bookId: BookId,
        chapterNumber: Int,
        chapterId: Long,
    ) {
        getChapterLock(
            versionId = versionId,
            chapterId = chapterId,
        ).withLock {
            val isStored = localDataSource.isChapterStored(
                versionId = versionId,
                chapterId = chapterId,
            )
            if (!isStored) {
                downloadChapter(
                    versionId = versionId,
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                    chapterId = chapterId,
                )
            }
        }
    }

    private suspend fun downloadChapter(
        versionId: String,
        bookId: BookId,
        chapterNumber: Int,
        chapterId: Long,
    ) {
        val chapterText = remoteDataSource.fetchChapter(
            versionId = versionId,
            bookId = bookId,
            chapterNumber = chapterNumber,
            isWholeVersion = false,
        )
        check(chapterText.chapter == chapterNumber) {
            "The file of $versionId $bookId:$chapterNumber has chapter ${chapterText.chapter}"
        }
        val storedTexts = localDataSource.saveChapters(
            versionId = versionId,
            chaptersById = mapOf(chapterId to chapterText),
        )
        check(storedTexts > 0) { "$versionId $bookId:$chapterNumber came with no verse the app knows" }
    }

    private suspend fun getChapterLock(
        versionId: String,
        chapterId: Long,
    ): Mutex = chapterLocksMutex.withLock {
        chapterLocks.getOrPut(versionId to chapterId) { Mutex() }
    }
}
