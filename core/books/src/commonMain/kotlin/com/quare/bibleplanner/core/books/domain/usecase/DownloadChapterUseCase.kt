package com.quare.bibleplanner.core.books.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.repository.BibleTextRepository
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: for a device that holds only the chapters it reads (the watch), not whole versions. The version's download
 * status stays as it is, since it speaks of the whole version; the texts stored count in its downloaded chapters.
 */
internal class DownloadChapterUseCase(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val syncBibleVersions: SyncBibleVersionsUseCase,
    private val getChapterId: GetChapterIdUseCase,
    private val bibleVersionDao: BibleVersionDao,
    private val bibleVersionRepository: BibleVersionRepository,
    private val bibleTextRepository: BibleTextRepository,
) : DownloadChapter {
    override suspend fun invoke(chapter: ChapterRef): Result<Unit> = suspendRunCatching {
        // Why: a text is stored against its verse's row, which a first launch may still be inserting.
        initializeBooksIfNeeded()
        val chapterId = checkNotNull(
            getChapterId(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
            ),
        ) { "${chapter.bookId} has no chapter ${chapter.chapterNumber}" }
        requireVersionRow(chapter.bibleVersionId)
        bibleTextRepository.downloadChapterIfMissing(
            versionId = chapter.bibleVersionId,
            bookId = chapter.bookId,
            chapterNumber = chapter.chapterNumber,
            chapterId = chapterId,
        )
    }.onFailure { Logger.e(it) { "Error downloading $chapter" } }

    // Why: verse texts reference their version's row, which only exists once the version list was read.
    private suspend fun requireVersionRow(versionId: String) {
        if (bibleVersionDao.getVersionById(versionId) == null) {
            // Why: throws the list's own error, so a caller can tell no connection from a version that doesn't exist.
            syncBibleVersions(bibleVersionRepository.getVersions(forceRefresh = false).getOrThrow())
            checkNotNull(bibleVersionDao.getVersionById(versionId)) { "Version $versionId not found" }
        }
    }
}
