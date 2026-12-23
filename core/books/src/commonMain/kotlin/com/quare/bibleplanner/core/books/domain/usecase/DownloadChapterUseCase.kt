package com.quare.bibleplanner.core.books.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.data.datasource.BibleTextLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleTextRemoteDataSource
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: for a device that holds only the chapters it reads (the watch), not whole versions. The version's download
 * status stays as it is, since it speaks of the whole version; the texts stored count in its downloaded chapters.
 */
internal class DownloadChapterUseCase(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val getChapterId: GetChapterIdUseCase,
    private val bibleVersionDao: BibleVersionDao,
    private val bibleTextLocalDataSource: BibleTextLocalDataSource,
    private val bibleTextRemoteDataSource: BibleTextRemoteDataSource,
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
        val storedChapterIds = bibleTextLocalDataSource.getStoredChapterIds(
            versionId = chapter.bibleVersionId,
            chapterIds = listOf(chapterId),
        )
        if (chapterId !in storedChapterIds) {
            download(
                chapter = chapter,
                chapterId = chapterId,
            )
        }
    }.onFailure { Logger.e(it) { "Error downloading $chapter" } }

    private suspend fun download(
        chapter: ChapterRef,
        chapterId: Long,
    ) {
        requireVersionRow(chapter.bibleVersionId)
        val chapterText = bibleTextRemoteDataSource.fetchChapter(
            versionId = chapter.bibleVersionId,
            bookId = chapter.bookId,
            chapterNumber = chapter.chapterNumber,
        )
        val storedTexts = bibleTextLocalDataSource.saveChapters(
            versionId = chapter.bibleVersionId,
            chaptersById = mapOf(chapterId to chapterText),
        )
        check(storedTexts > 0) { "$chapter came with no verse the app knows" }
    }

    // Why: verse texts reference their version's row, which only exists once the version list was read.
    private suspend fun requireVersionRow(versionId: String) {
        if (bibleVersionDao.getVersionById(versionId) == null) {
            initializeBibleVersions()
            checkNotNull(bibleVersionDao.getVersionById(versionId)) { "Version $versionId not found" }
        }
    }
}
