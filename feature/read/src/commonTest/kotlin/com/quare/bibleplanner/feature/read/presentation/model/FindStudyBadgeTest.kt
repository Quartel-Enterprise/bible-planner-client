package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class FindStudyBadgeTest {
    private val badges = listOf(
        studyBadge(
            bookId = BookId.NUM,
            remaining = 2,
        ),
        studyBadge(
            bookId = BookId.LEV,
            remaining = 3,
        ),
    )

    @Test
    fun `GIVEN badges of the same chapter number of two books WHEN finding one THEN gets the one of its book`() {
        // Given
        val chapter = chapterRef(chapterNumber = 1)

        // When
        val badge = badges.findStudyBadgeOrNull(chapter)

        // Then
        assertEquals(ChapterStudyBadgeModel.Free(3), badge)
    }

    @Test
    fun `GIVEN badges of other chapters WHEN finding one THEN there is none`() {
        // Given
        val chapter = chapterRef(chapterNumber = 2)

        // When
        val badge = badges.findStudyBadgeOrNull(chapter)

        // Then
        assertNull(badge)
    }

    private fun chapterRef(chapterNumber: Int): ChapterRef = ChapterRef(
        bibleVersionId = "NVI",
        bookId = BookId.LEV,
        chapterNumber = chapterNumber,
    )

    private fun studyBadge(
        bookId: BookId,
        remaining: Int,
    ): ReadChapterStudyBadgeUiModel = ReadChapterStudyBadgeUiModel(
        chapter = ChapterLocationModel(
            bookId = bookId,
            chapterNumber = 1,
        ),
        badge = ChapterStudyBadgeModel.Free(remaining),
    )
}
