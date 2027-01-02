package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.repository.BibleTextRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.dao.ChapterDao
import com.quare.bibleplanner.core.utils.suspendRunCatching

class DownloadChaptersUseCase(
    private val chapterDao: ChapterDao,
    private val bibleTextRepository: BibleTextRepository,
) {
    suspend operator fun invoke(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
    ): Result<Unit> = suspendRunCatching {
        val chapters = chapterDao.getChaptersByBookId(bookId.name)
        // Why: no chapter rows means the book was never seeded, not that it has nothing to download.
        check(chapters.isNotEmpty()) { "$bookId has no chapters to download" }
        val storedChapterIds = bibleTextRepository.loadStoredChapterIds(
            versionId = versionId,
            chapterIds = chapters.map { it.id },
        )
        val pendingChapters = chapters
            .filterNot { it.id in storedChapterIds }
            .associate { it.number to it.id }
        /*
         * Why: one request per book instead of one per chapter, so a version download stops flooding the Storage
         * server. Only a book without a file (an older content version) falls back to the chapter files: with the
         * server down, that would turn 66 failing requests into more than a thousand.
         */
        val chaptersInBook = if (pendingChapters.isNotEmpty() && contentVersion.isNotEmpty()) {
            bibleTextRepository.downloadBook(
                versionId = versionId,
                bookId = bookId,
                contentVersion = contentVersion,
                chapterIdsByNumber = pendingChapters,
            )
        } else {
            emptySet()
        }
        val failedChapters = pendingChapters
            .filterKeys { it !in chaptersInBook }
            .entries
            .chunked(DOWNLOAD_CHAPTERS_CHUNK_SIZE)
            .sumOf { chunk ->
                chunk.size - bibleTextRepository
                    .downloadChapters(
                        versionId = versionId,
                        bookId = bookId,
                        chapterIdsByNumber = chunk.associate { (number, id) -> number to id },
                    ).size
            }
        check(failedChapters == 0) { "$failedChapters chapters of $bookId failed to download" }
    }.onFailure { Logger.e(it) { "Error downloading chapters for $bookId" } }

    private companion object {
        const val DOWNLOAD_CHAPTERS_CHUNK_SIZE = 10
    }
}
