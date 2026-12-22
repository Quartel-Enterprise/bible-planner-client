package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class VerseSelectionTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )

    @Test
    fun `GIVEN a two-verse selection WHEN reading its refs THEN addresses each verse within its chapter`() {
        // Given
        val selection = VerseSelection(
            chapter = testChapter,
            verseNumbers = listOf(1, 4),
            phrase = emptyList(),
        )

        // When
        val refs = selection.refs

        // Then
        assertEquals(
            expected = listOf(
                VerseRef(
                    chapter = testChapter,
                    verseNumber = 1,
                ),
                VerseRef(
                    chapter = testChapter,
                    verseNumber = 4,
                ),
            ),
            actual = refs,
        )
    }

    @Test
    fun `GIVEN whole verses selected WHEN asking whether it is a phrase THEN it is not`() {
        // Given
        val selection = VerseSelection(
            chapter = testChapter,
            verseNumbers = listOf(1, 4),
            phrase = emptyList(),
        )

        // When
        val isPhrase = selection.isPhrase

        // Then
        assertFalse(isPhrase)
    }

    @Test
    fun `GIVEN whole verses selected WHEN reading the phrase quote THEN there is none`() {
        // Given
        val selection = VerseSelection(
            chapter = testChapter,
            verseNumbers = listOf(1, 4),
            phrase = emptyList(),
        )

        // When
        val quote = selection.phraseQuote

        // Then
        assertNull(quote)
    }

    @Test
    fun `GIVEN a selected phrase WHEN asking whether it is a phrase THEN it is`() {
        // Given
        val selection = VerseSelection(
            chapter = PhraseFixture.chapter,
            verseNumbers = listOf(1),
            phrase = listOf(PhraseFixture.fragment("Deus criou")),
        )

        // When
        val isPhrase = selection.isPhrase

        // Then
        assertTrue(isPhrase)
    }

    @Test
    fun `GIVEN a phrase inside one verse WHEN reading the phrase quote THEN it is the words of that fragment`() {
        // Given
        val selection = VerseSelection(
            chapter = PhraseFixture.chapter,
            verseNumbers = listOf(1),
            phrase = listOf(PhraseFixture.fragment("Deus criou")),
        )

        // When
        val quote = selection.phraseQuote

        // Then
        assertEquals(
            expected = "Deus criou",
            actual = quote,
        )
    }

    @Test
    fun `GIVEN a phrase that crosses verses WHEN reading the phrase quote THEN joins the fragments with a space`() {
        // Given
        val selection = VerseSelection(
            chapter = PhraseFixture.chapter,
            verseNumbers = listOf(1, 2),
            phrase = listOf(
                PhraseFixture.fragment("os céus e a terra."),
                PhraseFixture.fragment(
                    quote = "A terra era sem forma",
                    verseNumber = 2,
                    text = "A terra era sem forma e vazia.",
                ),
            ),
        )

        // When
        val quote = selection.phraseQuote

        // Then
        assertEquals(
            expected = "os céus e a terra. A terra era sem forma",
            actual = quote,
        )
    }
}
