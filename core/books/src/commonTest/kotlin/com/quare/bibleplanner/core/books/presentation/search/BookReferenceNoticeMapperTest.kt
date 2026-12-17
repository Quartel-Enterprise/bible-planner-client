package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.usecase.portugueseBookNames
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BookReferenceNoticeMapperTest {
    @Test
    fun `GIVEN passages found WHEN mapping to a notice THEN returns null`() {
        // Given
        val search = ScriptureReferenceSearch.Passages(passages = emptyList())

        // When
        val notice = search.toNoticeOrNull(portugueseBookNames)

        // Then
        assertNull(notice)
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN mapping to a notice THEN names the book and the numbers`() {
        // Given
        val search = ScriptureReferenceSearch.ChapterNotFound(
            bookId = BookId.GEN,
            chapterNumber = 51,
            chapterCount = 50,
        )

        // When
        val notice = search.toNoticeOrNull(portugueseBookNames)

        // Then
        assertEquals(
            BookReferenceNoticeModel.ChapterNotFound(
                bookName = "Gênesis",
                chapterNumber = 51,
                chapterCount = 50,
            ),
            notice,
        )
    }

    @Test
    fun `GIVEN a chapter not found in a book without a name WHEN mapping to a notice THEN falls back to the book id`() {
        // Given
        val search = ScriptureReferenceSearch.ChapterNotFound(
            bookId = BookId.GEN,
            chapterNumber = 51,
            chapterCount = 50,
        )

        // When
        val notice = search.toNoticeOrNull(emptyMap())

        // Then
        assertEquals(
            BookReferenceNoticeModel.ChapterNotFound(
                bookName = "GEN",
                chapterNumber = 51,
                chapterCount = 50,
            ),
            notice,
        )
    }

    @Test
    fun `GIVEN a verse the chapter does not have WHEN mapping to a notice THEN names the book and the numbers`() {
        // Given
        val search = ScriptureReferenceSearch.VerseNotFound(
            bookId = BookId.JHN,
            chapterNumber = 3,
            verseNumber = 40,
            verseCount = 36,
        )

        // When
        val notice = search.toNoticeOrNull(portugueseBookNames)

        // Then
        assertEquals(
            BookReferenceNoticeModel.VerseNotFound(
                bookName = "João",
                chapterNumber = 3,
                verseNumber = 40,
                verseCount = 36,
            ),
            notice,
        )
    }

    @Test
    fun `GIVEN a verse not found in a book without a name WHEN mapping to a notice THEN falls back to the book id`() {
        // Given
        val search = ScriptureReferenceSearch.VerseNotFound(
            bookId = BookId.JHN,
            chapterNumber = 3,
            verseNumber = 40,
            verseCount = 36,
        )

        // When
        val notice = search.toNoticeOrNull(emptyMap())

        // Then
        assertEquals(
            BookReferenceNoticeModel.VerseNotFound(
                bookName = "JHN",
                chapterNumber = 3,
                verseNumber = 40,
                verseCount = 36,
            ),
            notice,
        )
    }
}
