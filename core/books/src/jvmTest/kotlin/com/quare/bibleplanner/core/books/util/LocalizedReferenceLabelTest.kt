package com.quare.bibleplanner.core.books.util

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LocalizedReferenceLabelTest {
    @Test
    fun `GIVEN verse numbers WHEN building the reference label THEN appends the compacted verses to the chapter`() =
        runTest {
            // Given
            val verseNumbers = listOf(7, 1, 2, 3)

            // When
            val label = getVerseReferenceLabel(
                bookId = BookId.GEN,
                chapterNumber = 3,
                verseNumbers = verseNumbers,
            )

            // Then
            assertEquals("${BookId.GEN.getBookName()} 3:1-3, 7", label)
        }

    @Test
    fun `GIVEN no verse numbers WHEN building the reference label THEN names only the chapter`() = runTest {
        // Given
        val verseNumbers = emptyList<Int>()

        // When
        val label = getVerseReferenceLabel(
            bookId = BookId.GEN,
            chapterNumber = 3,
            verseNumbers = verseNumbers,
        )

        // Then
        assertEquals("${BookId.GEN.getBookName()} 3", label)
    }

    @Test
    fun `GIVEN several passages WHEN building the reading label THEN joins each book with its chapter ranges`() =
        runTest {
            // Given
            val passages = listOf(
                passage(
                    bookId = BookId.PSA,
                    chapterRanges = "32, 122",
                ),
                passage(
                    bookId = BookId.OBA,
                    chapterRanges = null,
                ),
                passage(
                    bookId = BookId.GEN,
                    chapterRanges = "",
                ),
            )

            // When
            val label = passages.getReadingLabel()

            // Then
            assertEquals(
                "${BookId.PSA.getBookName()} 32, 122, ${BookId.OBA.getBookName()}, " +
                    BookId.GEN.getBookName(),
                label,
            )
        }

    // The app has one language while this runs, so at least two of the three aren't the app's.
    @Test
    fun `GIVEN every language WHEN building the reading label in each THEN names the books in the one asked for`() {
        // Given
        val passages = listOf(
            passage(
                bookId = BookId.EXO,
                chapterRanges = "1-3",
            ),
            passage(
                bookId = BookId.OBA,
                chapterRanges = null,
            ),
        )

        // When
        val labels = Language.entries.associateWith { language -> passages.toReadingLabel(language) }

        // Then
        assertEquals(
            mapOf(
                Language.ENGLISH to "Exodus 1-3, Obadiah",
                Language.PORTUGUESE_BRAZIL to "Êxodo 1-3, Obadias",
                Language.SPANISH to "Éxodo 1-3, Abdías",
            ),
            labels,
        )
    }

    private fun passage(
        bookId: BookId,
        chapterRanges: String?,
    ): PassageModel = PassageModel(
        bookId = bookId,
        chapters = emptyList(),
        isRead = false,
        chapterRanges = chapterRanges,
    )

    @Test
    fun `GIVEN a chapter WHEN getting its title THEN names the book and chapter`() {
        // Given
        val chapter = ChapterLocationModel(
            bookId = BookId.GEN,
            chapterNumber = 3,
        )

        // When
        val title = getChapterTitle(chapter)

        // Then
        assertEquals("${BookId.GEN.getBookName()} 3", title)
    }

    @Test
    fun `GIVEN a verse of a chapter WHEN getting its reference THEN adds the verse number`() {
        // Given
        val chapter = ChapterLocationModel(
            bookId = BookId.GEN,
            chapterNumber = 3,
        )

        // When
        val reference = getVerseReference(
            chapter = chapter,
            verseNumber = 7,
        )

        // Then
        assertEquals("${BookId.GEN.getBookName()} 3:7", reference)
    }
}
