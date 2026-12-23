package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.data.datasource.BibleTextLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleTextRemoteDataSource
import com.quare.bibleplanner.core.books.data.dto.SyncBookDto
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.dao.ChapterDao
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope

class DownloadChaptersUseCase(
    private val chapterDao: ChapterDao,
    private val bibleTextLocalDataSource: BibleTextLocalDataSource,
    private val bibleTextRemoteDataSource: BibleTextRemoteDataSource,
) {
    suspend operator fun invoke(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
    ): Result<Unit> = suspendRunCatching {
        val chapters = chapterDao.getChaptersByBookId(bookId.name)
        // Why: no chapter rows means the book was never seeded, not that it has nothing to download.
        check(chapters.isNotEmpty()) { "$bookId has no chapters to download" }
        val downloadedChapterIds = bibleTextLocalDataSource.getStoredChapterIds(
            versionId = versionId,
            chapterIds = chapters.map { it.id },
        )
        val pendingChapters = chapters.filterNot { it.id in downloadedChapterIds }
        val bookChaptersByNumber = if (pendingChapters.isNotEmpty() && contentVersion.isNotEmpty()) {
            fetchBookOrNull(
                versionId = versionId,
                bookId = bookId,
                contentVersion = contentVersion,
            )?.chapters
                ?.associateBy { it.chapter }
                .orEmpty()
        } else {
            emptyMap()
        }
        val (chaptersInBook, chaptersLeft) = pendingChapters.partition { it.number in bookChaptersByNumber }
        bibleTextLocalDataSource.saveChapters(
            versionId = versionId,
            chaptersById = chaptersInBook.associate { it.id to bookChaptersByNumber.getValue(it.number) },
        )
        var failedChapters = 0
        chaptersLeft
            .chunked(DOWNLOAD_CHAPTERS_CHUNK_SIZE)
            .forEach { chunk ->
                supervisorScope {
                    val results = chunk
                        .map { chapter ->
                            async {
                                suspendRunCatching {
                                    chapter.id to bibleTextRemoteDataSource.fetchChapter(
                                        versionId = versionId,
                                        bookId = bookId,
                                        chapterNumber = chapter.number,
                                    )
                                }.onFailure { Logger.e(it) { "Error syncing $bookId:${chapter.number}" } }
                            }
                        }.awaitAll()
                    failedChapters += results.count { it.isFailure }
                    bibleTextLocalDataSource.saveChapters(
                        versionId = versionId,
                        chaptersById = results.mapNotNull { it.getOrNull() }.toMap(),
                    )
                }
            }
        check(failedChapters == 0) { "$failedChapters chapters of $bookId failed to download" }
    }.onFailure { Logger.e(it) { "Error downloading chapters for $bookId" } }

    /*
     * Why: one request per book instead of one per chapter, so a version download stops flooding the
     * Storage server. Any failure (an older content version without book files, a network error) falls back
     * to the chapter files.
     */
    private suspend fun fetchBookOrNull(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
    ): SyncBookDto? = suspendRunCatching {
        bibleTextRemoteDataSource.fetchBook(
            versionId = versionId,
            bookId = bookId,
            contentVersion = contentVersion,
        )
    }.onFailure { Logger.w(it) { "No book file for $bookId, downloading its chapters one by one" } }
        .getOrNull()

    private companion object {
        const val DOWNLOAD_CHAPTERS_CHUNK_SIZE = 10
    }
}
