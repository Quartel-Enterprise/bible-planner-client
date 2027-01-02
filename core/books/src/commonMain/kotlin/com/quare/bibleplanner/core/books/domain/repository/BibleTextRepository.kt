package com.quare.bibleplanner.core.books.domain.repository

import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: the one way a version's text gets onto the device, for a whole version and for a single chapter. A chapter's id
 * goes with its number because the files name chapters by number and the texts are stored by id. The whole-version
 * downloads return the numbers of the chapters they stored, so the caller knows which ones are left: none
 * when the book has no file of its own. They throw BibleServerUnavailableException when asking for more is pointless.
 */
interface BibleTextRepository {
    suspend fun loadStoredChapterIds(
        versionId: String,
        chapterIds: List<Long>,
    ): Set<Long>

    suspend fun downloadBook(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
        chapterIdsByNumber: Map<Int, Long>,
    ): Set<Int>

    suspend fun downloadChapters(
        versionId: String,
        bookId: BookId,
        chapterIdsByNumber: Map<Int, Long>,
    ): Set<Int>

    suspend fun downloadChapterIfMissing(
        versionId: String,
        bookId: BookId,
        chapterNumber: Int,
        chapterId: Long,
    )
}
